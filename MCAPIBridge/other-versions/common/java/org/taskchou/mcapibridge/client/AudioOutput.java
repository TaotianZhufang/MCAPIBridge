package org.taskchou.mcapibridge.client;

import net.minecraft.client.Minecraft;
import org.taskchou.mcapibridge.GameApi;
import org.taskchou.mcapibridge.Wire;

/** Resolve the active world only on the Minecraft client thread. */
final class AudioOutput {
    private static String dimension() {
        var level = Minecraft.getInstance().level;
        return level == null ? null : GameApi.dimension(level);
    }

    static void accept(Wire.Audio packet) {
        Playback.accept(packet.action(), packet.id(), packet.rate(), packet.bytes(), dimension());
    }

    static void tick() { Playback.tick(dimension()); }
    static void clear() { Playback.clear(); }
}
