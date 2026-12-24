package org.taskchou.mcapibridge;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.commands.data.BlockDataAccessor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
// #if >=1.16
import net.minecraft.world.entity.ai.attributes.Attributes;
// #else
import net.minecraft.world.entity.monster.SharedMonsterAttributes;
// #endif
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.taskchou.mcapibridge.block.DeviceEntity;
import org.taskchou.mcapibridge.block.IoBlock;
import org.taskchou.mcapibridge.block.Locations;
import org.taskchou.mcapibridge.protocol.Request;

import java.util.List;
import java.util.Locale;
import java.util.StringJoiner;

import static org.taskchou.mcapibridge.GameApi.*;

/** All world access runs on the server thread, in socket order. */
final class WorldCommands {
    final MinecraftServer server;

    WorldCommands(MinecraftServer server) { this.server = server; }

    List<ServerPlayer> players() { return server.getPlayerList().getPlayers(); }

    ServerPlayer player(String name) {
        if (name.isEmpty()) return players().isEmpty() ? null : players().get(0);
        try {
            Entity entity = entity(Integer.parseInt(name));
            if (entity instanceof ServerPlayer player) return player;
        } catch (NumberFormatException ignored) {}
        return server.getPlayerList().getPlayerByName(name);
    }

    List<ServerPlayer> targets(String target) {
        if (target.equals("@a")) return players();
        var selected = player(target);
        return selected == null ? java.util.Collections.emptyList() : java.util.Collections.singletonList(selected);
    }

    ServerLevel world(String target) {
        ServerPlayer player = player(target);
        if (player != null) return (ServerLevel) player.level();
        if (!target.isEmpty()) {
            String key = id(target).toString();
            for (var level : server.getAllLevels()) if (dimension(level).equals(key)) return level;
            throw new IllegalArgumentException("Unknown dimension or player");
        }
        // #if >=1.16
        return server.overworld();
        // #else
        return server.getLevel(net.minecraft.world.level.dimension.DimensionType.OVERWORLD);
        // #endif
    }

    private Entity entity(int id) {
        for (ServerLevel level : server.getAllLevels()) {
            Entity entity = level.getEntity(id);
            if (entity != null) return entity;
        }
        return null;
    }

    static BlockPos pos(Request r) { return new BlockPos(r.integer(0), r.integer(1), r.integer(2)); }

    String handle(Request r) {
        try {
            return switch (r.method()) {
                case "world.getBlock" -> BuiltInRegistries.BLOCK.getKey(world(r.arg(3))
                        .getBlockState(pos(r)).getBlock()).toString();
                case "world.getPlayers" -> {
                    var names = new StringJoiner("|");
                    for (var player : players()) names.add(player.getName().getString() + "," + player.getId());
                    yield names.toString();
                }
                case "world.getEntities" -> entities(r);
                case "world.spawnEntity" -> spawn(r);
                case "world.spawnParticle" -> {
                    var particle = BuiltInRegistries.PARTICLE_TYPE.getOptional(id(r.arg(3))).orElse(null);
                    if (particle instanceof ParticleOptions options) {
                        world(r.arg(9)).sendParticles(options, r.number(0), r.number(1), r.number(2),
                                r.particleCount(), r.decimal(5, 0), r.decimal(6, 0), r.decimal(7, 0), r.decimal(8, 0));
                    }
                    yield null;
                }
                case "world.setBlock" -> { setBlock(r); yield null; }
                case "world.setSign" -> { setSign(r); yield null; }
                case "block.setNbt" -> { mergeBlock(r); yield null; }
                case "entity.setNbt", "entity.teleport", "entity.setNoGravity", "entity.setVelocity" -> {
                    Entity e = entity(r.integer(0));
                    if (e != null) updateEntity(e, r);
                    yield null;
                }
                case "server.runCommand" -> {
                    var source = server.createCommandSourceStack().withSuppressedOutput();
                    // #if >=1.19
                    server.getCommands().performPrefixedCommand(source, r.arg(0));
                    // #else
                    server.getCommands().performCommand(source, r.arg(0));
                    // #endif
                    yield null;
                }
                case "chat.post" -> {
                    // #if >=1.19.1
                    server.getPlayerList().broadcastSystemMessage(Component.literal(r.arguments()[0]), false);
                    // #else
                    for (var player : server.getPlayerList().getPlayers()) {
                        GameApi.message(player, Component.literal(r.arguments()[0]), false);
                    }
                    // #endif
                    yield null;
                }
                default -> r.method().startsWith("player.") ? handlePlayer(r) : null;
            };
        } catch (CommandSyntaxException error) {
            throw new IllegalArgumentException("Invalid SNBT", error);
        }
    }

