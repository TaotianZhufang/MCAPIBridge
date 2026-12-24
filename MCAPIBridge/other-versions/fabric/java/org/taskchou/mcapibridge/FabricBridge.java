package org.taskchou.mcapibridge;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
// #if >=1.19.2
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
// #endif
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
// #if >=26.1
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;
// #else
// #if >=1.19.3
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
// #endif
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
// #endif
import net.minecraft.core.Registry;
// #if >=1.19.3
import net.minecraft.core.registries.BuiltInRegistries;
// #endif
// #if >=1.19.3
import net.minecraft.world.item.CreativeModeTabs;
// #endif
import org.taskchou.mcapibridge.block.*;
import static org.taskchou.mcapibridge.GameApi.id;

public final class FabricBridge implements ModInitializer {
    @Override public void onInitialize() {
        var screen = Registry.register(BuiltInRegistries.BLOCK, id("mcapibridge:screen"),
                new ScreenBlock(GameApi.blockProperties("screen")));
        var io = Registry.register(BuiltInRegistries.BLOCK, id("mcapibridge:io"),
                new IoBlock(GameApi.blockProperties("io")));
        var screenItem = Registry.register(BuiltInRegistries.ITEM, id("mcapibridge:screen"), new DeviceItem(screen, "screen"));
        var ioItem = Registry.register(BuiltInRegistries.ITEM, id("mcapibridge:io"), new DeviceItem(io, "io"));
        var screenType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id("mcapibridge:screen_block_entity"),
                FabricBlockEntityTypeBuilder.create(DeviceEntity::new, screen).build());
        var ioType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id("mcapibridge:io_block_entity"),
                FabricBlockEntityTypeBuilder.create(DeviceEntity::new, io).build());
        Devices.screenType = () -> screenType;
        Devices.ioType = () -> ioType;

        // #if >=26.1
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(out -> out.accept(screenItem));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.REDSTONE_BLOCKS).register(out -> out.accept(ioItem));
        ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register(
        // #else
        // #if >=1.19.3
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(out -> out.accept(screenItem));
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.REDSTONE_BLOCKS).register(out -> out.accept(ioItem));
        // #endif
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register(
        // #endif
                (player, oldWorld, newWorld) -> BridgeServer.dimensionChanged(player));
        Network.register();
        ServerLifecycleEvents.SERVER_STARTED.register(BridgeServer::start);
        ServerLifecycleEvents.SERVER_STOPPING.register(BridgeServer::stop);
        ServerTickEvents.END_SERVER_TICK.register(server -> BridgeServer.tick());
        // #if >=1.20
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> BridgeServer.joined(handler.getPlayer()));
        // #else
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> BridgeServer.joined(handler.player));
        // #endif
        // #if >=1.20
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> BridgeServer.left(handler.getPlayer()));
        // #else
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> BridgeServer.left(handler.player));
        // #endif
        // #if >=1.19.2
        ServerMessageEvents.CHAT_MESSAGE.register((message, player, params) ->
                // #if >=1.19.3
                BridgeServer.chat(player, message.decoratedContent().getString()));
                // #else
                BridgeServer.chat(player, message.serverContent().getString()));
                // #endif
        // #endif
    }
}
