package org.taskchou.mcapibridge.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.taskchou.mcapibridge.client.FabricClient;

@Mixin(Minecraft.class)
abstract class ClientMixin {
    @Inject(method = "method_1574", at = @At("RETURN"), remap = false) // tick
    private void mcapibridge$tick(CallbackInfo ci) { FabricClient.tick(); }

    @Inject(method = "method_18096", at = @At("HEAD"), remap = false) // clearLevel(Screen)
    private void mcapibridge$clear(CallbackInfo ci) { FabricClient.disconnect(); }
}
