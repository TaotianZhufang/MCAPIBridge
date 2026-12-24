package org.taskchou.mcapibridge;

import net.minecraft.world.level.block.entity.BlockEntityType;
import org.taskchou.mcapibridge.block.DeviceEntity;

import java.util.function.Supplier;

/** Resolved lazily to respect Forge's deferred registry lifecycle. */
public final class Devices {
    private Devices() {}
    public static Supplier<BlockEntityType<DeviceEntity>> screenType;
    public static Supplier<BlockEntityType<DeviceEntity>> ioType;
}
