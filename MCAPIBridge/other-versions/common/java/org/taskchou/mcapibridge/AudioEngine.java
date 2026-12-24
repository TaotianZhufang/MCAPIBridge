package org.taskchou.mcapibridge;

import net.minecraft.server.level.ServerPlayer;
import org.taskchou.mcapibridge.block.Locations;
import org.taskchou.mcapibridge.protocol.AudioMixer;
import org.taskchou.mcapibridge.protocol.AudioMixer.Point;
import org.taskchou.mcapibridge.protocol.Request;

import java.util.ArrayList;
import java.util.UUID;

/** Loader-neutral adapter. All player and world access stays on the game thread. */
public final class AudioEngine implements AudioMixer.Host<ServerPlayer> {
    public static final int MAX_CLIP = AudioMixer.MAX_CLIP;
    private final WorldCommands world;
    private final AudioMixer<ServerPlayer> mixer;

    AudioEngine(WorldCommands world) {
        this.world = world;
        mixer = new AudioMixer<>(this, Wire.CHUNK);
    }

    void forget(ServerPlayer player) { mixer.forget(player); }
    void tick() { mixer.tick(); }
    void command(Request request) { mixer.command(request); }

    @Override public Iterable<ServerPlayer> targets(String selector) { return world.targets(selector); }
    @Override public UUID id(ServerPlayer player) { return player.getUUID(); }
    @Override public String dimension(String selector) { return GameApi.dimension(world.world(selector)); }

    @Override public Point position(ServerPlayer player) {
        // #if >=1.15
        return new Point(player.getX(), player.getY(), player.getZ(), GameApi.dimension(player.level()));
        // #else
        return new Point(player.x, player.y, player.z, GameApi.dimension(player.level()));
        // #endif
    }

    @Override public Iterable<Point> screens(int id) {
        var result = new ArrayList<Point>();
        for (var p : Locations.get(world.server, true).entries(id)) {
            result.add(new Point(p.x(), p.y(), p.z(), p.dimension()));
        }
        return result;
    }

    @Override public void send(ServerPlayer player, String action, String id, int rate, byte[] bytes) {
        Network.send(player, new Wire.Audio(action, id, rate, bytes));
    }
}
