package org.taskchou.mcapibridge.client;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import org.taskchou.mcapibridge.GameApi;
import java.nio.ByteBuffer;
import org.lwjgl.system.MemoryUtil;
// #if >=26.4
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
// #else
import net.minecraft.client.renderer.texture.DynamicTexture;
// #endif

/** Owns one registered texture. Constructor and update take ownership of the image. */
final class VideoTexture implements AutoCloseable {
    final String name;
    long sequence, presented, lastSeen;

    // Enqueue even from the main thread. Updating a texture during geometry submission
    // could otherwise give different tiles in the same wall different images.
    static void afterRender(Runnable task) {
        // #if >=1.21.2
        Minecraft.getInstance().schedule(task);
        // #else
        Minecraft.getInstance().tell(task);
        // #endif
    }
    final int width, height;
    // #if >=26.4
    private final TextureResources texture;
    // #else
    private final DynamicTexture texture;
    // #endif

    VideoTexture(int id, NativeImage image) {
        name = "mcapibridge:screen_" + id;
        width = image.getWidth();
        height = image.getHeight();
        var manager = Minecraft.getInstance().getTextureManager();
        // #if >=26.4
        try (image) {
            texture = TextureResources.from2dImage(() -> name, image);
            manager.registerProvider(GameApi.id(name), new ExternalTextureProvider(texture));
        }
        // #else
        // #if >=1.21.5
        texture = new DynamicTexture(() -> name, image);
        // #else
        texture = new DynamicTexture(image);
        // #endif
        manager.register(GameApi.id(name), texture);
        // #endif
    }

    long bytes() { return 4L * width * height; }

    boolean matches(NativeImage image) { return image.getWidth() == width && image.getHeight() == height; }

    void update(NativeImage image) {
        // #if >=26.4
        try (image) {
            image.writeToGpuTexture(com.mojang.blaze3d.systems.RenderSystem.getDevice().createCommandEncoder(), texture.texture());
        }
        // #else
        // #if >=1.16.2
        texture.setPixels(image);
        // #else
        try {
            texture.setPixels(image);
        } catch (Exception ex) {
            image.close();
            throw new IllegalStateException("Could not update the screen texture", ex);
        }
        // #endif
        texture.upload();
        // #endif
    }

    @Override public void close() {
        if (VideoStats.ENABLED) VideoStats.release(name);
        // #if >=1.20
        Minecraft.getInstance().getTextureManager().release(GameApi.id(name));
        // #else
        // Before 1.20 TextureManager.release only deletes the GL ID and leaves the
        // native image and map entry alive. Do not accidentally remove a replacement.
        var manager = Minecraft.getInstance().getTextureManager();
        if (manager.byPath.remove(GameApi.id(name), texture)) texture.close();
        // #endif
        // #if >=26.4
        // ExternalTextureProvider leaves resource ownership with the caller.
        texture.close();
        // #endif
    }

    static long address(NativeImage image) {
        // #if >=1.21.5
        return image.getPointer();
        // #else
        // Older loaders expose just this field with an access transformer / widener.
        return image.pixels;
        // #endif
    }

    static NativeImage toImage(ByteBuffer rgba, int w, int h) {
        var image = new NativeImage(w, h, false);
        MemoryUtil.memCopy(MemoryUtil.memAddress(rgba), address(image), (long)w * h * 4);
        return image;
    }
}
