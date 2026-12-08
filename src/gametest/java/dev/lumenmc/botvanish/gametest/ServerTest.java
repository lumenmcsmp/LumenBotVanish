package dev.lumenmc.botvanish.gametest;

import com.mojang.authlib.GameProfile;
import dev.lumenmc.botvanish.BotDetector;
import dev.lumenmc.botvanish.BotService;
import dev.lumenmc.botvanish.Config;
import dev.lumenmc.botvanish.api.BotRegistry;
import dev.lumenmc.botvanish.net.BotEntry;
import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket.Action;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket.Entry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

/**
 * Headless server test (./gradlew runServerTest). Players "join" through the real PlayerList.placeNewPlayer with an embedded netty
 * channel, so the packets checked are the ones the server really sends. The bot is a simulated fake player (detector by name, no Carpet).
 */
public class ServerTest implements ModInitializer {
    private int ticks;
    private boolean failed;

    @Override
    public void onInitialize() {
        if (!Boolean.getBoolean("lumenbotvanish.servertest")) return;
        ServerTickEvents.END_SERVER_TICK.register(this::tick);
    }

    private void check(boolean ok, String what) {
        System.out.println("[ServerTest] " + (ok ? "PASS " : "FAIL ") + what);
        if (!ok) failed = true;
    }

    private void tick(MinecraftServer server) {
        if (++ticks < 40) return;
        try {
            run(server);
        } catch (Throwable t) {
            t.printStackTrace();
            failed = true;
        }
        System.out.println("[ServerTest] " + (failed ? "FAILED" : "ALL OK"));
        server.halt(false);
        Runtime.getRuntime().halt(failed ? 1 : 0);
    }

    private record Joined(ServerPlayer player, EmbeddedChannel channel) {}

    private Joined join(MinecraftServer server, String name) {
        ServerPlayer p = new ServerPlayer(server, server.overworld(), new GameProfile(UUID.nameUUIDFromBytes(name.getBytes()), name),
                ClientInformation.createDefault());
        Connection c = new Connection(PacketFlow.SERVERBOUND);
        EmbeddedChannel ch = new EmbeddedChannel(c);
        server.getPlayerList().placeNewPlayer(c, p, CommonListenerCookie.createInitial(p.getGameProfile(), false));
        return new Joined(p, ch);
    }

    private static void flatten(Object m, List<Packet<?>> out) {
        if (m instanceof ClientboundBundlePacket b) for (Packet<?> p : b.subPackets()) flatten(p, out);
        else if (m instanceof Packet<?> p) out.add(p);
    }

    /** Every player info entry the channel received, with its actions. */
    private List<Entry> entries(Joined j, boolean onlyListedAction) {
        List<Packet<?>> all = new ArrayList<>();
        for (Object m : j.channel.outboundMessages()) flatten(m, all);
        List<Entry> out = new ArrayList<>();
        for (Packet<?> p : all) {
            if (p instanceof ClientboundPlayerInfoUpdatePacket u && (!onlyListedAction || u.actions().contains(Action.UPDATE_LISTED))) {
                out.addAll(u.entries());
            }
        }
        return out;
    }

    private static Entry of(List<Entry> es, String name) {
        Entry found = null;
        for (Entry e : es) if (e.profile().name().equals(name)) found = e;
        return found;
    }

    /** The same call the server makes when it rebuilds the status shown in the server list. */
    private static net.minecraft.network.protocol.status.ServerStatus.Players ping(MinecraftServer server) throws Exception {
        var m = MinecraftServer.class.getDeclaredMethod("buildPlayerStatus");
        m.setAccessible(true);
        return (net.minecraft.network.protocol.status.ServerStatus.Players) m.invoke(server);
    }

