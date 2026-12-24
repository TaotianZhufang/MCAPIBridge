package org.taskchou.mcapibridge.mixin;

import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.taskchou.mcapibridge.BridgeServer;

/** All legacy mixin targets are stable intermediary names. The snippets run on the game's own threads. */
@Mixin(MinecraftServer.class)
abstract class ServerMixin {
    @Unique private final Map<ServerPlayer, Level> mcapibridge$worlds = new IdentityHashMap<>();
    @Unique private boolean mcapibridge$started;

    @Inject(method = "method_3748", at = @At("HEAD"), remap = false) // tickServer
    private void mcapibridge$start(CallbackInfo ci) {
        if (!mcapibridge$started) {
            BridgeServer.start((MinecraftServer)(Object)this);
            mcapibridge$started = true;
        }
    }

    @Inject(method = "method_3748", at = @At("RETURN"), remap = false)
    private void mcapibridge$tick(CallbackInfo ci) {
        MinecraftServer server = (MinecraftServer)(Object)this;
        var players = server.getPlayerList().getPlayers();
        if (mcapibridge$worlds.size() > 0) {
            mcapibridge$worlds.keySet().removeIf(player -> {
                if (players.contains(player)) return false;
                BridgeServer.left(player);
                return true;
            });
        }
        for (var player : players) {
            Level previous = mcapibridge$worlds.put(player, player.level);
            if (previous == null) BridgeServer.joined(player);
            else if (previous != player.level) BridgeServer.dimensionChanged(player);
        }
        BridgeServer.tick();
    }

    @Inject(method = "method_3782", at = @At("HEAD"), remap = false) // stopServer
    private void mcapibridge$stop(CallbackInfo ci) {
        if (mcapibridge$started) BridgeServer.stop((MinecraftServer)(Object)this);
        mcapibridge$worlds.clear();
        mcapibridge$started = false;
    }
}
