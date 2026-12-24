package org.taskchou.mcapibridge.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraftforge.common.MinecraftForge;
// #if >=1.14.4
import net.minecraftforge.event.TickEvent;
// #else
import net.minecraftforge.fml.common.gameevent.TickEvent;
// #endif
import net.minecraftforge.fml.client.registry.ClientRegistry;
import org.taskchou.mcapibridge.Devices;
import org.taskchou.mcapibridge.Network;
import org.taskchou.mcapibridge.block.DeviceEntity;

public final class ForgeClient {
    private ForgeClient() {}
    private static boolean connected;

    public static void setup() {
        ClientBridge.init(Network::send);
        ClientBridge.keys(ClientRegistry::registerKeyBinding);
        // #if >=1.15
        // #if >=1.15.1
        ClientRegistry.bindTileEntityRenderer(Devices.screenType.get(), DeviceRenderer::new);
        ClientRegistry.bindTileEntityRenderer(Devices.ioType.get(), DeviceRenderer::new);
        // #else
        var dispatcher = BlockEntityRenderDispatcher.instance;
        ClientRegistry.bindTileEntityRenderer(Devices.screenType.get(), new DeviceRenderer(dispatcher));
        ClientRegistry.bindTileEntityRenderer(Devices.ioType.get(), new DeviceRenderer(dispatcher));
        // #endif
        // #else
        ClientRegistry.bindTileEntitySpecialRenderer(DeviceEntity.class,
                new DeviceRenderer(BlockEntityRenderDispatcher.instance));
        // #endif
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent e) -> {
            if (e.phase != TickEvent.Phase.END) return;
            boolean inGame = Minecraft.getInstance().level != null;
            if (connected && !inGame) ClientBridge.disconnect();
            connected = inGame;
            ClientBridge.tick();
        });
    }
}
