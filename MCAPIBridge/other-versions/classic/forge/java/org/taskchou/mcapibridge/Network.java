package org.taskchou.mcapibridge;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.fml.network.NetworkDirection;
import net.minecraftforge.fml.network.NetworkRegistry;
import net.minecraftforge.fml.network.PacketDistributor;
import net.minecraftforge.fml.network.simple.SimpleChannel;

public final class Network {
    private Network() {}
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            GameApi.id("mcapibridge:bridge"), () -> "1", "1"::equals, "1"::equals);

    static void register() {
        // Forge 26 has no direction argument on messageBuilder. Check before scheduling work.
        CHANNEL.messageBuilder(Wire.Input.class, 0)
                .encoder(Wire.Input::write).decoder(Wire.Input::read)
                .consumer((packet, supplier) -> {
                    var ctx = supplier.get();
                    if (ctx.getDirection() == NetworkDirection.PLAY_TO_SERVER && ctx.getSender() != null)
                        ctx.enqueueWork(() -> BridgeServer.input(ctx.getSender(), packet));
                    ctx.setPacketHandled(true);
                }).add();
        CHANNEL.messageBuilder(Wire.Output.class, 1)
                .encoder(Wire.Output::write).decoder(Wire.Output::read)
                .consumer((packet, supplier) -> {
                    var ctx = supplier.get();
                    if (ctx.getDirection() == NetworkDirection.PLAY_TO_CLIENT)
                        ctx.enqueueWork(() -> Wire.client.accept(packet.value()));
                    ctx.setPacketHandled(true);
                }).add();
    }

    public static void send(ServerPlayer player, Wire.Message message) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new Wire.Output(message));
    }

    public static void send(Wire.Input input) { CHANNEL.sendToServer(input); }
}
