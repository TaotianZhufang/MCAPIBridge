package org.taskchou.mcapibridge.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.taskchou.mcapibridge.Wire;
import org.taskchou.mcapibridge.protocol.Request;

import java.nio.ByteBuffer;
import java.util.ArrayDeque;
import java.util.LinkedHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Packet reassembly, queue ownership and GPU work stay on the client thread. */
final class VideoTextures {
    private static final Logger LOG = LoggerFactory.getLogger("MCAPIBridge");
    private static final int WORKERS = decoderThreads();
    private static final boolean PACE = !Boolean.getBoolean("mcapibridge.immediateUploads");
    private static final long TEXTURE_BUDGET = 256L << 20;
    private static final int QUEUE_BUDGET = 2 * Request.MAX_IMAGE;
    private static final LinkedHashMap<Integer, VideoTexture> textures = new LinkedHashMap<>(16, 0.75f, true);
    private static final LinkedHashMap<Integer, Encoded> pending = new LinkedHashMap<>();
    private static final ExecutorService decoder = Executors.newFixedThreadPool(WORKERS, task -> {
        var thread = new Thread(task, "MCAPIBridge image decoder");
        thread.setDaemon(true);
        return thread;
    });
    private static long session, textureBytes;
    private static int pendingBytes;
    private static final ArrayDeque<Decode> decoding = new ArrayDeque<>();
    private static byte[] fragments;
    private static int nextOffset, fragmentScreen;
    private static long fragmentSequence;

    private record Encoded(int screen, long sequence, byte[] bytes) {}
    private record Ready(Encoded frame, NativeImage image) {}
    private static final LinkedHashMap<Integer, Ready> staged = new LinkedHashMap<>();

    private static int decoderThreads() {
        int cores = Runtime.getRuntime().availableProcessors();
        // STB decoding a 4K JPEG can span more than two 60 Hz frame periods.
        // TurboJPEG normally finishes in one. The pool starts threads only on demand.
        boolean nativeRequested = !System.getProperty("mcapibridge.turbojpeg", "").trim().isEmpty();
        int recommended = cores < 4 ? 1 : cores >= 8 && !nativeRequested ? 3 : 2;
        return Math.max(1, Math.min(3, Integer.getInteger("mcapibridge.decoderThreads", recommended)));
    }

    static String texture(int screen) {
        var texture = textures.get(screen);
        if (texture == null) return null;
        if (PACE && texture.presented != texture.sequence) {
            texture.presented = texture.sequence;
            texture.lastSeen = System.nanoTime();
            if (staged.containsKey(screen)) {
                long seen = texture.sequence;
                VideoTexture.afterRender(() -> {
                    if (texture.sequence == seen && textures.get(screen) == texture) promote(screen);
                });
            }
        }
        return texture.name;
    }

    static void accept(Wire.Frame frame) {
        if (frame.offset() == 0) {
            nextOffset = 0;
            fragmentScreen = frame.screen();
            fragmentSequence = frame.sequence();
            fragments = frame.bytes().length == frame.total() ? frame.bytes() : new byte[frame.total()];
        }
        if (fragments == null || frame.screen() != fragmentScreen || fragmentSequence != frame.sequence()
                || frame.offset() != nextOffset || fragments.length != frame.total()) return;
        if (fragments != frame.bytes()) System.arraycopy(frame.bytes(), 0, fragments, nextOffset, frame.bytes().length);
        nextOffset += frame.bytes().length;
        if (nextOffset != frame.total()) return;

        // Replace stale waiting frames for this screen without starving other screen IDs.
        var previous = pending.put(fragmentScreen, new Encoded(fragmentScreen, fragmentSequence, fragments));
        pendingBytes += fragments.length - (previous == null ? 0 : previous.bytes.length);
        fragments = null;
        while (pending.size() > 8 || pendingBytes > QUEUE_BUDGET) takeNext();
        schedule();
    }

    private static Encoded takeNext() {
        var frame = pending.remove(pending.keySet().iterator().next());
        pendingBytes -= frame.bytes.length;
        return frame;
    }

    // Complete in submit order even if a later JPEG decodes first. The reorder
    // queue includes running jobs, so there are at most WORKERS images here.
    private static final class Decode {
        final long generation = session;
        final Encoded frame;
        boolean finished;
        NativeImage image;

        Decode(Encoded frame) { this.frame = frame; }

        void complete(NativeImage decoded) {
            image = decoded;
            finished = true;
            try {
                while (!decoding.isEmpty() && decoding.getFirst().finished) {
                    Decode job = decoding.removeFirst();
                    if (job.image == null) continue;
                    if (job.generation != session) job.image.close();
                    else present(job.frame, job.image);
                }
            } finally {
                schedule();
            }
        }
    }

