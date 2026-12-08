package dev.lumenmc.botvanish;

import dev.lumenmc.botvanish.api.BotRegistry;
import dev.lumenmc.botvanish.net.BotEntry;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Builds the bot list the GUI and the command show. Sorted by name, capped at {@link BotEntry#MAX_ENTRIES}. */
public final class BotSnapshot {
    private BotSnapshot() {}

    public static List<BotEntry> of(Collection<ServerPlayer> players) {
        List<BotEntry> out = new ArrayList<>();
        for (ServerPlayer p : BotRegistry.bots(players)) {
            out.add(new BotEntry(clip(p.getGameProfile().name(), 32), clip(p.level().dimension().identifier().toString(), 64),
                    (int) Math.floor(p.getX()), (int) Math.floor(p.getY()), (int) Math.floor(p.getZ())));
        }
        return sortAndCap(out);
    }

    /** The packet codec refuses longer strings, and a failed encode would kick the player who asked. */
    static String clip(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max);
    }

    public static List<BotEntry> sortAndCap(List<BotEntry> in) {
        List<BotEntry> out = new ArrayList<>(in);
        out.sort(Comparator.comparing((BotEntry e) -> e.name().toLowerCase(Locale.ROOT)).thenComparing(BotEntry::name));
        return out.size() > BotEntry.MAX_ENTRIES ? List.copyOf(out.subList(0, BotEntry.MAX_ENTRIES)) : List.copyOf(out);
    }
}
