package org.taskchou.mcapibridge;

import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.SignBlockEntity;
import net.minecraft.command.argument.EntityAnchorArgumentType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.StringNbtReader;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Property;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.GlobalPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import org.taskchou.mcapibridge.block.IOBlock;
import org.taskchou.mcapibridge.block.IOBlockEntity;
import org.taskchou.mcapibridge.block.ScreenBlock;
import org.taskchou.mcapibridge.block.ScreenBlockEntity;
import org.taskchou.mcapibridge.protocol.AudioMixer;
import org.taskchou.mcapibridge.protocol.AudioMixer.Point;
import org.taskchou.mcapibridge.protocol.BridgeSocket;
import org.taskchou.mcapibridge.protocol.Request;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.*;

/** Shared implementation of the five original Yarn projects. Only the packet adapters differ. */
public final class LegacyBridge implements AudioMixer.Host<ServerPlayerEntity> {
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("MCAPIBridge");
    private static volatile LegacyBridge current;
    private final MinecraftServer server;
    private final AudioMixer<ServerPlayerEntity> audio = new AudioMixer<>(this, 32000);
    private final BridgeSocket socket;
    private long lastFrame;
    private int ticks;

    private LegacyBridge(MinecraftServer server) throws IOException {
        this.server = server;
        socket = BridgeSocket.open(server, this::handle);
        LOG.info("MCAPIBridge listening on {}", socket.address());
    }

