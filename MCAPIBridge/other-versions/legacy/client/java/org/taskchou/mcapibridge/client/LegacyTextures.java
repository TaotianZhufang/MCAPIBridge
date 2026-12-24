package org.taskchou.mcapibridge.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.taskchou.mcapibridge.LegacyFrames;
import org.taskchou.mcapibridge.protocol.Request;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.LinkedHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Render-thread state with a single bounded decoder. No clock synchronization is required. */
final class LegacyTextures {
    private record Texture(Identifier name, NativeImageBackedTexture texture, int width, int height) {
        long bytes() { return 4L * width * height; }
    }
    private static final LinkedHashMap<Integer, Texture> textures = new LinkedHashMap<>(16, 0.75f, true);
    private static final LinkedHashMap<Integer, byte[]> pending = new LinkedHashMap<>();
    private static final LegacyFrames fragments = new LegacyFrames();
    private static final ExecutorService decoder = Executors.newSingleThreadExecutor(action -> {
        Thread thread = new Thread(action, "MCAPIBridge screen decoder");
        thread.setDaemon(true);
        return thread;
    });
    private static boolean decoding;
    private static long generation, textureBytes;
    private static int queued;

    static Identifier get(int id) {
        Texture t = textures.get(id);
        return t == null ? null : t.name;
    }

    static void accept(int screenId, byte[] bytes, long stamp) {
        byte[] frame = fragments.accept(screenId, stamp, bytes);
        if (frame == null) return;
        byte[] old = pending.put(screenId, frame);
        queued += frame.length - (old == null ? 0 : old.length);
        while (pending.size() > 8 || queued > 2 * Request.MAX_IMAGE) removeFirst();
        pump();
    }

    private static byte[] removeFirst() {
        byte[] frame = pending.remove(pending.keySet().iterator().next());
        queued -= frame.length;
        return frame;
    }

    private static void pump() {
        if (decoding || pending.isEmpty()) return;
        int id = pending.keySet().iterator().next();
        byte[] bytes = removeFirst();
        long session = generation;
        decoding = true;
        decoder.execute(() -> {
            NativeImage image = decode(bytes);
            MinecraftClient.getInstance().execute(() -> {
                try {
                    if (image != null) {
                        if (session == generation) upload(id, image);
                        else image.close();
                    }
                } finally {
                    decoding = false;
                    pump();
                }
            });
        });
    }

    private static NativeImage decode(byte[] bytes) {
        ByteBuffer buffer = MemoryUtil.memAlloc(bytes.length);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            buffer.put(bytes).flip();
            var w = stack.mallocInt(1);
            var h = stack.mallocInt(1);
            var channels = stack.mallocInt(1);
            if (!STBImage.stbi_info_from_memory(buffer, w, h, channels) || w.get(0) < 1 || h.get(0) < 1
                    || w.get(0) > 4096 || h.get(0) > 4096) return null;
            var data = STBImage.stbi_load_from_memory(buffer, w, h, channels, 4);
            if (data == null) return null;
            try {
                int width = w.get(0), height = h.get(0);
                if (width <= 0 || height <= 0 || width > 4096 || height > 4096) return null;
                var image = new NativeImage(NativeImage.Format.RGBA, width, height, false);
                try {
                    var pixels = data.order(ByteOrder.LITTLE_ENDIAN).asIntBuffer();
                    for (int y = 0; y < height; y++) {
                        for (int x = 0; x < width; x++) ScreenTextureManager.pixel(image, x, y, pixels.get());
                    }
                    return image;
                } catch (RuntimeException error) {
                    image.close();
                    throw error;
                }
            } finally {
                STBImage.stbi_image_free(data);
            }
        } catch (RuntimeException invalid) {
            return null;
        } finally {
            MemoryUtil.memFree(buffer);
        }
    }

    private static void upload(int id, NativeImage image) {
        int width = image.getWidth(), height = image.getHeight();
        var old = textures.get(id);
        if (old != null && old.width == width && old.height == height) {
            old.texture.setImage(image);
            old.texture.upload();
            return;
        }
        if (old != null) release(id);
        long size = 4L * width * height;
        while (textures.size() >= 64 || textureBytes + size > 256L * 1024 * 1024) {
            release(textures.keySet().iterator().next());
        }
        var name = ScreenTextureManager.name(id);
        var texture = new NativeImageBackedTexture(image);
        MinecraftClient.getInstance().getTextureManager().registerTexture(name, texture);
        textures.put(id, new Texture(name, texture, width, height));
        textureBytes += size;
    }

    private static void release(int id) {
        var old = textures.remove(id);
        textureBytes -= old.bytes();
        MinecraftClient.getInstance().getTextureManager().destroyTexture(old.name);
    }

    static void clear() {
        generation++;
        fragments.clear();
        pending.clear();
        queued = 0;
        while (!textures.isEmpty()) release(textures.keySet().iterator().next());
    }
}
