package dev.lumenmc.botvanish;

import net.minecraft.server.level.ServerPlayer;

/**
 * Generic fallback with no mod reference: Carpet (and mods copying it) give their fake players a connection class called
 * {@code FakeClientConnection}. A real player never has one.
 */
public final class ConnectionBotDetector implements BotDetector {
    @Override
    public boolean isBot(ServerPlayer player) {
        return player.connection != null && isFakeConnectionClass(((dev.lumenmc.botvanish.mixin.ConnectionAccessor) player.connection).lumenbotvanish$connection().getClass());
    }

    static boolean isFakeConnectionClass(Class<?> c) {
        for (; c != null && c != Object.class; c = c.getSuperclass()) {
            if (c.getSimpleName().equals("FakeClientConnection")) return true;
        }
        return false;
    }
}