    private String handlePlayer(Request r) {
        boolean implicit = r.method().equals("player.teleport") && r.arguments().length == 3;
        ServerPlayer p = player(implicit ? "" : r.arg(0));
        if (p == null) {
            return switch (r.method()) {
                case "player.getPos" -> "0,0,0,0,0";
                case "player.getInfo" -> "None,0,0";
                case "player.getInventory" -> "ERROR:NoPlayer";
                default -> "Error: Player not found";
            };
        }
        switch (r.method()) {
            case "player.getPos" -> {
                return String.format(Locale.ROOT, "%.2f,%.2f,%.2f,%.2f,%.2f",
                        // #if >=1.17
                        p.getX(), p.getY(), p.getZ(), p.getYRot(), p.getXRot());
                        // #else
                        // #if >=1.15
                        p.getX(), p.getY(), p.getZ(), p.yRot, p.xRot);
                        // #else
                        p.x, p.y, p.z, p.yRot, p.xRot);
                        // #endif
                        // #endif
            }
            case "player.getInfo" -> {
                return String.format(Locale.ROOT, "%s,%.1f,%d",
                        p.getName().getString(), p.getHealth(), p.getFoodData().getFoodLevel());
            }
            case "player.getDetails" -> {
                var held = p.getMainHandItem();
                return String.format(Locale.ROOT, "%s,%d,%s,%.1f,%.1f,%d,%s,%d", p.getName().getString(),
                        p.getId(), p.gameMode.getGameModeForPlayer().getName(), p.getHealth(), p.getMaxHealth(),
                        p.getFoodData().getFoodLevel(), BuiltInRegistries.ITEM.getKey(held.getItem()), held.getCount());
            }
            case "player.getInventory" -> {
                var items = new StringJoiner("|").setEmptyValue("EMPTY");
                var inventory = p.getInventory();
                for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
                    var stack = inventory.getItem(slot);
                    if (!stack.isEmpty()) items.add(slot + ":" + BuiltInRegistries.ITEM.getKey(stack.getItem())
                            + ":" + stack.getCount());
                }
                return items.toString();
            }
            case "player.give" -> BuiltInRegistries.ITEM.getOptional(id(r.arg(1))).ifPresent(item ->
                    p.getInventory().add(new ItemStack(item, r.count())));
            case "player.clear" -> {
                var inventory = p.getInventory();
                if (r.arg(1).isEmpty() || r.arg(1).equals("all")) inventory.clearContent();
                else {
                    var item = id(r.arg(1));
                    for (int i = 0; i < inventory.getContainerSize(); i++) {
                        if (item.equals(BuiltInRegistries.ITEM.getKey(inventory.getItem(i).getItem()))) {
                            inventory.setItem(i, ItemStack.EMPTY);
                        }
                    }
                }
                p.containerMenu.broadcastChanges();
                p.inventoryMenu.broadcastChanges();
            }
            case "player.setHealth" -> {
                float value = r.decimal(1, 20);
                // #if >=1.16
                var health = p.getAttribute(Attributes.MAX_HEALTH);
                // #else
                var health = p.getAttribute(SharedMonsterAttributes.MAX_HEALTH);
                // #endif
                if (health != null && value > p.getMaxHealth()) health.setBaseValue(value);
                p.setHealth(value);
            }
            case "player.setFood" -> {
                int food = Math.min(20, Math.max(0, r.integer(1)));
                p.getFoodData().setFoodLevel(food);
                p.getFoodData().setSaturation(Math.min(5, food));
            }
            case "player.effect" -> effect(p, r.arg(1), r.ticks(), r.integer(3, 1));
            case "player.teleport" -> {
                int i = implicit ? 0 : 1;
                p.teleportTo(r.number(i), r.number(i + 1), r.number(i + 2));
            }
            case "player.lookAt" -> p.lookAt(EntityAnchorArgument.Anchor.EYES,
                    new Vec3(r.number(1), r.number(2), r.number(3)));
            case "player.setFlying" -> {
                p.getAbilities().mayfly = r.flag(1);
                p.getAbilities().flying = r.flag(1) && r.flag(2);
                p.onUpdateAbilities();
            }
            case "player.setSpeed" -> {
                if (r.flag(1)) p.getAbilities().setFlyingSpeed(r.decimal(2, 0.05f));
                else p.getAbilities().setWalkingSpeed(r.decimal(2, 0.1f));
                p.onUpdateAbilities();
            }
            case "player.setGod" -> {
                p.getAbilities().invulnerable = r.flag(1);
                p.onUpdateAbilities();
            }
        }
        return null;
    }

    private void mergeBlock(Request r) throws CommandSyntaxException {
        var level = world(r.arg(4));
        var position = pos(r);
        var block = level.getBlockEntity(position);
        if (block == null) return;
        var tag = parseTag(r.arg(3));
        var data = new BlockDataAccessor(block, position);
        DeviceEntity tile = block instanceof DeviceEntity d ? d : null;
        var previous = tile == null ? null : tile.location();
        int oldId = tile == null ? 0 : tile.id;
        data.setData(data.getData().merge(tag));
        if (tile == null) return;

        // The vanilla data command changes the tile without running either configuration GUI.
        var index = Locations.get(server, tile.screen);
        var next = tile.location();
        if (oldId != tile.id || !previous.equals(next)) index.remove(oldId, previous);
        if (tile.screen) {
            index.add(tile.id, next);
            tile.sync();
        } else {
            boolean current = tile.getBlockState().getValue(IoBlock.OUTPUT);
            // #if >=1.21.5
            boolean output = tag.getBooleanOr("Mode", current);
            // #else
            boolean output = tag.contains("Mode") ? tag.getBoolean("Mode") : current;
            // #endif
            IoBlock.configure(level, tile, tile.id, output);
        }
    }

    private void updateEntity(Entity entity, Request r) throws CommandSyntaxException {
        switch (r.method()) {
            case "entity.setNoGravity" -> entity.setNoGravity(r.flag(1));
            case "entity.setNbt" -> mergeEntity(entity, r.arg(1));
            case "entity.teleport" -> {
                entity.teleportTo(r.number(1), r.number(2), r.number(3));
                if (!(entity instanceof ServerPlayer)) velocity(entity, Vec3.ZERO);
            }
            case "entity.setVelocity" -> velocity(entity, new Vec3(r.number(1), r.number(2), r.number(3)));
        }
    }

    private void velocity(Entity entity, Vec3 motion) {
        entity.setDeltaMovement(motion);
        var packet = new ClientboundSetEntityMotionPacket(entity);
        for (var player : ((ServerLevel)entity.level()).players()) player.connection.send(packet);
    }

    private String entities(Request r) {
        var origin = new Vec3(r.number(0), r.number(1), r.number(2));
        double radius = r.radius();
        var box = new AABB(origin, origin).inflate(radius);
        var list = new StringJoiner("|");
        for (var e : world(r.arg(4)).getEntitiesOfClass(Entity.class, box)) {
            list.add(String.format(Locale.ROOT, "%d,%s,%.2f,%.2f,%.2f", e.getId(),
                    // #if >=1.15
                    BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()), e.getX(), e.getY(), e.getZ()));
                    // #else
                    BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()), e.x, e.y, e.z));
                    // #endif
        }
        return list.toString();
    }

    private String spawn(Request r) {
        var level = world(r.arg(6));
        var type = BuiltInRegistries.ENTITY_TYPE.getOptional(id(r.arg(3))).orElse(null);
        if (type == null) return "-1";
        Entity entity = GameApi.create(type, level);
        if (entity == null) return "-1";
        float yaw = r.decimal(4, 0), pitch = r.decimal(5, 0);
        entity.setPos(r.number(0), r.number(1), r.number(2));
        // #if >=1.17
        entity.setYRot(yaw);
        entity.setXRot(pitch);
        // #else
        entity.yRot = yaw;
        entity.xRot = pitch;
        // #endif
        entity.setYHeadRot(yaw);
        entity.setYBodyRot(yaw);
        if (entity instanceof Projectile) entity.setDeltaMovement(Vec3.directionFromRotation(pitch, yaw).scale(0.01));
        return level.addFreshEntity(entity) ? Integer.toString(entity.getId()) : "-1";
    }

    private void setBlock(Request r) {
        String input = r.arg(3);
        int bracket = input.indexOf('[');
        var block = BuiltInRegistries.BLOCK.getOptional(id(bracket < 0 ? input : input.substring(0, bracket))).orElse(null);
        if (block == null) return;
        BlockState state = block.defaultBlockState();
        if (bracket >= 0 && input.endsWith("]")) {
            for (String pair : input.substring(bracket + 1, input.length() - 1).split(",")) {
                String[] parts = pair.split("=", 2);
                var prop = block.getStateDefinition().getProperty(parts[0].trim());
                if (prop == null || parts.length != 2) return;
                state = setValue(state, prop, parts[1].trim());
            }
        }
        world(r.arg(4)).setBlock(pos(r), state, 3);
    }

    private static <T extends Comparable<T>> BlockState setValue(BlockState state, Property<T> prop, String value) {
        return prop.getValue(value).map(v -> state.setValue(prop, v))
                .orElseThrow(() -> new IllegalArgumentException("Invalid block property"));
    }

    private void setSign(Request r) {
        var level = world(r.arg(7));
        var pos = pos(r);
        if (level.getBlockEntity(pos) instanceof SignBlockEntity sign) {
            GameApi.writeSign(sign, r);
            sign.setChanged();
            level.sendBlockUpdated(pos, sign.getBlockState(), sign.getBlockState(), 3);
        }
    }
}
