package dev.lumenmc.botvanish;

import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket.Action;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket.Entry;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Rewrites the entries of a player info packet so bots are "not listed". The entry stays in the packet (ADD_PLAYER and the rest are
 * untouched), so the client still has a PlayerInfo for the bot and renders it in the world; only the tab list skips it.
 */
public final class TabHider {
    private TabHider() {}

    /** The same list when nothing changes, else a new list with {@code listed = false} on the bots' entries. */
    public static List<Entry> hide(EnumSet<Action> actions, Predicate<UUID> isBot, List<Entry> entries) {
        if (!actions.contains(Action.UPDATE_LISTED)) return entries; // the client only reads "listed" when this action is present
        boolean any = false;
        for (Entry e : entries) {
            if (e.listed() && isBot.test(e.profileId())) {
                any = true;
                break;
            }
        }
        if (!any) return entries;
        List<Entry> out = new ArrayList<>(entries.size());
        for (Entry e : entries) out.add(e.listed() && isBot.test(e.profileId()) ? unlisted(e) : e);
        return List.copyOf(out);
    }

    static Entry unlisted(Entry e) {
        return new Entry(e.profileId(), e.profile(), false, e.latency(), e.gameMode(), e.displayName(), e.showHat(), e.listOrder(), e.chatSession());
    }

}
