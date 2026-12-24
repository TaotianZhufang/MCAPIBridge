package org.taskchou.mcapibridge;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import org.taskchou.mcapibridge.block.DeviceEntity;
import org.taskchou.mcapibridge.block.IoBlock;
import org.taskchou.mcapibridge.block.Locations;
import org.taskchou.mcapibridge.block.ScreenBlock;
import org.taskchou.mcapibridge.protocol.BridgeSocket;
import org.taskchou.mcapibridge.protocol.Request;

import java.io.IOException;
import java.util.*;

/** Server-side entry points shared by the integrated and dedicated server. */
public final class BridgeServer {
    private static final Logger LOG = LoggerFactory.getLogger("MCAPIBridge");
    private static BridgeServer current;

    private final WorldCommands world;
    private final BridgeSocket socket;
    private final AudioEngine audio;
    private long sequence;

    private BridgeServer(MinecraftServer server) throws IOException {
        world = new WorldCommands(server);
        audio = new AudioEngine(world);
        socket = BridgeSocket.open(server, this::handle);
        LOG.info("MCAPIBridge listening on " + socket.address());
    }

    public static void start(MinecraftServer server) {
        if (current != null) stop(current.world.server);
        try {
            current = new BridgeServer(server);
        } catch (IOException | IllegalArgumentException ex) {
            LOG.error("Could not start MCAPIBridge. Check whether port 4711 is in use.", ex);
        }
    }

    public static void stop(MinecraftServer server) {
        if (current == null || current.world.server != server) return;
        current.socket.close();
        current = null;
    }

    public static void tick() {
        if (current != null && current.world.server.getTickCount() % 2 == 0) current.audio.tick();
    }

    public static void joined(ServerPlayer player) {
        if (current == null) return;
        current.audio.forget(player);
        GameApi.message(player, Component.translatable("mcapibridge.msg.welcome.1"), false);
        GameApi.message(player, Component.translatable("mcapibridge.msg.welcome.2"), false);
    }

    public static void left(ServerPlayer player) {
        if (current != null) current.audio.forget(player);
    }

    public static void dimensionChanged(ServerPlayer player) {
        left(player);
        if (current != null) Network.send(player, new Wire.Audio("reset", "all", 0, new byte[0]));
    }

    public static void chat(ServerPlayer player, String text) {
        if (current != null) current.socket.broadcast(player.getName().getString() + "," + text.replace("|", ""), true);
    }

    public static void event(String text) {
        if (current != null) current.socket.broadcast(text, false);
    }

    public static void input(ServerPlayer player, Wire.Input input) {
        if (player == null) return;
        var level = (ServerLevel) player.level();
        int action = input.action();
        if (action == Wire.Input.IO || action == Wire.Input.SCREEN) {
            var pos = input.pos();
            if (!level.hasChunkAt(pos)) return;
            if (!(level.getBlockEntity(pos) instanceof DeviceEntity device)) return;
            if (action == Wire.Input.IO && !device.screen) {
                IoBlock.configure(level, device, input.id(), input.mode());
                GameApi.message(player, Component.translatable("mcapibridge.msg.io.success", input.id()), true);
            } else if (action == Wire.Input.SCREEN && device.screen) {
                ScreenBlock.configure(level, player, device, input.id());
            }
        } else if (current != null && (action == 1 || action == 2 || action >= 101 && action <= 105)) {
            // #if >=1.17
            Vec3 from = player.getEyePosition();
            // #else
            Vec3 from = player.getEyePosition(1.0f);
            // #endif
            var hit = level.clip(new ClipContext(from, from.add(player.getViewVector(1).scale(500)),
                    ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
            BlockPos p = hit.getBlockPos();
            event(p.getX() + "," + p.getY() + "," + p.getZ() + ",0," + player.getId() + "," + action);
        }
    }

    private String handle(Request r) {
        if (r.method().startsWith("audio.")) {
            audio.command(r);
            return null;
        }
        switch (r.method()) {
            case "screen.register" -> {
                var point = new Locations.Point(r.number(1), r.number(2), r.number(3),
                        GameApi.dimension(world.world(r.arg(4))));
                Locations.get(world.server, true).add(r.integer(0), point);
            }
            case "screen.getPos" -> {
                var list = new StringJoiner("|").setEmptyValue("ERROR");
                for (var p : Locations.get(world.server, true).entries(r.integer(0))) {
                    list.add(String.format(Locale.ROOT, "%.2f,%.2f,%.2f,%s", p.x(), p.y(), p.z(), p.dimension()));
                }
                return list.toString();
            }
            case "screen.update" -> sendFrame(r.arg(0), r.integer(1), r.data());
            case "io.config" -> {
                var level = world.world(r.arg(5));
                if (level.getBlockEntity(WorldCommands.pos(r)) instanceof DeviceEntity device && !device.screen) {
                    IoBlock.configure(level, device, r.integer(3), r.flag(4));
                }
            }
            case "io.read", "io.write" -> {
                int id = r.integer(0);
                boolean read = r.method().equals("io.read");
                int power = read ? 0 : Math.min(15, Math.max(0, r.integer(1)));
                var io = Locations.get(world.server, false);
                for (var point : new java.util.ArrayList<>(io.entries(id))) {
                    ServerLevel level;
                    try { level = world.world(point.dimension()); }
                    catch (IllegalArgumentException missingDimension) { continue; }
                    if (!point.dimension().equals(GameApi.dimension(level)) || !level.hasChunkAt(point.pos())) continue;
                    if (!(level.getBlockEntity(point.pos()) instanceof DeviceEntity device)
                            || device.screen || device.id != id) {
                        io.remove(id, point);
                        continue;
                    }
                    if (read != device.getBlockState().getValue(IoBlock.OUTPUT)) continue;
                    if (read) power = Math.max(power, device.power);
                    else if (device.power != power) {
                        device.power = power;
                        device.sync();
                        level.updateNeighborsAt(point.pos(), device.getBlockState().getBlock());
                    }
                }
                return read ? Integer.toString(power) : null;
            }
            default -> { return world.handle(r); }
        }
        return null;
    }

    private void sendFrame(String target, int id, byte[] image) {
        var locations = Locations.get(world.server, true).entries(id);
        var recipients = new ArrayList<ServerPlayer>();
        for (var player : world.targets(target)) {
            String dim = GameApi.dimension(player.level());
            if (!target.equals("@a") || locations.stream().anyMatch(p -> p.dimension().equals(dim))) {
                recipients.add(player);
            }
        }
        if (recipients.isEmpty()) return;
        long serial = ++sequence;
        for (int offset = 0; offset < image.length; offset += Wire.CHUNK) {
            byte[] fragment = image.length <= Wire.CHUNK ? image :
                    Arrays.copyOfRange(image, offset, Math.min(offset + Wire.CHUNK, image.length));
            var packet = new Wire.Frame(id, serial, offset, image.length, fragment);
            for (var player : recipients) Network.send(player, packet);
        }
    }
}