    private void run(MinecraftServer server) throws Exception {
        BotDetector byName = p -> p.getGameProfile().name().startsWith("Botty");
        BotRegistry.addDetector(byName);
        check(Config.INSTANCE.hideFromTab, "hideFromTab defaults to true");

        Joined human = join(server, "Human1");
        Joined bot = join(server, "Botty");
        Joined late = join(server, "Late");

        check(!BotRegistry.isBot(human.player) && BotRegistry.isBot(bot.player), "registry tells the bot from the player");

        // 1. players already online see the bot arrive unlisted, but with its ADD_PLAYER entry (so it renders)
        List<Entry> seenByHuman = entries(human, false);
        Entry botForHuman = of(seenByHuman, "Botty");
        check(botForHuman != null, "existing player receives an entry for the bot (PlayerInfo kept, bot renders)");
        check(botForHuman != null && !botForHuman.listed(), "bot entry sent to an existing player has listed=false");
        boolean addHasBot = false;
        for (Object m : human.channel.outboundMessages()) {
            List<Packet<?>> fl = new ArrayList<>();
            flatten(m, fl);
            for (Packet<?> p : fl) {
                if (p instanceof ClientboundPlayerInfoUpdatePacket u && u.actions().contains(Action.ADD_PLAYER)) {
                    for (Entry e : u.entries()) if (e.profile().name().equals("Botty")) addHasBot = true;
                }
            }
        }
        check(addHasBot, "the bot is still sent with ADD_PLAYER");
        Entry humanForLate = of(entries(late, false), "Human1");
        check(humanForLate != null && humanForLate.listed(), "a normal player is listed=true");

        // 2. a player joining later gets the bot with listed=false, humans with listed=true
        List<Entry> seenByLate = entries(late, false);
        Entry botForLate = of(seenByLate, "Botty");
        check(botForLate != null && !botForLate.listed(), "player joining later receives the bot with listed=false");
        Entry lateForHuman = of(seenByHuman, "Late");
        check(lateForHuman != null && lateForHuman.listed(), "the late player is listed for others");
        for (Entry e : entries(late, true)) {
            if (e.profile().name().equals("Botty")) check(!e.listed(), "no UPDATE_LISTED entry for the bot is ever listed");
        }

        // 3. resends: initializing packet, single add, all-players update, latency/game mode
        List<ServerPlayer> all = server.getPlayerList().getPlayers();
        Entry init = of(ClientboundPlayerInfoUpdatePacket.createPlayerInitializing(all).entries(), "Botty");
        check(init != null && !init.listed(), "createPlayerInitializing (reconnect / resend) has the bot unlisted");
        Entry single = of(new ClientboundPlayerInfoUpdatePacket(Action.UPDATE_LISTED, bot.player).entries(), "Botty");
        check(single != null && !single.listed(), "single-player UPDATE_LISTED packet has the bot unlisted");
        Entry single2 = of(new ClientboundPlayerInfoUpdatePacket(EnumSet.of(Action.UPDATE_LISTED, Action.UPDATE_LATENCY, Action.UPDATE_GAME_MODE), all).entries(), "Botty");
        check(single2 != null && !single2.listed(), "multi-action packet has the bot unlisted");
        Entry hum = of(ClientboundPlayerInfoUpdatePacket.createPlayerInitializing(all).entries(), "Human1");
        check(hum != null && hum.listed(), "createPlayerInitializing keeps normal players listed");

        // 4. the bot stays in the world
        check(server.getPlayerList().getPlayers().contains(bot.player), "the bot is still a player in the world");
        check(server.getPlayerList().getPlayerByName("Botty") == bot.player, "the bot can still be found by name");

        // 5. GUI snapshot lists only bots
        List<BotEntry> snap = BotService.snapshot(server);
        check(snap.size() == 1 && snap.get(0).name().equals("Botty"), "snapshot lists only the bot: " + snap);
        check(snap.size() == 1 && snap.get(0).dimension().equals("minecraft:overworld"), "snapshot has the dimension");

        // 6. a reconnecting bot is unlisted again
        server.getPlayerList().remove(bot.player);
        Joined bot2 = join(server, "Botty");
        Entry again = of(entries(human, false), "Botty");
        check(again != null && !again.listed(), "reconnected bot still unlisted for existing players");
        check(BotService.snapshot(server).size() == 1, "snapshot after reconnect has one bot");

        // 6b. a detector that throws NoClassDefFoundError (optional mod class gone) must not break anything, and is dropped
        BotDetector linkage = p -> { throw new NoClassDefFoundError("carpet/Missing"); };
        BotRegistry.addDetector(linkage);
        check(!BotRegistry.isBot(human.player) && BotRegistry.isBot(bot2.player), "NoClassDefFoundError in a detector is survived");
        check(!BotRegistry.isBot(human.player), "and the broken detector is gone");

        // 6c. server list ping sample: bots hidden, online count still real
        var pl = ping(server);
        check(pl.sample().size() == 2, "ping sample has the 2 humans and not the bot: " + pl.sample());
        check(pl.online() == server.getPlayerList().getPlayers().size(), "ping online count still counts bots");
        Config.INSTANCE.hideFromServerList = false;
        check(ping(server).sample().size() == 3, "hideFromServerList=false shows the bot in the ping sample (vanilla)");
        Config.INSTANCE.hideFromServerList = true;

        // 7. with hideFromTab=false the bot is listed
        Config.INSTANCE.hideFromTab = false;
        Entry shown = of(ClientboundPlayerInfoUpdatePacket.createPlayerInitializing(server.getPlayerList().getPlayers()).entries(), "Botty");
        check(shown != null && shown.listed(), "hideFromTab=false leaves the bot listed");
        Config.INSTANCE.hideFromTab = true;
        BotRegistry.removeDetector(byName);
    }
}
