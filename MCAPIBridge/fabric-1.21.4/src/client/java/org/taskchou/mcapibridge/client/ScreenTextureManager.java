package org.taskchou.mcapibridge.client;

import net.minecraft.client.texture.NativeImage;
import net.minecraft.util.Identifier;

/** Adapt the per-version identifier factory and native pixel format. */
public final class ScreenTextureManager {
    public static Identifier getTexture(int screenId) { return LegacyTextures.get(screenId); }
    public static void updateTexture(int screenId, byte[] bytes, long stamp) {
        LegacyTextures.accept(screenId, bytes, stamp);
    }
    public static void clear() { LegacyTextures.clear(); }
    static Identifier name(int id) { return Identifier.of("mcapibridge", "screen_" + id); }
    static void pixel(NativeImage image, int x, int y, int abgr) {
        int argb = (abgr & 0xff00ff00) | (abgr & 0xff) << 16 | (abgr >>> 16 & 0xff);
        image.setColorArgb(x, y, argb);
    }
}
