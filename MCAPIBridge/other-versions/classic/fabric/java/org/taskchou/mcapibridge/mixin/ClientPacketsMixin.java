package org.taskchou.mcapibridge.mixin;

import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.taskchou.mcapibridge.client.FabricClient;

@Mixin(ClientPacketListener.class)
abstract class ClientPacketsMixin {
    @Inject(method = "method_11152", at = @At("HEAD"), cancellable = true, remap = false) // handleCustomPayload
    private void mcapibridge$output(ClientboundCustomPayloadPacket packet, CallbackInfo ci) {
        if (FabricClient.receive(packet)) ci.cancel();
    }
}
