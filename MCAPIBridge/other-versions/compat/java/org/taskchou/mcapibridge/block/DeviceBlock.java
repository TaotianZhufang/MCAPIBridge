package org.taskchou.mcapibridge.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.taskchou.mcapibridge.Network;
import org.taskchou.mcapibridge.Wire;

public abstract class DeviceBlock extends Block implements EntityBlock {
    protected DeviceBlock(Properties properties) { super(properties); }

    // #if >=1.17
    @Override public DeviceEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DeviceEntity(pos, state);
    }
    // #else
    @Override public DeviceEntity newBlockEntity(net.minecraft.world.level.BlockGetter level) {
        return new DeviceEntity(this instanceof ScreenBlock);
    }
    // #endif

    @Override
    // #if >=1.20.5
    public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
    // #else
    // #if >=1.15
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
    // #else
    public boolean use(BlockState state, Level level, BlockPos pos, Player player,
    // #endif
                                 net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
    // #endif
        if (player instanceof ServerPlayer serverPlayer && level.getBlockEntity(pos) instanceof DeviceEntity device) {
            Network.send(serverPlayer, new Wire.Config(pos, device.screen, device.id,
                    !device.screen && state.getValue(IoBlock.OUTPUT)));
        }
        // #if >=1.15
        return InteractionResult.SUCCESS;
        // #else
        return true;
        // #endif
    }

    // #if <1.21.5
    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean piston) {
        if (next.getBlock() != this && level.getBlockEntity(pos) instanceof DeviceEntity device) {
            device.unregister();
        }
        super.onRemove(state, level, pos, next, piston);
    }
    // #endif
}
