package org.taskchou.mcapibridge;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.event.ServerChatEvent;
// #if >=1.14.4
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
// #else
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
// #endif
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.server.FMLServerStartedEvent;
import net.minecraftforge.fml.event.server.FMLServerStoppingEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.IForgeRegistryEntry;
import org.taskchou.mcapibridge.block.*;

/** Registry events are common to Forge 26–36. The earliest releases predate DeferredRegister. */
@Mod("mcapibridge")
@SuppressWarnings({"rawtypes", "unchecked"})
public final class ForgeBridge {
    private Block screen, io;

    public ForgeBridge() {
        var bus = FMLJavaModLoadingContext.get().getModEventBus();
        bus.<RegistryEvent.Register<?>, Object>addGenericListener((Class) Block.class, this::blocks);
        bus.<RegistryEvent.Register<?>, Object>addGenericListener((Class) Item.class, this::items);
        bus.<RegistryEvent.Register<?>, Object>addGenericListener((Class) BlockEntityType.class, this::types);
        bus.addListener((FMLClientSetupEvent e) -> org.taskchou.mcapibridge.client.ForgeClient.setup());
        var events = MinecraftForge.EVENT_BUS;
        events.addListener((FMLServerStartedEvent e) -> BridgeServer.start(e.getServer()));
        events.addListener((FMLServerStoppingEvent e) -> BridgeServer.stop(e.getServer()));
        events.addListener((TickEvent.ServerTickEvent e) -> {
            if (e.phase == TickEvent.Phase.END) BridgeServer.tick();
        });
        events.addListener((ServerChatEvent e) -> BridgeServer.chat(e.getPlayer(), e.getMessage()));
        events.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getPlayer() instanceof ServerPlayer player) BridgeServer.joined(player);
        });
        events.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            if (e.getPlayer() instanceof ServerPlayer player) BridgeServer.left(player);
        });
        events.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> {
            if (e.getPlayer() instanceof ServerPlayer player) BridgeServer.dimensionChanged(player);
        });
        Network.register();
    }

    // Forge grafts IForgeRegistryEntry onto the vanilla classes at launch.
    private static <T> T register(RegistryEvent.Register event, String path, T value) {
        var entry = (IForgeRegistryEntry<?>) value;
        entry.setRegistryName(GameApi.id("mcapibridge:" + path));
        event.getRegistry().register(entry);
        return value;
    }

    private void blocks(RegistryEvent.Register event) {
        screen = register(event, "screen", new ScreenBlock(GameApi.blockProperties("screen")));
        io = register(event, "io", new IoBlock(GameApi.blockProperties("io")));
    }

    private void items(RegistryEvent.Register event) {
        register(event, "screen", new DeviceItem(screen, "screen"));
        register(event, "io", new DeviceItem(io, "io"));
    }

    private void types(RegistryEvent.Register event) {
        var screenType = register(event, "screen_block_entity",
                BlockEntityType.Builder.of(() -> new DeviceEntity(true), screen).build(null));
        var ioType = register(event, "io_block_entity",
                BlockEntityType.Builder.of(() -> new DeviceEntity(false), io).build(null));
        Devices.screenType = () -> screenType;
        Devices.ioType = () -> ioType;
    }
}
