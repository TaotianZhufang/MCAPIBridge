package org.taskchou.mcapibridge.block;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.taskchou.mcapibridge.GameApi;
import org.taskchou.mcapibridge.Devices;
// #if >=26.4
import net.minecraft.core.HolderGetter;
// #else
// #if >=1.20.5
import net.minecraft.core.HolderLookup;
// #endif
// #endif

/** Screen tiles and IO ports keep separate registry IDs and their existing NBT fields. */
public final class DeviceEntity extends BlockEntity {
    public final boolean screen;
    public int id, power;
    public int width = 1, height = 1, gridX, gridY;

    // #if >=1.17
    public DeviceEntity(BlockPos pos, BlockState state) {
        super((state.getBlock() instanceof ScreenBlock ? Devices.screenType : Devices.ioType).get(), pos, state);
        screen = state.getBlock() instanceof ScreenBlock;
        id = screen ? 0 : 1;
    }
    // #else
    public DeviceEntity(boolean screen) {
        super((screen ? Devices.screenType : Devices.ioType).get());
        this.screen = screen;
        id = screen ? 0 : 1;
    }

    @Override public double getViewDistance() { return 256.0 * 256.0; }
    // #endif

    public void sync() {
        setChanged();
        if (level instanceof ServerLevel server) {
            server.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            // #if <1.18
            // These clients only accept a fixed list of vanilla block entity packet IDs.
            // A full chunk still carries getUpdateTag(). Send live changes only to its watchers.
            // A script can place and configure a tile in the same tick. The chunk delta
            // is batched until later, so put the block in place before the state packet.
            var block = new net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket(server, getBlockPos());
            var change = new org.taskchou.mcapibridge.Wire.State(getBlockPos(), screen, id, power,
                    width, height, gridX, gridY);
            server.getChunkSource().chunkMap.getPlayers(new net.minecraft.world.level.ChunkPos(getBlockPos()), false)
                    .forEach(player -> {
                        player.connection.send(block);
                        org.taskchou.mcapibridge.Network.send(player, change);
                    });
            // #endif
        }
    }

    public Locations.Point location() {
        String dimension = GameApi.dimension(level);
        var p = getBlockPos();
        if (!screen) return new Locations.Point(p.getX(), p.getY(), p.getZ(), dimension);
        var face = getBlockState().getValue(ScreenBlock.FACING);
        var right = face.getCounterClockWise();
        double offset = (width - 1) * 0.5 - gridX;
        return new Locations.Point(
                p.getX() + 0.5 + face.getStepX() * 0.5 + right.getStepX() * offset,
                p.getY() + height * 0.5 - gridY,
                p.getZ() + 0.5 + face.getStepZ() * 0.5 + right.getStepZ() * offset, dimension);
    }

    public void unregister() {
        if (level instanceof ServerLevel server) {
            Locations.get(server.getServer(), screen).remove(id, location());
        }
    }

    // #if >=1.21.5
    @Override public void preRemoveSideEffects(BlockPos pos, BlockState oldState) {
        unregister();
        super.preRemoveSideEffects(pos, oldState);
    }
    // #endif

    @Override
    // #if >=1.21.6
    protected void saveAdditional(net.minecraft.world.level.storage.ValueOutput tag) {
        super.saveAdditional(tag);
    // #else
    // #if >=1.20.5
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.saveAdditional(tag, provider);
    // #else
    // #if >=1.18
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
    // #else
    public CompoundTag save(CompoundTag tag) {
        super.save(tag);
    // #endif
    // #endif
    // #endif
        if (screen) {
            tag.putInt("ScreenId", id);
            tag.putInt("W", width); tag.putInt("H", height);
            tag.putInt("GX", gridX); tag.putInt("GY", gridY);
        } else {
            tag.putInt("Channel", id);
            tag.putBoolean("Mode", getBlockState().getValue(IoBlock.OUTPUT));
            tag.putInt("Power", power);
        }
        // #if <1.18
        return tag;
        // #endif
    }

    @Override
    // #if >=1.21.6
    protected void loadAdditional(net.minecraft.world.level.storage.ValueInput tag) {
        super.loadAdditional(tag);
    // #else
    // #if >=1.20.5
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.loadAdditional(tag, provider);
    // #else
    // #if >=1.17
    public void load(CompoundTag tag) {
        super.load(tag);
    // #else
    // #if >=1.16
    public void load(BlockState state, CompoundTag tag) {
        super.load(state, tag);
    // #else
    public void load(CompoundTag tag) {
        super.load(tag);
    // #endif
    // #endif
    // #endif
    // #endif
        // #if >=1.21.5
        id = screen ? tag.getIntOr("ScreenId", 0) : tag.getIntOr("Channel", 1);
        width = Math.max(1, tag.getIntOr("W", 1));
        height = Math.max(1, tag.getIntOr("H", 1));
        gridX = tag.getIntOr("GX", 0); gridY = tag.getIntOr("GY", 0);
        power = tag.getIntOr("Power", 0);
        // #else
        id = tag.getInt(screen ? "ScreenId" : "Channel");
        width = Math.max(1, tag.getInt("W"));
        height = Math.max(1, tag.getInt("H"));
        gridX = tag.getInt("GX"); gridY = tag.getInt("GY");
        power = tag.getInt("Power");
        // #endif
        power = Math.max(0, Math.min(15, power));
        sanitizeLayout();
    }

    public void sanitizeLayout() {
        if ((long)width * height > 2000 || width < 1 || height < 1 || gridX < 0 || gridY < 0
                || gridX >= width || gridY >= height) {
            width = height = 1;
            gridX = gridY = 0;
        }
    }

    // #if >=1.18
    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
    // #endif

    @Override
    // #if >=1.20.5
    // #if >=26.4
    public CompoundTag getUpdateTag(HolderGetter.Provider provider) {
    // #else
    public CompoundTag getUpdateTag(HolderLookup.Provider provider) {
    // #endif
        return saveWithoutMetadata(provider);
    }
    // #else
    // #if >=1.18
    public CompoundTag getUpdateTag() { return saveWithoutMetadata(); }
    // #else
    public CompoundTag getUpdateTag() { return save(new CompoundTag()); }
    // #endif
    // #endif
}
