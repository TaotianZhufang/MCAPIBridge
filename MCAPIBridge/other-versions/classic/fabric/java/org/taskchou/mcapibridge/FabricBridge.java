package org.taskchou.mcapibridge;

import net.fabricmc.api.ModInitializer;
import net.minecraft.core.Registry;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.taskchou.mcapibridge.block.*;

/** Uses the loader and vanilla registries so early point releases need no backported Fabric API. */
public final class FabricBridge implements ModInitializer {
    @Override public void onInitialize() {
        var screen = register("screen", new ScreenBlock(GameApi.blockProperties("screen")), true);
        var io = register("io", new IoBlock(GameApi.blockProperties("io")), false);
        Devices.screenType = () -> screen;
        Devices.ioType = () -> io;
    }

    private static BlockEntityType<DeviceEntity> register(String path, Block block, boolean screen) {
        var id = GameApi.id("mcapibridge:" + path);
        Registry.register(Registry.BLOCK, id, block);
        Registry.register(Registry.ITEM, id, new DeviceItem(block, path));
        // #if ==1.14
        // 1.14's factory predates the set of valid blocks added in 1.14.1.
        var type = BlockEntityType.Builder.method_11035(() -> new DeviceEntity(screen)).build(null);
        // #else
        var type = BlockEntityType.Builder.of(() -> new DeviceEntity(screen), block).build(null);
        // #endif
        return Registry.register(Registry.BLOCK_ENTITY_TYPE, GameApi.id("mcapibridge:" + path + "_block_entity"), type);
    }
}
