// #if <1.19.2
package org.taskchou.mcapibridge.mixin;

import net.minecraft.network.protocol.game.ServerboundChatPacket;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.taskchou.mcapibridge.BridgeServer;

/** Fabric API predates the ServerMessageEvents chat callback on these releases. */
@Mixin(ServerGamePacketListenerImpl.class)
abstract class ChatMixin {
    @Inject(method = "handleChat(Lnet/minecraft/network/protocol/game/ServerboundChatPacket;)V", at = @At("RETURN"))
    private void mcapibridge$chat(ServerboundChatPacket packet, CallbackInfo ci) {
        var player = ((ServerGamePacketListenerImpl)(Object)this).player;
        // #if >=1.19.1
        String text = packet.message();
        // #else
        String text = packet.getMessage();
        // #endif
        if (!text.startsWith("/")) player.server.execute(() -> BridgeServer.chat(player, text));
    }
}
// #endif
