package dev.lumenmc.botvanish.mixin;

import dev.lumenmc.botvanish.Config;
import dev.lumenmc.botvanish.PingSample;
import net.minecraft.network.protocol.status.ServerStatus;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The server list ping shows a sample of player names. Bots are taken out of that sample (the online count is left alone). */
@Mixin(MinecraftServer.class)
public abstract class ServerStatusMixin {
    @Inject(method = "buildPlayerStatus", at = @At("RETURN"), cancellable = true)
    private void lumenbotvanish$sample(CallbackInfoReturnable<ServerStatus.Players> cir) {
        if (!Config.INSTANCE.hideFromServerList) return;
        try {
            cir.setReturnValue(PingSample.withoutBots((MinecraftServer) (Object) this, cir.getReturnValue()));
        } catch (RuntimeException e) {
            // never break the server list ping: keep the vanilla answer
        }
    }
}