    static void register() {
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            if (current != null) current.socket.close();
            current = null;
            try {
                current = new LegacyBridge(server);
            } catch (IOException | IllegalArgumentException e) {
                LOG.error("Cannot open bridge. Check whether port 4711 is in use.", e);
            }
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            if (current != null && current.server == server) {
                current.socket.close();
                current = null;
            }
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (current != null && current.server == server && ++current.ticks % 2 == 0) current.audio.tick();
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            if (current == null) return;
            var player = handler.getPlayer();
            current.audio.forget(player);
            player.sendMessage(Text.translatable("mcapibridge.msg.welcome.1"));
            player.sendMessage(Text.translatable("mcapibridge.msg.welcome.2"));
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            if (current != null) current.audio.forget(handler.getPlayer());
        });
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, origin, destination) -> {
            if (current == null) return;
            current.audio.forget(player);
            current.send(player, "reset", "all", 0, new byte[0]);
        });
        ServerMessageEvents.CHAT_MESSAGE.register((message, sender, params) -> {
            var bridge = current;
            if (bridge != null) bridge.socket.broadcast(sender.getName().getString() + ","
                    + message.getContent().getString().replace("|", ""), true);
        });
    }

    static void event(String text) {
        var bridge = current;
        if (bridge != null) bridge.socket.broadcast(text, false);
    }

    static void click(ServerPlayerEntity player, int action) {
        if (current == null || !(action == 1 || action == 2 || action >= 101 && action <= 105)) return;
        var start = player.getEyePos();
        var end = start.add(player.getRotationVec(1).multiply(500));
        var hit = player.getServerWorld().raycast(new RaycastContext(start, end,
                RaycastContext.ShapeType.OUTLINE, RaycastContext.FluidHandling.NONE, player));
        var pos = hit.getBlockPos();
        event(pos.getX() + "," + pos.getY() + "," + pos.getZ() + ",0," + player.getId() + "," + action);
    }
    static void configure(ServerPlayerEntity player, BlockPos pos, int id, boolean screen, boolean mode) {
        var world = player.getServerWorld();
        if (!world.isChunkLoaded(pos)) return;
        var state = world.getBlockState(pos);
        if (screen && state.getBlock() instanceof ScreenBlock block) {
            block.configureScreen(world, pos, player, state.get(ScreenBlock.FACING), id);
        } else if (!screen && state.getBlock() instanceof IOBlock block) {
            block.configure(world, pos, id, mode);
            player.sendMessage(Text.translatable("mcapibridge.msg.io.success", id), true);
        }
    }

    private Entity entity(int id) {
        for (var world : server.getWorlds()) {
            Entity e = world.getEntityById(id);
            if (e != null) return e;
        }
        return null;
    }

    private ServerPlayerEntity player(String selector) {
        var manager = server.getPlayerManager();
        if (selector.isEmpty()) return manager.getPlayerList().isEmpty() ? null : manager.getPlayerList().get(0);
        try {
            if (entity(Integer.parseInt(selector)) instanceof ServerPlayerEntity p) return p;
        } catch (NumberFormatException ignored) {}
        return manager.getPlayer(selector);
    }

    @Override public Iterable<ServerPlayerEntity> targets(String selector) {
        if ("@a".equals(selector)) return server.getPlayerManager().getPlayerList();
        var p = player(selector);
        return p == null ? List.of() : List.of(p);
    }

    private ServerWorld world(String selector) {
        var p = player(selector);
        if (p != null) return p.getServerWorld();
        if (selector.isEmpty()) return server.getOverworld();
        var key = Mcapibridge.identifier(selector);
        for (var world : server.getWorlds()) if (world.getRegistryKey().getValue().equals(key)) return world;
        throw new IllegalArgumentException("Unknown dimension or player");
    }

    @Override public UUID id(ServerPlayerEntity player) { return player.getUuid(); }
    @Override public String dimension(String selector) { return world(selector).getRegistryKey().getValue().toString(); }
    @Override public Point position(ServerPlayerEntity p) {
        return new Point(p.getX(), p.getY(), p.getZ(), p.getWorld().getRegistryKey().getValue().toString());
    }
    @Override public Iterable<Point> screens(int id) {
        var points = new ArrayList<Point>();
        for (var p : ScreenDataState.getServerState(server).getScreens(id)) {
            points.add(new Point(p.x, p.y, p.z, p.dimension));
        }
        return points;
    }
    @Override public void send(ServerPlayerEntity p, String action, String id, int rate, byte[] data) {
        if (action.equals("play3d")) {
            // The original client protocol prefixes the dimension with a big-endian int.
            data = ByteBuffer.allocate(data.length + 4).put(data, 0, 25).putInt(data.length - 25)
                    .put(data, 25, data.length - 25).array();
        }
        Mcapibridge.sendAudio(p, action, id, rate, data);
    }

    private String handle(Request r) {
        try {
            if (r.method().startsWith("audio.")) {
                audio.command(r);
                return null;
            }
            if (r.method().startsWith("player.")) return handlePlayer(r);
            return switch (r.method()) {
                case "chat.post" -> {
                    server.getPlayerManager().broadcast(Text.literal(r.arguments()[0]), false);
                    yield null;
                }
                case "server.runCommand" -> {
                    server.getCommandManager().getDispatcher().execute(r.arg(0), server.getCommandSource().withSilent());
                    yield null;
                }
                case "world.getPlayers" -> {
                    var players = new StringJoiner("|");
                    for (var p : server.getPlayerManager().getPlayerList()) players.add(p.getName().getString() + "," + p.getId());
                    yield players.toString();
                }
                case "world.getBlock" -> Registries.BLOCK.getId(world(r.arg(3)).getBlockState(pos(r)).getBlock()).toString();
                case "world.setBlock" -> { setBlock(r); yield null; }
                case "world.setSign" -> {
                    var world = world(r.arg(7));
                    var pos = pos(r);
                    if (world.getBlockEntity(pos) instanceof SignBlockEntity sign) {
                        var text = sign.getFrontText().withGlowing(true);
                        for (int i = 0; i < 4; i++) text = text.withMessage(i, Text.literal(r.text(i + 3)));
                        sign.setText(text, true);
                        sign.markDirty();
                        world.updateListeners(pos, sign.getCachedState(), sign.getCachedState(), 3);
                    }
                    yield null;
                }
                case "block.setNbt" -> { mergeBlock(r); yield null; }
                case "world.spawnEntity" -> spawn(r);
                case "world.getEntities" -> entities(r);
                case "world.spawnParticle" -> {
                    var type = Registries.PARTICLE_TYPE.get(Mcapibridge.identifier(r.arg(3)));
                    if (type instanceof ParticleEffect effect) world(r.arg(9)).spawnParticles(effect,
                            r.number(0), r.number(1), r.number(2), r.particleCount(), r.decimal(5, 0),
                            r.decimal(6, 0), r.decimal(7, 0), r.decimal(8, 0));
                    yield null;
                }
                case "entity.setNbt", "entity.setVelocity", "entity.teleport", "entity.setNoGravity" -> {
                    var e = entity(r.integer(0));
                    if (e != null) updateEntity(e, r);
                    yield null;
                }
                case "io.read", "io.write" -> io(r);
                case "io.config" -> {
                    var world = world(r.arg(5));
                    if (world.getBlockState(pos(r)).getBlock() instanceof IOBlock block) {
                        block.configure(world, pos(r), r.integer(3), r.flag(4));
                    }
                    yield null;
                }
                case "screen.register" -> {
                    var point = new Vec3d(r.number(1), r.number(2), r.number(3));
                    ScreenDataState.getServerState(server).addScreen(r.integer(0), point, dimension(r.arg(4)));
                    yield null;
                }
                case "screen.getPos" -> {
                    var results = new StringJoiner("|").setEmptyValue("ERROR");
                    for (var p : screens(r.integer(0))) {
                        results.add(String.format(Locale.ROOT, "%.2f,%.2f,%.2f,%s", p.x(), p.y(), p.z(), p.dimension()));
                    }
                    yield results.toString();
                }
                case "screen.update" -> { frame(r); yield null; }
                default -> null;
            };
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException invalid) {
            throw new IllegalArgumentException("Invalid command or SNBT", invalid);
        }
    }

    private void frame(Request r) {
        String target = r.arg(0);
        int id = r.integer(1);
        var locations = ScreenDataState.getServerState(server).getScreens(id);
        var players = new ArrayList<ServerPlayerEntity>();
        for (var player : targets(target)) {
            var dim = player.getWorld().getRegistryKey().getValue().toString();
            if (!target.equals("@a") || locations.stream().anyMatch(loc -> dim.equals(loc.dimension))) players.add(player);
        }
        if (players.isEmpty()) return;
        lastFrame = Math.max(lastFrame + 1, System.currentTimeMillis());
        LegacyFrames.send(r.data(), lastFrame, (stamp, bytes) -> {
            for (var p : players) Mcapibridge.sendFrame(p, id, stamp, bytes);
        });
    }

    private String io(Request r) {
        var registry = IODataState.getServerState(server);
        int id = r.integer(0);
        boolean read = r.method().equals("io.read");
        int power = read ? 0 : Math.max(0, Math.min(15, r.integer(1)));
        for (var location : new ArrayList<>(registry.getBlocks(id))) {
            var world = Mcapibridge.ioWorld(server, location);
            var pos = Mcapibridge.ioPos(location);
            if (world == null || !world.isChunkLoaded(pos)) continue;
            if (!(world.getBlockEntity(pos) instanceof IOBlockEntity be) || be.channelId != id) {
                registry.removeBlock(id, location);
                continue;
            }
            if (read != be.isOutputMode) continue;
            if (read) power = Math.max(power, be.power);
            else if (be.power != power) {
                be.power = power;
                be.markDirty();
                world.updateListeners(pos, be.getCachedState(), be.getCachedState(), 3);
                world.updateNeighborsAlways(pos, be.getCachedState().getBlock());
            }
        }
        return read ? Integer.toString(power) : null;
    }

    private static BlockPos pos(Request r) { return new BlockPos(r.integer(0), r.integer(1), r.integer(2)); }

    private void mergeBlock(Request r) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        var pos = pos(r);
        var world = world(r.arg(4));
        var tile = world.getBlockEntity(pos);
        if (tile == null) return;
        var tag = StringNbtReader.parse(r.arg(3));
        var state = world.getBlockState(pos);
        ScreenBlockEntity screen = tile instanceof ScreenBlockEntity s ? s : null;
        IOBlockEntity io = tile instanceof IOBlockEntity b ? b : null;
        var previous = screen == null ? null : LegacyScreens.centre(screen, state.get(ScreenBlock.FACING));
        int id = screen != null ? screen.screenId : io != null ? io.channelId : 0;
        var source = server.getCommandSource().withWorld(world).withSilent().withLevel(2);
        server.getCommandManager().getDispatcher().execute("data merge block " + pos.getX() + " "
                + pos.getY() + " " + pos.getZ() + " " + tag, source);
        if (screen != null) {
            var next = LegacyScreens.centre(screen, state.get(ScreenBlock.FACING));
            if (screen.screenId != id || !next.equals(previous)) LegacyScreens.remove(world, id, previous);
            ScreenDataState.getServerState(server).addScreen(screen.screenId, next, world.getRegistryKey().getValue().toString());
            world.getChunkManager().markForUpdate(pos);
        } else if (io != null && state.getBlock() instanceof IOBlock block) {
            if (id != io.channelId) {
                IODataState.getServerState(server).removeBlock(id, GlobalPos.create(world.getRegistryKey(), pos));
            }
            block.configure(world, pos, io.channelId, io.isOutputMode);
        }
    }

    private void setBlock(Request r) {
        String input = r.arg(3);
        int start = input.indexOf('[');
        var key = Mcapibridge.identifier(start < 0 ? input : input.substring(0, start));
        if (!Registries.BLOCK.containsId(key)) return;
        var block = Registries.BLOCK.get(key);
        var state = block.getDefaultState();
        if (start >= 0 && input.endsWith("]")) {
            for (String pair : input.substring(start + 1, input.length() - 1).split(",")) {
                String[] parts = pair.split("=", 2);
                var property = block.getStateManager().getProperty(parts[0].trim());
                if (property == null || parts.length != 2) return;
                state = apply(state, property, parts[1].trim());
            }
        }
        world(r.arg(4)).setBlockState(pos(r), state);
    }

    private static <T extends Comparable<T>> BlockState apply(BlockState state, Property<T> key, String value) {
        return key.parse(value).map(v -> state.with(key, v))
                .orElseThrow(() -> new IllegalArgumentException("Invalid block property"));
    }

    private String spawn(Request r) {
        var key = Mcapibridge.identifier(r.arg(3));
        if (!Registries.ENTITY_TYPE.containsId(key)) return "-1";
        var world = world(r.arg(6));
        var e = Mcapibridge.create(Registries.ENTITY_TYPE.get(key), world);
        if (e == null) return "-1";
        float yaw = r.decimal(4, 0), pitch = r.decimal(5, 0);
        e.refreshPositionAndAngles(r.number(0), r.number(1), r.number(2), yaw, pitch);
        e.setHeadYaw(yaw);
        if (e instanceof net.minecraft.entity.LivingEntity living) living.setBodyYaw(yaw);
        if (e instanceof ProjectileEntity) {
            e.setVelocity(e.getRotationVec(1).multiply(0.01));
            e.velocityModified = true;
        }
        return world.spawnEntity(e) ? Integer.toString(e.getId()) : "-1";
    }

    private String entities(Request r) {
        var box = new Box(new Vec3d(r.number(0), r.number(1), r.number(2)),
                new Vec3d(r.number(0), r.number(1), r.number(2))).expand(r.radius());
        var results = new StringJoiner("|");
        for (var e : world(r.arg(4)).getEntitiesByClass(Entity.class, box, entity -> true)) {
            results.add(String.format(Locale.ROOT, "%d,%s,%.2f,%.2f,%.2f", e.getId(),
                    Registries.ENTITY_TYPE.getId(e.getType()), e.getX(), e.getY(), e.getZ()));
        }
        return results.toString();
    }

    private void updateEntity(Entity e, Request r) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        switch (r.method()) {
            case "entity.setNoGravity" -> e.setNoGravity(r.flag(1));
            case "entity.teleport" -> {
                double x = r.number(1), y = r.number(2), z = r.number(3);
                if (e instanceof ServerPlayerEntity p) Mcapibridge.teleport(p, x, y, z);
                else {
                    e.refreshPositionAndAngles(x, y, z, e.getYaw(), e.getPitch());
                    e.setVelocity(0, 0, 0);
                    e.velocityModified = true;
                }
            }
            case "entity.setVelocity" -> {
                double x = r.number(1), y = r.number(2), z = r.number(3);
                e.setVelocity(x, y, z);
                e.velocityModified = true;
                if (e instanceof net.minecraft.entity.projectile.AbstractFireballEntity) {
                    var tag = e.writeNbt(new NbtCompound());
                    var power = new net.minecraft.nbt.NbtList();
                    for (double value : new double[] { x, y, z }) power.add(net.minecraft.nbt.NbtDouble.of(value * 0.1));
                    tag.put("power", power);
                    e.readNbt(tag);
                }
                var packet = new EntityVelocityUpdateS2CPacket(e);
                for (var player : ((ServerWorld)e.getWorld()).getPlayers()) player.networkHandler.sendPacket(packet);
            }
            case "entity.setNbt" -> {
                var patch = StringNbtReader.parse(r.arg(1));
                var tag = e.writeNbt(new NbtCompound());
                UUID uuid = e.getUuid();
                tag.copyFrom(patch);
                try { e.readNbt(tag); } finally { e.setUuid(uuid); }
            }
        }
    }

    private String handlePlayer(Request r) {
        boolean implicit = r.method().equals("player.teleport") && r.arguments().length == 3;
        var p = player(implicit ? "" : r.arg(0));
        if (p == null) return switch (r.method()) {
            case "player.getPos" -> "0,0,0,0,0";
            case "player.getInfo" -> "None,0,0";
            case "player.getInventory" -> "ERROR:NoPlayer";
            default -> "Error: Player not found";
        };
        switch (r.method()) {
            case "player.getInfo" -> {
                return String.format(Locale.ROOT, "%s,%.1f,%d", p.getName().getString(), p.getHealth(),
                        p.getHungerManager().getFoodLevel());
            }
            case "player.getPos" -> {
                return String.format(Locale.ROOT, "%.2f,%.2f,%.2f,%.2f,%.2f",
                        p.getX(), p.getY(), p.getZ(), p.getYaw(), p.getPitch());
            }
            case "player.getDetails" -> {
                var held = p.getMainHandStack();
                return String.format(Locale.ROOT, "%s,%d,%s,%.1f,%.1f,%d,%s,%d", p.getName().getString(),
                        p.getId(), p.interactionManager.getGameMode().getName(), p.getHealth(), p.getMaxHealth(),
                        p.getHungerManager().getFoodLevel(), Registries.ITEM.getId(held.getItem()), held.getCount());
            }
            case "player.getInventory" -> {
                var results = new StringJoiner("|").setEmptyValue("EMPTY");
                var inv = p.getInventory();
                for (int i = 0; i < inv.size(); i++) {
                    var stack = inv.getStack(i);
                    if (!stack.isEmpty()) results.add(i + ":" + Registries.ITEM.getId(stack.getItem()) + ":" + stack.getCount());
                }
                return results.toString();
            }
            case "player.clear" -> {
                var inv = p.getInventory();
                if (r.arg(1).isEmpty() || r.arg(1).equals("all")) inv.clear();
                else {
                    var item = Mcapibridge.identifier(r.arg(1));
                    for (int i = 0; i < inv.size(); i++) {
                        if (item.equals(Registries.ITEM.getId(inv.getStack(i).getItem()))) inv.setStack(i, ItemStack.EMPTY);
                    }
                }
                p.currentScreenHandler.sendContentUpdates();
                p.playerScreenHandler.onContentChanged(inv);
            }
            case "player.give" -> {
                var item = Mcapibridge.identifier(r.arg(1));
                if (Registries.ITEM.containsId(item)) p.giveItemStack(new ItemStack(Registries.ITEM.get(item), r.count()));
            }
            case "player.setHealth" -> Mcapibridge.health(p, r.decimal(1, 20));
            case "player.setFood" -> {
                int food = Math.min(20, Math.max(0, r.integer(1)));
                p.getHungerManager().setFoodLevel(food);
                p.getHungerManager().setSaturationLevel(Math.min(5, food));
            }
            case "player.effect" -> Mcapibridge.effect(p, Mcapibridge.identifier(r.arg(1)), r.ticks(), r.integer(3, 1));
            case "player.teleport" -> {
                int start = implicit ? 0 : 1;
                Mcapibridge.teleport(p, r.number(start), r.number(start + 1), r.number(start + 2));
            }
            case "player.lookAt" -> p.lookAt(EntityAnchorArgumentType.EntityAnchor.EYES,
                    new Vec3d(r.number(1), r.number(2), r.number(3)));
            case "player.setFlying" -> {
                p.getAbilities().allowFlying = r.flag(1);
                p.getAbilities().flying = r.flag(1) && r.flag(2);
                p.sendAbilitiesUpdate();
            }
            case "player.setSpeed" -> {
                if (r.flag(1)) p.getAbilities().setFlySpeed(r.decimal(2, 0.05f));
                else p.getAbilities().setWalkSpeed(r.decimal(2, 0.1f));
                p.sendAbilitiesUpdate();
            }
            case "player.setGod" -> {
                p.getAbilities().invulnerable = r.flag(1);
                p.sendAbilitiesUpdate();
            }
        }
        return null;
    }
}
