package org.taskchou.mcapibridge.mixin;

import net.minecraft.network.protocol.game.ServerboundChatPacket;
import net.minecraft.network.protocol.game.ServerboundCustomPayloadPacket;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.taskchou.mcapibridge.BridgeServer;
import org.taskchou.mcapibridge.Network;

@Mixin(ServerGamePacketListenerImpl.class)
abstract class ServerPacketsMixin {
    @Inject(method = "method_12075", at = @At("HEAD"), cancellable = true, remap = false) // handleCustomPayload
    private void mcapibridge$input(ServerboundCustomPayloadPacket payload, CallbackInfo ci) {
        var player = ((ServerGamePacketListenerImpl)(Object)this).player;
        if (Network.receive(player, payload)) ci.cancel();
    }

    @Inject(method = "method_12048", at = @At("RETURN"), remap = false) // handleChat
    private void mcapibridge$chat(ServerboundChatPacket packet, CallbackInfo ci) {
        String text = packet.getMessage();
        var player = ((ServerGamePacketListenerImpl)(Object)this).player;
        if (!text.startsWith("/")) player.server.execute(() -> BridgeServer.chat(player, text));
    }
}
