package org.taskchou.mcapibridge;

import net.minecraft.server.level.ServerPlayer;
// #if <1.18
import net.minecraftforge.fmllegacy.network.NetworkDirection;
import net.minecraftforge.fmllegacy.network.PacketDistributor;
import net.minecraftforge.fmllegacy.network.NetworkRegistry;
import net.minecraftforge.fmllegacy.network.simple.SimpleChannel;
// #else
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.PacketDistributor;
// #if <1.20.2
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
// #else
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.SimpleChannel;
// #endif

// #endif
public final class Network {
    private Network() {}
    // #if <1.20.2
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            GameApi.id("mcapibridge:bridge"), () -> "1", "1"::equals, "1"::equals);
    // #else
    private static final SimpleChannel CHANNEL = ChannelBuilder.named(GameApi.id("mcapibridge:bridge"))
            .networkProtocolVersion(1).simpleChannel();
    // #endif

    static void register() {
        CHANNEL.messageBuilder(Wire.Input.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder(Wire.Input::write).decoder(Wire.Input::read)
                // #if <1.20.2
                // #if >=1.19
                .consumerMainThread((packet, ctx) -> BridgeServer.input(ctx.get().getSender(), packet)).add();
                // #else
                .consumer((packet, ctx) -> {
                    var context = ctx.get();
                    context.enqueueWork(() -> BridgeServer.input(context.getSender(), packet));
                    context.setPacketHandled(true);
                }).add();
                // #endif
                // #else
                .consumerMainThread((packet, ctx) -> BridgeServer.input(ctx.getSender(), packet)).add();
                // #endif
        CHANNEL.messageBuilder(Wire.Output.class, 1, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(Wire.Output::write).decoder(Wire.Output::read)
                // #if >=1.19
                .consumerMainThread((packet, ctx) -> Wire.client.accept(packet.value())).add();
                // #else
                .consumer((packet, ctx) -> {
                    var context = ctx.get();
                    context.enqueueWork(() -> Wire.client.accept(packet.value()));
                    context.setPacketHandled(true);
                }).add();
                // #endif
        // #if >=1.20.5
        CHANNEL.build();
        // #endif
    }

    public static void send(ServerPlayer player, Wire.Message message) {
        // #if <1.20.2
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new Wire.Output(message));
        // #else
        CHANNEL.send(new Wire.Output(message), PacketDistributor.PLAYER.with(player));
        // #endif
    }

    public static void send(Wire.Input input) {
        // #if <1.20.2
        CHANNEL.sendToServer(input);
        // #else
        CHANNEL.send(input, PacketDistributor.SERVER.noArg());
        // #endif
    }
}
