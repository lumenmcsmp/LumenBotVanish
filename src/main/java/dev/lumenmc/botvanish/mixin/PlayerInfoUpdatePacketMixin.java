package dev.lumenmc.botvanish.mixin;

import dev.lumenmc.botvanish.Config;
import dev.lumenmc.botvanish.TabHider;
import dev.lumenmc.botvanish.api.BotRegistry;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Collection;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * In 26.3 the server builds every entry with {@code listed = true}. Every packet the server creates (join, other players joining,
 * respawn, latency, game mode, other mods) goes through one of the two constructors that take ServerPlayer(s), so rewriting the
 * entries at the end of both covers all of them. The packet decoder constructor (client side) is not touched.
 */
@Mixin(ClientboundPlayerInfoUpdatePacket.class)
public abstract class PlayerInfoUpdatePacketMixin {
    @Shadow
    @Final
    @Mutable
    private List<ClientboundPlayerInfoUpdatePacket.Entry> entries;

    @Inject(method = "<init>(Ljava/util/EnumSet;Ljava/util/Collection;)V", at = @At("RETURN"))
    private void lumenbotvanish$many(EnumSet<ClientboundPlayerInfoUpdatePacket.Action> actions, Collection<ServerPlayer> players, CallbackInfo ci) {
        lumenbotvanish$apply(actions, players);
    }

    @Inject(method = "<init>(Lnet/minecraft/network/protocol/game/ClientboundPlayerInfoUpdatePacket$Action;Lnet/minecraft/server/level/ServerPlayer;)V",
            at = @At("RETURN"))
    private void lumenbotvanish$one(ClientboundPlayerInfoUpdatePacket.Action action, ServerPlayer player, CallbackInfo ci) {
        lumenbotvanish$apply(EnumSet.of(action), List.of(player));
    }

    private void lumenbotvanish$apply(EnumSet<ClientboundPlayerInfoUpdatePacket.Action> actions, Collection<ServerPlayer> players) {
        if (!Config.INSTANCE.hideFromTab) return;
        Set<UUID> bots = new HashSet<>();
        for (ServerPlayer p : players) if (BotRegistry.isBot(p)) bots.add(p.getUUID());
        if (bots.isEmpty()) return;
        entries = TabHider.hide(actions, bots::contains, entries);
    }
}