    private static void schedule() {
        while (decoding.size() < WORKERS && !pending.isEmpty()) {
            Decode job = new Decode(takeNext());
            decoding.add(job);
            Minecraft client = Minecraft.getInstance();
            decoder.execute(() -> {
                NativeImage image = decode(job.frame.bytes);
                client.execute(() -> job.complete(image));
            });
        }
    }

    // Two decoders can finish in the same render interval. Retain at most
    // one more image for a recently visible wall, with two such slots across all IDs.
    private static void present(Encoded frame, NativeImage image) {
        int id = frame.screen;
        VideoTexture current = textures.get(id);
        Ready next = staged.get(id);
        if (next != null && next.frame.sequence >= frame.sequence) {
            image.close();
            return;
        }
        if (!PACE || current == null || !current.matches(image) || current.lastSeen == 0
                || System.nanoTime() - current.lastSeen > 100_000_000L) {
            discard(id);
            upload(frame, image);
            return;
        }
        if (current.presented == current.sequence) {
            if (next == null) {
                upload(frame, image);
                return;
            }
            promote(id);
        }
        if (frame.sequence <= current.sequence) {
            image.close();
            return;
        }
        discard(id);
        if (staged.size() == 2) promote(staged.keySet().iterator().next());
        staged.put(id, new Ready(frame, image));
    }

    private static void promote(int id) {
        Ready ready = staged.remove(id);
        if (ready != null) upload(ready.frame, ready.image);
    }

    private static void discard(int id) {
        Ready ready = staged.remove(id);
        if (ready != null) ready.image.close();
    }

    private static void upload(Encoded frame, NativeImage image) {
        int id = frame.screen;
        VideoTexture old = textures.get(id);
        // Never regress a screen if a peer sends a duplicate or delayed sequence.
        if (old != null && old.sequence >= frame.sequence) {
            image.close();
            return;
        }
        if (old == null || !old.matches(image)) {
            if (old != null) release(id);
            long bytes = 4L * image.getWidth() * image.getHeight();
            while (textures.size() >= 64 || textureBytes + bytes > TEXTURE_BUDGET) {
                release(textures.keySet().iterator().next());
            }
            old = new VideoTexture(id, image);
            textures.put(id, old);
            textureBytes += bytes;
        } else old.update(image);
        old.sequence = frame.sequence;
        if (VideoStats.ENABLED) VideoStats.uploaded(old.name, old.sequence, old.width, old.height);
    }

    private static void release(int id) {
        discard(id);
        var texture = textures.remove(id);
        textureBytes -= texture.bytes();
        texture.close();
    }

    static NativeImage decode(byte[] bytes) {
        if (bytes.length == 0) return null;
        ByteBuffer encoded = MemoryUtil.memAlloc(bytes.length);
        try (var stack = MemoryStack.stackPush()) {
            encoded.put(bytes).flip();
            var w = stack.mallocInt(1);
            var h = stack.mallocInt(1);
            var channels = stack.mallocInt(1);
            if (!STBImage.stbi_info_from_memory(encoded, w, h, channels)
                    || w.get(0) <= 0 || h.get(0) <= 0 || w.get(0) > 4096 || h.get(0) > 4096) return null;
            if (bytes.length >= 2 && bytes[0] == (byte)0xff && bytes[1] == (byte)0xd8) {
                NativeImage fast = TurboJpeg.decode(encoded, w.get(0), h.get(0));
                if (fast != null) return fast;
            }
            var pixels = STBImage.stbi_load_from_memory(encoded, w, h, channels, 4);
            if (pixels == null) return null;
            try {
                int width = w.get(0), height = h.get(0);
                if (width <= 0 || height <= 0 || width > 4096 || height > 4096
                        || pixels.remaining() < 4L * width * height) return null;
                return VideoTexture.toImage(pixels, width, height);
            } finally {
                pixels.rewind();
                STBImage.stbi_image_free(pixels);
            }
        } catch (RuntimeException ex) {
            LOG.debug("Discarded unreadable screen frame", ex);
            return null;
        } finally {
            MemoryUtil.memFree(encoded);
        }
    }

    static void disconnect() {
        session++;
        staged.values().forEach(ready -> ready.image.close());
        staged.clear();
        pending.clear();
        pendingBytes = 0;
        fragments = null;
        for (var texture : textures.values()) texture.close();
        textures.clear();
        textureBytes = 0;
    }
}
