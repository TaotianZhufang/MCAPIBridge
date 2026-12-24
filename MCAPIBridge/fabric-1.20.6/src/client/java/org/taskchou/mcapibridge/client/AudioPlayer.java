package org.taskchou.mcapibridge.client;

import net.minecraft.client.MinecraftClient;
import java.nio.ByteBuffer;

/** Adapt the original length-prefixed dimension field to the shared OpenAL player. */
public final class AudioPlayer {
    private static String dimension() {
        var world = MinecraftClient.getInstance().world;
        return world == null ? null : world.getRegistryKey().getValue().toString();
    }

    static void accept(String action, String id, int rate, byte[] bytes) {
        if ("play3d".equals(action)) {
            if (bytes.length < 29) return;
            int length = ByteBuffer.wrap(bytes).getInt(25);
            if (length < 1 || length != bytes.length - 29) return;
            bytes = ByteBuffer.allocate(25 + length).put(bytes, 0, 25).put(bytes, 29, length).array();
        }
        Playback.accept(action, id, rate, bytes, dimension());
    }

    public static void update() { Playback.tick(dimension()); }
    public static void cleanup() { Playback.clear(); }
}
