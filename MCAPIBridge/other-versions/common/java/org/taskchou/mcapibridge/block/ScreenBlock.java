package org.taskchou.mcapibridge.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
// #if >=1.16.2
import net.minecraft.world.item.context.BlockPlaceContext;
// #else
import net.minecraft.world.item.BlockPlaceContext;
// #endif
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.taskchou.mcapibridge.GameApi;

import java.util.*;

public final class ScreenBlock extends DeviceBlock {
    public static final net.minecraft.world.level.block.state.properties.EnumProperty<Direction> FACING =
            BlockStateProperties.HORIZONTAL_FACING;
    private static final int MAX_TILES = 2000;

    // #if <1.16
    @Override public int getLightEmission(BlockState state) { return 15; }
    // #endif

    public ScreenBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    // Project onto the horizontal axis as seen by the viewer. This also handles east/west walls.
    private static int column(BlockPos p, Direction right) {
        return p.getX() * right.getStepX() + p.getZ() * right.getStepZ();
    }

    public static void configure(ServerLevel level, ServerPlayer player, DeviceEntity start, int id) {
        var face = start.getBlockState().getValue(FACING);
        var right = face.getCounterClockWise();
        var adjacent = java.util.Arrays.asList(Direction.UP, Direction.DOWN, right, right.getOpposite());
        var queue = new ArrayDeque<BlockPos>();
        var positions = new HashSet<BlockPos>();
        queue.add(start.getBlockPos());
        positions.add(start.getBlockPos());
        while (!queue.isEmpty() && positions.size() <= MAX_TILES) {
            BlockPos pos = queue.removeFirst();
            for (Direction step : adjacent) {
                var next = pos.relative(step);
                if (positions.contains(next) || !level.hasChunkAt(next)) continue;
                var state = level.getBlockState(next);
                if (state.getBlock() instanceof ScreenBlock && state.getValue(FACING) == face) {
                    positions.add(next);
                    queue.addLast(next);
                }
            }
        }
        var x = positions.stream().mapToInt(p -> column(p, right)).summaryStatistics();
        var y = positions.stream().mapToInt(BlockPos::getY).summaryStatistics();
        int w = x.getMax() - x.getMin() + 1, h = y.getMax() - y.getMin() + 1;
        if (positions.size() > MAX_TILES) {
            GameApi.message(player, Component.translatable("mcapibridge.msg.config.error.size", MAX_TILES), true);
            return;
        }
        if (w * h != positions.size()) {
            GameApi.message(player, Component.translatable("mcapibridge.msg.config.error.shape", positions.size(), w * h), true);
            return;
        }
        var tiles = new ArrayList<DeviceEntity>();
        for (BlockPos p : positions) {
            if (!(level.getBlockEntity(p) instanceof DeviceEntity tile) || !tile.screen) return;
            tiles.add(tile);
        }
        for (var tile : tiles) {
            tile.unregister();
            tile.id = id;
            tile.width = w; tile.height = h;
            tile.gridX = column(tile.getBlockPos(), right) - x.getMin();
            tile.gridY = tile.getBlockPos().getY() - y.getMin();
            tile.sync();
        }
        Locations.get(level.getServer(), true).add(id, start.location());
        GameApi.message(player, Component.translatable("mcapibridge.msg.config.success", w, h, id), true);
    }
}
