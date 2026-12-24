package org.taskchou.mcapibridge.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import org.taskchou.mcapibridge.BridgeServer;

public final class IoBlock extends DeviceBlock {
    public static final BooleanProperty OUTPUT = BooleanProperty.create("output_mode");

    public IoBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(OUTPUT, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(OUTPUT); }

    @Override public boolean isSignalSource(BlockState state) { return true; }

    @Override public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return !state.getValue(OUTPUT) && level.getBlockEntity(pos) instanceof DeviceEntity device ? device.power : 0;
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block,
                                // #if >=1.21.2
                                net.minecraft.world.level.redstone.Orientation orientation,
                                // #else
                                BlockPos source,
                                // #endif
                                boolean moved) {
        if (level instanceof ServerLevel server && state.getValue(OUTPUT)
                && level.getBlockEntity(pos) instanceof DeviceEntity device) {
            int current = server.getBestNeighborSignal(pos);
            if (current != device.power) {
                device.power = current;
                device.sync();
                BridgeServer.event("io.update," + device.id + "," + current);
            }
        }
    }

    public static void configure(ServerLevel level, DeviceEntity device, int id, boolean output) {
        BlockPos pos = device.getBlockPos();
        var old = device.getBlockState();
        device.unregister();
        device.id = id;
        if (old.getValue(OUTPUT) != output) device.power = 0;
        level.setBlock(pos, old.setValue(OUTPUT, output), 3);
        if (output) device.power = level.getBestNeighborSignal(pos);
        Locations.get(level.getServer(), false).add(id, device.location());
        device.sync();
        level.updateNeighborsAt(pos, old.getBlock());
    }
}
