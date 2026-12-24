package org.taskchou.mcapibridge.client;

import java.util.ArrayList;
import java.util.Arrays;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket;
import org.taskchou.mcapibridge.Devices;
import org.taskchou.mcapibridge.Network;
import org.taskchou.mcapibridge.Wire;
import org.taskchou.mcapibridge.block.DeviceEntity;

public final class FabricClient implements ClientModInitializer {
    private static boolean registered;

    @Override public void onInitializeClient() {
        ClientBridge.init(input -> {
            var connection = Minecraft.getInstance().getConnection();
            if (connection != null) connection.send(Network.packet(input));
        });
    }

    public static void keys(Options options) {
        var keys = new ArrayList<>(Arrays.asList(options.keyMappings));
        ClientBridge.keys(keys::add);
        options.keyMappings = keys.toArray(new KeyMapping[0]);
    }

    public static void tick() {
        if (!registered) {
            var dispatcher = BlockEntityRenderDispatcher.instance;
            // #if >=1.15
            dispatcher.renderers.put(Devices.screenType.get(), new DeviceRenderer(dispatcher));
            dispatcher.renderers.put(Devices.ioType.get(), new DeviceRenderer(dispatcher));
            // #else
            dispatcher.renderers.put(DeviceEntity.class, new DeviceRenderer(dispatcher));
            // #endif
            registered = true;
        }
        ClientBridge.tick();
    }

    public static boolean receive(ClientboundCustomPayloadPacket payload) {
        if (!Network.OUTPUT.equals(payload.getIdentifier())) return false;
        var buf = payload.getData(); // A copy owned by the caller.
        try {
            var packet = Wire.Output.read(buf);
            Minecraft.getInstance().execute(() -> Wire.client.accept(packet.value()));
        } finally {
            buf.release();
        }
        return true;
    }

    public static void disconnect() { ClientBridge.disconnect(); }
}
