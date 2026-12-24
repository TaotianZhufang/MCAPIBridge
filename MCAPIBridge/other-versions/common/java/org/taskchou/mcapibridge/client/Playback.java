package org.taskchou.mcapibridge.client;

import org.lwjgl.openal.AL10;
import org.lwjgl.openal.AL11;
import org.lwjgl.openal.ALC10;
import org.lwjgl.system.MemoryUtil;
import org.taskchou.mcapibridge.protocol.AudioMixer;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/** Uses the game's OpenAL context and listener. Clones share ref-counted PCM buffers. */
final class Playback {
    private static String dimension;
    private static int pcmBytes;
    private record Pcm(int buffer, int samples, int rate) {}
    private static final class Source {
        final Pcm pcm;
        final int handle;
        float gain = 1;
        String dimension;
        Source(Pcm pcm) {
            this.pcm = pcm;
            handle = AL10.alGenSources();
            if (handle != 0) AL10.alSourcei(handle, AL10.AL_BUFFER, pcm.buffer);
        }
    }

    private static final Map<String, Source> sources = new HashMap<>();
    private static final class Upload {
        final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        final int rate;
        long touched = System.nanoTime();
        Upload(int rate) { this.rate = rate; }
    }
    private static final Map<String, Upload> uploads = new HashMap<>();
    private static long context;

    private static boolean ready() {
        long next = ALC10.alcGetCurrentContext();
        if (context != next) {
            // IDs from the previous sound device are invalid in the new context.
            context = next;
            pcmBytes = 0;
            sources.clear();
            uploads.clear();
        }
        return next != 0;
    }

    private static boolean capacity(String id) {
        return sources.containsKey(id) || sources.size() < AudioMixer.MAX_SOURCES;
    }

    private static float finite(ByteBuffer data) {
        float n = data.getFloat();
        return Float.isFinite(n) ? n : 0;
    }

    static void accept(String action, String id, int rate, byte[] bytes, String world) {
        if (!ready() || id.length() > 256 || bytes.length > 240 * 1024) return;
        dimension = world;
        var data = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        switch (action) {
            case "reset" -> clear();
            case "load" -> {
                uploads.remove(id);
                load(id, rate, bytes);
            }
            case "loadStart", "loadContinue", "loadEnd" -> {
                if ("loadStart".equals(action)) {
                    uploads.remove(id);
                    if (rate <= 0 || rate > 384000 || uploads.size() >= AudioMixer.MAX_UPLOADS) return;
                    uploads.put(id, new Upload(rate));
                }
                var upload = uploads.get(id);
                if (upload == null) return;
                int total = bytes.length;
                for (var part : uploads.values()) total += part.bytes.size();
                if (rate != upload.rate || total > AudioMixer.MAX_CLIP) {
                    uploads.remove(id);
                    return;
                }
                upload.bytes.write(bytes, 0, bytes.length);
                upload.touched = System.nanoTime();
                if ("loadEnd".equals(action)) {
                    uploads.remove(id);
                    load(id, rate, upload.bytes.toByteArray());
                }
            }
            case "clone" -> {
                Source original = sources.get(new String(bytes, StandardCharsets.UTF_8));
                if (original == null || original == sources.get(id) || !capacity(id)) return;
                unload(id);
                var copy = new Source(original.pcm);
                if (copy.handle != 0) sources.put(id, copy);
            }
            case "unload" -> unload(id);
            default -> {
                var source = sources.get(id);
                if (source == null) return;
                int handle = source.handle;
                switch (action) {
                    case "play" -> {
                        if (data.remaining() < 9) return;
                        source.dimension = null;
                        source.gain = finite(data);
                        boolean loop = data.get() != 0;
                        AL10.alSourcei(handle, AL10.AL_SOURCE_RELATIVE, AL10.AL_TRUE);
                        AL10.alSource3f(handle, AL10.AL_POSITION, 0, 0, 0);
                        play(source, loop, finite(data));
                    }
                    case "play3d" -> {
                        if (data.remaining() < 25) return;
                        source.gain = finite(data);
                        float rolloff = finite(data);
                        AL10.alSourcei(handle, AL10.AL_SOURCE_RELATIVE, AL10.AL_FALSE);
                        AL10.alSourcef(handle, AL10.AL_ROLLOFF_FACTOR, Math.max(0, rolloff));
                        AL10.alSourcef(handle, AL10.AL_REFERENCE_DISTANCE, 5);
                        AL10.alSource3f(handle, AL10.AL_POSITION, finite(data), finite(data), finite(data));
                        float offset = finite(data);
                        boolean loop = data.get() != 0;
                        source.dimension = new String(bytes, 25, bytes.length - 25, StandardCharsets.UTF_8);
                        play(source, loop, offset);
                    }
                    case "position" -> {
                        if (data.remaining() >= 12) AL10.alSource3f(handle, AL10.AL_POSITION,
                                finite(data), finite(data), finite(data));
                    }
                    case "volume" -> { if (data.remaining() >= 4) source.gain = finite(data); }
                    case "pause" -> AL10.alSourcePause(handle);
                    case "resume" -> AL10.alSourcePlay(handle);
                    case "stop" -> AL10.alSourceStop(handle);
                }
            }
        }
    }

