package org.taskchou.mcapibridge.mixin;

import java.io.File;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.packs.resources.SimpleReloadableResourceManager;
// #if >=1.16
import net.minecraft.server.packs.FilePackResources;
import net.minecraft.server.packs.FolderPackResources;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.VanillaPackResources;
// #else
import net.minecraft.server.packs.FileResourcePack;
import net.minecraft.server.packs.FolderResourcePack;
import net.minecraft.server.packs.Pack;
import net.minecraft.server.packs.VanillaPack;
// #endif
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Mount resources after the default pack, before user packs. 1.14 also calls add directly at startup. */
@Mixin(SimpleReloadableResourceManager.class)
abstract class PackMixin {
    @Inject(method = "method_14475", at = @At("RETURN"), remap = false)
    // #if >=1.16
    private void mcapibridge$pack(PackResources pack, CallbackInfo ci) {
        if (!(pack instanceof VanillaPackResources)) return;
    // #else
    private void mcapibridge$pack(Pack pack, CallbackInfo ci) {
        if (!(pack instanceof VanillaPack)) return;
    // #endif
        FabricLoader loader = FabricLoader.getInstance();
        if (loader.isModLoaded("fabric-resource-loader-v0") || loader.isModLoaded("fabric-resource-loader-v1"))
            return;
        File source = loader.getModContainer("mcapibridge").get().getOrigin().getPaths().get(0).toFile();
        var manager = (SimpleReloadableResourceManager)(Object)this;
        // #if >=1.16
        manager.add(source.isDirectory() ? new FolderPackResources(source) : new FilePackResources(source));
        // #else
        manager.add(source.isDirectory() ? new FolderResourcePack(source) : new FileResourcePack(source));
        // #endif
    }
}
