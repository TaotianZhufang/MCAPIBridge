package org.taskchou.mcapibridge;

import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import org.taskchou.mcapibridge.block.ScreenBlock;
import org.taskchou.mcapibridge.block.ScreenBlockEntity;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Check the entire wall before modifying any tile. Track each wall by its front centre. */
public final class LegacyScreens {
    private static final int LIMIT = 2000;

    private static int column(BlockPos p, Direction right) {
        return p.getX() * right.getOffsetX() + p.getZ() * right.getOffsetZ();
    }

    static Vec3d centre(ScreenBlockEntity tile, Direction face) {
        var right = face.rotateYCounterclockwise();
        double offset = (tile.width - 1) / 2.0 - tile.gridX;
        BlockPos p = tile.getPos();
        return new Vec3d(p.getX() + .5 + .5 * face.getOffsetX() + right.getOffsetX() * offset,
                p.getY() + tile.height / 2.0 - tile.gridY,
                p.getZ() + .5 + .5 * face.getOffsetZ() + right.getOffsetZ() * offset);
    }

    public static void remove(ServerWorld world, ScreenBlockEntity tile, Direction face) {
        remove(world, tile.screenId, centre(tile, face));
    }

    static void remove(ServerWorld world, int id, Vec3d point) {
        var state = ScreenDataState.getServerState(world.getServer());
        var locations = state.getScreens(id);
        if (locations.isEmpty()) return;
        String dimension = world.getRegistryKey().getValue().toString();
        if (locations.removeIf(p -> dimension.equals(p.dimension) && point.squaredDistanceTo(p.x, p.y, p.z) < 1.0e-6)) {
            if (locations.isEmpty()) state.removeScreen(id);
            else state.markDirty();
        }
    }

    public static void configure(ServerWorld world, BlockPos start, ServerPlayerEntity player, Direction face, int id) {
        if (player.getServerWorld() != world) return;
        var right = face.rotateYCounterclockwise();
        var adjacent = List.of(Direction.UP, Direction.DOWN, right, right.getOpposite());
        Map<BlockPos, ScreenBlockEntity> tiles = new HashMap<>();
        var queue = new ArrayDeque<BlockPos>();
        queue.add(start);
        while (!queue.isEmpty()) {
            var pos = queue.removeFirst();
            if (tiles.containsKey(pos) || !world.isChunkLoaded(pos)) continue;
            var state = world.getBlockState(pos);
            if (!(state.getBlock() instanceof ScreenBlock) || state.get(ScreenBlock.FACING) != face) continue;
            if (!(world.getBlockEntity(pos) instanceof ScreenBlockEntity tile)) return;
            if (tiles.size() == LIMIT) {
                player.sendMessage(Text.translatable("mcapibridge.msg.config.error.size", LIMIT), true);
                return;
            }
            tiles.put(pos, tile);
            for (var step : adjacent) queue.addLast(pos.offset(step));
        }
        if (tiles.isEmpty()) return;
        var x = tiles.keySet().stream().mapToInt(p -> column(p, right)).summaryStatistics();
        var y = tiles.keySet().stream().mapToInt(BlockPos::getY).summaryStatistics();
        int width = x.getMax() - x.getMin() + 1;
        int height = y.getMax() - y.getMin() + 1;
        if (tiles.size() != width * height) {
            player.sendMessage(Text.translatable("mcapibridge.msg.config.error.shape", tiles.size(), width * height), true);
            return;
        }
        for (var tile : tiles.values()) {
            remove(world, tile, face);
            tile.screenId = id;
            tile.width = width;
            tile.height = height;
            tile.gridX = column(tile.getPos(), right) - x.getMin();
            tile.gridY = tile.getPos().getY() - y.getMin();
            tile.markDirty();
            world.getChunkManager().markForUpdate(tile.getPos());
        }
        ScreenDataState.getServerState(world.getServer()).addScreen(id, centre(tiles.get(start), face),
                world.getRegistryKey().getValue().toString());
        player.sendMessage(Text.translatable("mcapibridge.msg.config.success", width, height, id), true);
    }
}