    private static void load(String id, int rate, byte[] bytes) {
        if (bytes.length == 0 || bytes.length % 2 != 0 || rate <= 0 || rate > 384000
                || bytes.length > AudioMixer.MAX_CLIP || !capacity(id)) return;
        unload(id);
        if (bytes.length > AudioMixer.MAX_TOTAL - pcmBytes) return;
        int handle = AL10.alGenBuffers();
        if (handle == 0) return;
        ByteBuffer pcm = MemoryUtil.memAlloc(bytes.length);
        try {
            pcm.put(bytes).flip();
            AL10.alBufferData(handle, AL10.AL_FORMAT_MONO16, pcm, rate);
            var source = new Source(new Pcm(handle, bytes.length / 2, rate));
            if (source.handle == 0) AL10.alDeleteBuffers(handle);
            else {
                sources.put(id, source);
                pcmBytes += bytes.length;
            }
        } finally {
            MemoryUtil.memFree(pcm);
        }
    }

    private static void play(Source source, boolean loop, float offset) {
        int h = source.handle;
        AL10.alSourceRewind(h);
        AL10.alSourcei(h, AL10.AL_LOOPING, loop ? AL10.AL_TRUE : AL10.AL_FALSE);
        int sample = (int)(Math.max(0, offset + ModConfig.get().audioSyncOffset) * source.pcm.rate);
        sample = loop ? sample % source.pcm.samples : Math.min(sample, source.pcm.samples - 1);
        AL10.alSourcei(h, AL11.AL_SAMPLE_OFFSET, sample);
        updateGain(source);
        AL10.alSourcePlay(h);
    }

    private static void updateGain(Source source) {
        boolean audible = dimension != null && (source.dimension == null || source.dimension.equals(dimension));
        // The existing Minecraft listener already applies master volume and camera orientation.
        float volume = audible ? Math.max(0, source.gain) * ModConfig.get().customAudioVolume : 0;
        AL10.alSourcef(source.handle, AL10.AL_GAIN, volume);
    }

    static void tick(String world) {
        dimension = world;
        if (!uploads.isEmpty()) {
            long now = System.nanoTime();
            uploads.values().removeIf(upload -> now - upload.touched > 60_000_000_000L);
        }
        if (!sources.isEmpty() && ready()) sources.values().forEach(Playback::updateGain);
    }

    private static void unload(String id) {
        uploads.remove(id);
        Source source = sources.remove(id);
        if (source == null) return;
        AL10.alSourceStop(source.handle);
        AL10.alDeleteSources(source.handle);
        if (sources.values().stream().noneMatch(s -> s.pcm == source.pcm)) {
            AL10.alDeleteBuffers(source.pcm.buffer);
            pcmBytes -= source.pcm.samples * 2;
        }
    }

    static void clear() {
        if (sources.isEmpty() || ready()) {
            for (var id : new java.util.ArrayList<>(sources.keySet())) unload(id);
        }
        uploads.clear();
        pcmBytes = 0;
        dimension = null;
    }
}
