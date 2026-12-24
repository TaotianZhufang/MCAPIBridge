package org.taskchou.mcapibridge;

import net.minecraft.server.level.ServerPlayer;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
// #if >=1.20.5
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
// #else
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.resources.ResourceLocation;
// #endif

public final class Network {
    private Network() {}

    // #if >=1.20.5
    public record Input(Wire.Input value) implements CustomPacketPayload {
        public static final Type<Input> TYPE = new Type<>(GameApi.id("mcapibridge:input"));
        static final StreamCodec<RegistryFriendlyByteBuf, Input> CODEC = StreamCodec.of(
                (buf, message) -> message.value.write(buf), buf -> new Input(Wire.Input.read(buf)));
        @Override public Type<Input> type() { return TYPE; }
    }

    public record Output(Wire.Output value) implements CustomPacketPayload {
        public static final Type<Output> TYPE = new Type<>(GameApi.id("mcapibridge:output"));
        static final StreamCodec<RegistryFriendlyByteBuf, Output> CODEC = StreamCodec.of(
                (buf, message) -> message.value.write(buf), buf -> new Output(Wire.Output.read(buf)));
        @Override public Type<Output> type() { return TYPE; }
    }

    static void register() {
        // #if >=26.1
        PayloadTypeRegistry.serverboundPlay().register(Input.TYPE, Input.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Output.TYPE, Output.CODEC);
        // #else
        PayloadTypeRegistry.playC2S().register(Input.TYPE, Input.CODEC);
        PayloadTypeRegistry.playS2C().register(Output.TYPE, Output.CODEC);
        // #endif
        ServerPlayNetworking.registerGlobalReceiver(Input.TYPE,
                (message, context) -> BridgeServer.input(context.player(), message.value()));
    }

    public static void send(ServerPlayer player, Wire.Message message) {
        if (ServerPlayNetworking.canSend(player, Output.TYPE)) {
            ServerPlayNetworking.send(player, new Output(new Wire.Output(message)));
        }
    }
    // #else
    public static final ResourceLocation INPUT = GameApi.id("mcapibridge:input");
    public static final ResourceLocation OUTPUT = GameApi.id("mcapibridge:output");

    static void register() {
        ServerPlayNetworking.registerGlobalReceiver(INPUT, (server, player, handler, buf, reply) -> {
            Wire.Input packet = Wire.Input.read(buf);
            server.execute(() -> BridgeServer.input(player, packet));
        });
    }

    public static void send(ServerPlayer player, Wire.Message message) {
        if (!ServerPlayNetworking.canSend(player, OUTPUT)) return;
        var buf = PacketByteBufs.create();
        new Wire.Output(message).write(buf);
        ServerPlayNetworking.send(player, OUTPUT, buf);
    }
    // #endif
}
