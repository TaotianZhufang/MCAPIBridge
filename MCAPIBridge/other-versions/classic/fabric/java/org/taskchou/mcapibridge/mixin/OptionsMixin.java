package org.taskchou.mcapibridge.mixin;

import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.taskchou.mcapibridge.client.FabricClient;

@Mixin(Options.class)
abstract class OptionsMixin {
    @Unique private boolean mcapibridge$keys;

    @Inject(method = "method_1636", at = @At("HEAD"), remap = false) // load
    private void mcapibridge$register(CallbackInfo ci) {
        if (!mcapibridge$keys) {
            FabricClient.keys((Options)(Object)this);
            mcapibridge$keys = true;
        }
    }
}
