package org.taskchou.mcapibridge;

import net.minecraft.server.level.ServerPlayer;
// #if >=1.19.3
import net.minecraft.world.item.CreativeModeTabs;
// #endif
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
// #if >=1.20
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
// #endif
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
// #if >=1.18
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
// #else
import net.minecraftforge.fmlserverevents.FMLServerStartedEvent;
import net.minecraftforge.fmlserverevents.FMLServerStoppingEvent;
// #endif
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import org.taskchou.mcapibridge.block.*;

@Mod("mcapibridge")
public final class ForgeBridge {
    // #if <1.20.4
    public ForgeBridge() {
        var context = FMLJavaModLoadingContext.get();
    // #else
    // #if ==1.21
    // Forge 51 instantiates Java mods through their no-argument constructor.
    public ForgeBridge() {
        var context = FMLJavaModLoadingContext.get();
    // #else
    public ForgeBridge(FMLJavaModLoadingContext context) {
    // #endif
    // #endif
        var blocks = DeferredRegister.create(ForgeRegistries.BLOCKS, "mcapibridge");
        var items = DeferredRegister.create(ForgeRegistries.ITEMS, "mcapibridge");
        // #if >=1.19
        var types = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, "mcapibridge");
        // #else
        var types = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITIES, "mcapibridge");
        // #endif
        var screen = blocks.register("screen", () -> new ScreenBlock(GameApi.blockProperties("screen")));
        var io = blocks.register("io", () -> new IoBlock(GameApi.blockProperties("io")));
        var screenItem = items.register("screen", () -> new DeviceItem(screen.get(), "screen"));
        var ioItem = items.register("io", () -> new DeviceItem(io.get(), "io"));
        Devices.screenType = types.register("screen_block_entity", () -> type(screen.get()));
        Devices.ioType = types.register("io_block_entity", () -> type(io.get()));

        // #if >=1.21.6
        var bus = context.getModBusGroup();
        // #if >=1.21.9
        var tabs = BuildCreativeModeTabContentsEvent.BUS;
        // #else
        var tabs = BuildCreativeModeTabContentsEvent.getBus(bus);
        // #endif
        ServerStartedEvent.BUS.addListener(event -> BridgeServer.start(event.getServer()));
        ServerStoppingEvent.BUS.addListener(event -> BridgeServer.stop(event.getServer()));
        ServerChatEvent.BUS.addListener(event -> { BridgeServer.chat(event.getPlayer(), event.getMessage().getString()); });
        TickEvent.ServerTickEvent.Post.BUS.addListener(event -> BridgeServer.tick());
        PlayerEvent.PlayerLoggedInEvent.BUS.addListener(ForgeBridge::joined);
        PlayerEvent.PlayerLoggedOutEvent.BUS.addListener(ForgeBridge::left);
        PlayerEvent.PlayerChangedDimensionEvent.BUS.addListener(ForgeBridge::changed);
        // #else
        var bus = context.getModEventBus();
        var tabs = bus;
        var events = net.minecraftforge.common.MinecraftForge.EVENT_BUS;
        // #if >=1.18
        events.addListener((ServerStartedEvent event) -> BridgeServer.start(event.getServer()));
        events.addListener((ServerStoppingEvent event) -> BridgeServer.stop(event.getServer()));
        // #else
        events.addListener((FMLServerStartedEvent event) -> BridgeServer.start(event.getServer()));
        events.addListener((FMLServerStoppingEvent event) -> BridgeServer.stop(event.getServer()));
        // #endif
        // #if >=1.19.3
        events.addListener((ServerChatEvent event) -> BridgeServer.chat(event.getPlayer(), event.getMessage().getString()));
        // #else
        // #if >=1.19.1
        events.addListener((ServerChatEvent.Submitted event) -> BridgeServer.chat(event.getPlayer(), event.getMessage().getString()));
        // #else
        events.addListener((ServerChatEvent event) -> {
            if (event.getPlayer() != null) BridgeServer.chat(event.getPlayer(), event.getMessage());
        });
        // #endif
        // #endif
        // #if <1.20.4
        events.addListener((TickEvent.ServerTickEvent event) -> {
            if (event.phase == TickEvent.Phase.END) BridgeServer.tick();
        });
        // #else
        events.addListener((TickEvent.ServerTickEvent.Post event) -> BridgeServer.tick());
        // #endif
        events.addListener(ForgeBridge::joined);
        events.addListener(ForgeBridge::left);
        events.addListener(ForgeBridge::changed);
        // #endif
        blocks.register(bus);
        items.register(bus);
        types.register(bus);
        // #if >=1.20
        tabs.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(screenItem.get());
            if (event.getTabKey() == CreativeModeTabs.REDSTONE_BLOCKS) event.accept(ioItem.get());
        });
        // #else
        // #if >=1.19.3
        tabs.addListener((net.minecraftforge.event.CreativeModeTabEvent.BuildContents event) -> {
            if (event.getTab() == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(screenItem.get());
            if (event.getTab() == CreativeModeTabs.REDSTONE_BLOCKS) event.accept(ioItem.get());
        });
        // #endif
        // #endif

        Network.register();
        if (FMLEnvironment.dist.isClient()) org.taskchou.mcapibridge.client.ForgeClient.register(context);
    }

    private static BlockEntityType<DeviceEntity> type(Block block) {
        // #if >=1.21.2
        return new BlockEntityType<>(DeviceEntity::new, java.util.Set.of(block));
        // #else
        return BlockEntityType.Builder.of(DeviceEntity::new, block).build(null);
        // #endif
    }

    private static void joined(PlayerEvent.PlayerLoggedInEvent event) {
        // #if >=1.19
        if (event.getEntity() instanceof ServerPlayer player) BridgeServer.joined(player);
        // #else
        if (event.getPlayer() instanceof ServerPlayer player) BridgeServer.joined(player);
        // #endif
    }

    private static void left(PlayerEvent.PlayerLoggedOutEvent event) {
        // #if >=1.19
        if (event.getEntity() instanceof ServerPlayer player) BridgeServer.left(player);
        // #else
        if (event.getPlayer() instanceof ServerPlayer player) BridgeServer.left(player);
        // #endif
    }

    private static void changed(PlayerEvent.PlayerChangedDimensionEvent event) {
        // #if >=1.19
        if (event.getEntity() instanceof ServerPlayer player) BridgeServer.dimensionChanged(player);
        // #else
        if (event.getPlayer() instanceof ServerPlayer player) BridgeServer.dimensionChanged(player);
        // #endif
    }
}
