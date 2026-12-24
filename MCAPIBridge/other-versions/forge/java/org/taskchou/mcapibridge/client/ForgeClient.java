package org.taskchou.mcapibridge.client;

import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
// #if >=1.19
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
// #endif
// #if >=1.18
import net.minecraftforge.client.event.ScreenEvent;
// #else
import net.minecraftforge.client.event.GuiScreenEvent;
// #endif
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.taskchou.mcapibridge.Devices;
import org.taskchou.mcapibridge.Network;

public final class ForgeClient {
    private ForgeClient() {}

    public static void register(FMLJavaModLoadingContext context) {
        ClientBridge.init(Network::send);
        // #if >=1.21.6
        var bus = context.getModBusGroup();
        // #if >=1.21.9
        RegisterKeyMappingsEvent.BUS.addListener(event -> ClientBridge.keys(event::register));
        // #if >=26.4
        var renderers = net.minecraftforge.registries.DeferredRegister.create(
                net.minecraft.client.core.registries.ClientRegistries.BLOCK_ENTITY_RENDERER, "mcapibridge");
        renderers.register("screen_block_entity", DeviceRenderer::provider);
        renderers.register("io_block_entity", DeviceRenderer::provider);
        renderers.register(bus);
        // #else
        EntityRenderersEvent.RegisterRenderers.BUS.addListener(ForgeClient::renderers);
        // #endif
        // #else
        RegisterKeyMappingsEvent.getBus(bus).addListener(event -> ClientBridge.keys(event::register));
        EntityRenderersEvent.RegisterRenderers.getBus(bus).addListener(ForgeClient::renderers);
        // #endif
        ClientPlayerNetworkEvent.LoggingOut.BUS.addListener(event -> ClientBridge.disconnect());
        ScreenEvent.Init.Post.BUS.addListener(event -> ClientBridge.options(event.getScreen()));
        TickEvent.ClientTickEvent.Post.BUS.addListener(event -> ClientBridge.tick());
        // #else
        var bus = context.getModEventBus();
        // #if >=1.19
        bus.addListener((RegisterKeyMappingsEvent event) -> ClientBridge.keys(event::register));
        // #else
        bus.addListener((net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent event) ->
                // #if >=1.18
                ClientBridge.keys(net.minecraftforge.client.ClientRegistry::registerKeyBinding));
                // #else
                ClientBridge.keys(net.minecraftforge.fmlclient.registry.ClientRegistry::registerKeyBinding));
                // #endif
        // #endif
        bus.addListener(ForgeClient::renderers);
        var events = net.minecraftforge.common.MinecraftForge.EVENT_BUS;
        // #if >=1.19
        events.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> ClientBridge.disconnect());
        events.addListener((ScreenEvent.Init.Post event) -> ClientBridge.options(event.getScreen()));
        // #else
        events.addListener((ClientPlayerNetworkEvent.LoggedOutEvent event) -> ClientBridge.disconnect());
        // #if >=1.18
        events.addListener((ScreenEvent.InitScreenEvent.Post event) -> ClientBridge.options(event.getScreen()));
        // #else
        events.addListener((GuiScreenEvent.InitGuiEvent.Post event) -> ClientBridge.options(event.getGui()));
        // #endif
        // #endif
        // #if <1.20.4
        events.addListener((TickEvent.ClientTickEvent event) -> {
            if (event.phase == TickEvent.Phase.END) ClientBridge.tick();
        });
        // #else
        events.addListener((TickEvent.ClientTickEvent.Post event) -> ClientBridge.tick());
        // #endif
        // #endif
    }

    // #if <26.4
    private static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(Devices.screenType.get(), DeviceRenderer::new);
        event.registerBlockEntityRenderer(Devices.ioType.get(), DeviceRenderer::new);
    }
    // #endif
}
