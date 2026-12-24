package org.taskchou.mcapibridge.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import org.taskchou.mcapibridge.Devices;
import org.taskchou.mcapibridge.GameApi;
import org.taskchou.mcapibridge.Network;
import org.taskchou.mcapibridge.Wire;
// #if >=26.4
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.core.Registry;
// #else
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
// #endif

public final class FabricClient implements ClientModInitializer {
    @Override public void onInitializeClient() {
        // #if >=1.20.5
        ClientBridge.init(input -> {
            if (ClientPlayNetworking.canSend(Network.Input.TYPE)) ClientPlayNetworking.send(new Network.Input(input));
        });
        ClientPlayNetworking.registerGlobalReceiver(Network.Output.TYPE,
                (payload, context) -> Wire.client.accept(payload.value().value()));
        // #else
        ClientBridge.init(input -> {
            if (!ClientPlayNetworking.canSend(Network.INPUT)) return;
            var buf = net.fabricmc.fabric.api.networking.v1.PacketByteBufs.create();
            input.write(buf);
            ClientPlayNetworking.send(Network.INPUT, buf);
        });
        ClientPlayNetworking.registerGlobalReceiver(Network.OUTPUT, (client, handler, buf, reply) -> {
            var packet = Wire.Output.read(buf);
            client.execute(() -> Wire.client.accept(packet.value()));
        });
        // #endif
        // #if >=26.1
        ClientBridge.keys(net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper::registerKeyMapping);
        // #else
        ClientBridge.keys(net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper::registerKeyBinding);
        // #endif
        // #if >=26.4
        var registry = BuiltInClientRegistries.BLOCK_ENTITY_RENDERER;
        Registry.register(registry, GameApi.id("mcapibridge:screen_block_entity"), DeviceRenderer.provider());
        Registry.register(registry, GameApi.id("mcapibridge:io_block_entity"), DeviceRenderer.provider());
        // #else
        // #if >=1.19
        BlockEntityRenderers.register(Devices.screenType.get(), DeviceRenderer::new);
        BlockEntityRenderers.register(Devices.ioType.get(), DeviceRenderer::new);
        // #else
        var registry = net.fabricmc.fabric.api.client.rendereregistry.v1.BlockEntityRendererRegistry.INSTANCE;
        registry.register(Devices.screenType.get(), DeviceRenderer::new);
        registry.register(Devices.ioType.get(), DeviceRenderer::new);
        // #endif
        // #endif
        ClientTickEvents.END_CLIENT_TICK.register(client -> ClientBridge.tick());
        // Some Fabric versions fire DISCONNECT on Netty. Closing a GPU texture there is unsafe.
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(ClientBridge::disconnect));
        // A final queued disconnect may never run when the game itself is stopping.
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> ClientBridge.disconnect());
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> ClientBridge.options(screen));
    }
}
