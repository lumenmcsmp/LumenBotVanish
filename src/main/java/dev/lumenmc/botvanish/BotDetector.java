package dev.lumenmc.botvanish;

import net.minecraft.server.level.ServerPlayer;

/** Says whether a connected player is a bot (a fake player). Implementations must be cheap and must not throw. */
@FunctionalInterface
public interface BotDetector {
    boolean isBot(ServerPlayer player);
}
