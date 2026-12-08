package dev.lumenmc.botvanish.api;

import dev.lumenmc.botvanish.BotDetector;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Public API. Other server mods (for example a custom tab list) ask {@link #isBot(ServerPlayer)} to skip bots.
 * Detectors can be added with {@link #addDetector(BotDetector)}; a player is a bot when any detector says so.
 */
public final class BotRegistry {
    private static final List<BotDetector> DETECTORS = new CopyOnWriteArrayList<>();

    private BotRegistry() {}

    public static void addDetector(BotDetector d) {
        if (d != null) DETECTORS.add(d);
    }

    public static void removeDetector(BotDetector d) {
        DETECTORS.remove(d);
    }

    public static boolean isBot(ServerPlayer player) {
        if (player == null) return false;
        for (BotDetector d : DETECTORS) {
            try {
                if (d.isBot(player)) return true;
            } catch (RuntimeException | LinkageError e) {
                // a broken detector must never break packet building. A LinkageError (a class of an optional mod that is not there
                // any more) would repeat on every packet, so that detector is dropped.
                if (e instanceof LinkageError) DETECTORS.remove(d);
            }
        }
        return false;
    }

    /** The bots among the given players, in the same order. */
    public static List<ServerPlayer> bots(Collection<ServerPlayer> players) {
        List<ServerPlayer> out = new ArrayList<>();
        for (ServerPlayer p : players) if (isBot(p)) out.add(p);
        return out;
    }
}
