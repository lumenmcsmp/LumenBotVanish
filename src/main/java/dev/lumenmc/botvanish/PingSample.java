package dev.lumenmc.botvanish;

import dev.lumenmc.botvanish.api.BotRegistry;
import net.minecraft.network.protocol.status.ServerStatus;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.NameAndId;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.List;

/** Rebuilds the server list player sample without bots, like vanilla (at most 12 names, shuffled, anonymous when listing is off). */
public final class PingSample {
    private static final int MAX = 12;
    private static final net.minecraft.util.RandomSource RANDOM = net.minecraft.util.RandomSource.create();

    private PingSample() {}

    public static ServerStatus.Players withoutBots(MinecraftServer server, ServerStatus.Players vanilla) {
        if (vanilla.sample().isEmpty()) return vanilla; // hidesOnlinePlayers, or nobody online
        List<ServerPlayer> humans = new ArrayList<>();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) if (!BotRegistry.isBot(p)) humans.add(p);
        if (humans.size() == server.getPlayerList().getPlayers().size()) return vanilla;
        int n = Math.min(humans.size(), MAX);
        int start = n == humans.size() ? 0 : net.minecraft.util.Mth.nextInt(RANDOM, 0, humans.size() - n);
        List<NameAndId> sample = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            ServerPlayer p = humans.get(start + i);
            sample.add(p.allowsListing() ? p.nameAndId() : MinecraftServer.ANONYMOUS_PLAYER_PROFILE);
        }
        Util.shuffle(sample, RANDOM);
        return new ServerStatus.Players(vanilla.max(), vanilla.online(), sample);
    }
}
