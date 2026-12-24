package org.taskchou.mcapibridge;

import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.game.ServerboundCustomPayloadPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

public final class Network {
    private Network() {}
    private static final ResourceLocation INPUT = GameApi.id("mcapibridge:input");
    public static final ResourceLocation OUTPUT = GameApi.id("mcapibridge:output");

    public static void send(ServerPlayer player, Wire.Message message) {
        var buf = new FriendlyByteBuf(Unpooled.buffer());
        new Wire.Output(message).write(buf);
        player.connection.send(new ClientboundCustomPayloadPacket(OUTPUT, buf));
    }

    public static ServerboundCustomPayloadPacket packet(Wire.Input input) {
        var buf = new FriendlyByteBuf(Unpooled.buffer(14));
        input.write(buf);
        return new ServerboundCustomPayloadPacket(INPUT, buf);
    }

    public static boolean receive(ServerPlayer player, ServerboundCustomPayloadPacket payload) {
        if (!INPUT.equals(payload.identifier)) return false;
        // Vanilla releases the serverbound buffer immediately after handle(). Decode here.
        var buf = payload.data;
        if (buf != null && (buf.readableBytes() == 1 || buf.readableBytes() == 14)) {
            try {
                Wire.Input packet = Wire.Input.read(buf);
                if (!buf.isReadable()) player.server.execute(() -> BridgeServer.input(player, packet));
            } catch (IndexOutOfBoundsException ignored) {
                // Incomplete configuration message.
            }
        }
        return true;
    }
}
