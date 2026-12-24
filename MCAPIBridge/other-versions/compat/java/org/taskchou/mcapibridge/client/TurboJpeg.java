package org.taskchou.mcapibridge.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.mojang.blaze3d.platform.NativeImage;
import com.sun.jna.Library;
import com.sun.jna.Native;
import com.sun.jna.NativeLong;
import com.sun.jna.Pointer;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Optional libjpeg-turbo 2.1+ decoder. Only a client-chosen absolute library path
 * is accepted. No library search, download, or native configuration from packets.
 */
final class TurboJpeg {
    private static final Logger LOG = LoggerFactory.getLogger("MCAPIBridge");
    private static final int TJPF_RGBA = 7;
    private static final int TJFLAG_LIMITSCANS = 32768;

    // unsigned long is 32 bits on Windows, including 64-bit Windows.
    public interface Api extends Library {
        Pointer tjInitDecompress();
        int tjDestroy(Pointer handle);
        int tjDecompressHeader3(Pointer handle, ByteBuffer jpeg, NativeLong length, int[] width,
                                int[] height, int[] subsampling, int[] colorSpace);
        int tjDecompress2(Pointer handle, ByteBuffer jpeg, NativeLong length, Pointer dest, int width,
                          int pitch, int height, int pixelFormat, int flags);
    }

    private static volatile Api codec = load();

    private static Api load() {
        String requested = System.getProperty("mcapibridge.turbojpeg", "");
        if (requested.trim().isEmpty()) return null;
        try {
            Path file = java.nio.file.Paths.get(requested);
            if (!file.isAbsolute() || !Files.isRegularFile(file)) {
                throw new IllegalArgumentException("Expected an absolute path to libturbojpeg");
            }
            // #if >=1.17
            var api = Native.load(file.toRealPath().toString(), Api.class);
            // #else
            var api = (Api) Native.loadLibrary(file.toRealPath().toString(), Api.class);
            // #endif
            LOG.info("MCAPIBridge enabled TurboJPEG for JPEG frames");
            return api;
        } catch (Exception | LinkageError ex) {
            LOG.warn("TurboJPEG unavailable, using STB", ex);
            return null;
        }
    }

    static NativeImage decode(ByteBuffer jpeg, int w, int h) {
        Api api = codec;
        if (api == null) return null;
        try {
            Pointer decoder = api.tjInitDecompress();
            if (decoder == null) return null;
            try {
                var size = new NativeLong(jpeg.remaining());
                int[] width = new int[1], height = new int[1];
                if (api.tjDecompressHeader3(decoder, jpeg, size, width, height, new int[1], new int[1]) != 0
                        || width[0] != w || height[0] != h) return null;
                // Preserve chroma upsampling and DCT quality. Every handle belongs to just this frame.
                NativeImage image = new NativeImage(w, h, false);
                boolean decoded = false;
                try {
                    decoded = api.tjDecompress2(decoder, jpeg, size, new Pointer(VideoTexture.address(image)),
                            w, w * 4, h, TJPF_RGBA, TJFLAG_LIMITSCANS) == 0;
                    return decoded ? image : null;
                } finally {
                    if (!decoded) image.close();
                }
            } finally {
                api.tjDestroy(decoder);
            }
        } catch (RuntimeException | LinkageError ex) {
            codec = null;
            LOG.warn("TurboJPEG failed, switching to STB", ex);
            return null;
        }
    }
}
