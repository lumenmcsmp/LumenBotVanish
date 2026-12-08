package dev.lumenmc.botvanish;

import static org.junit.jupiter.api.Assertions.*;

import com.mojang.authlib.GameProfile;
import dev.lumenmc.botvanish.api.BotRegistry;
import dev.lumenmc.botvanish.net.BotEntry;
import dev.lumenmc.botvanish.net.BotListPayload;
import dev.lumenmc.botvanish.net.BotRequestPayload;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket.Action;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket.Entry;
import net.minecraft.world.level.GameType;
import org.junit.jupiter.api.Test;

class BotVanishTest {
    private static final UUID BOT = UUID.randomUUID();
    private static final UUID HUMAN = UUID.randomUUID();

    private static Entry entry(UUID id, String name, boolean listed) {
        return new Entry(id, new GameProfile(id, name), listed, 42, GameType.SURVIVAL, null, true, 3, null);
    }

    private static <T> T roundTrip(StreamCodec<RegistryFriendlyByteBuf, T> codec, T value) {
        RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
        codec.encode(buf, value);
        T out = codec.decode(buf);
        assertEquals(0, buf.readableBytes());
        return out;
    }

    @Test
    void botIsUnlistedAndEverythingElseKept() {
        List<Entry> in = List.of(entry(BOT, "Bot", true), entry(HUMAN, "Lei", true));
        List<Entry> out = TabHider.hide(EnumSet.of(Action.ADD_PLAYER, Action.UPDATE_LISTED), BOT::equals, in);
        assertFalse(out.get(0).listed());
        assertEquals("Bot", out.get(0).profile().name());
        assertEquals(42, out.get(0).latency());
        assertEquals(GameType.SURVIVAL, out.get(0).gameMode());
        assertEquals(3, out.get(0).listOrder());
        assertTrue(out.get(1).listed());
        assertSame(in.get(1), out.get(1));
    }

    @Test
    void untouchedWhenNoBotOrNoListedAction() {
        List<Entry> in = List.of(entry(HUMAN, "Lei", true));
        assertSame(in, TabHider.hide(EnumSet.of(Action.UPDATE_LISTED), BOT::equals, in));
        List<Entry> withBot = List.of(entry(BOT, "Bot", true));
        assertSame(withBot, TabHider.hide(EnumSet.of(Action.UPDATE_LATENCY), BOT::equals, withBot));
    }

    @Test
    void registryUsesDetectorsAndSurvivesBrokenOnes() {
        assertFalse(BotRegistry.isBot(null));
        BotDetector broken = p -> { throw new IllegalStateException("x"); };
        BotRegistry.addDetector(broken);
        assertFalse(BotRegistry.isBot(null));
        BotRegistry.removeDetector(broken);
    }

    @Test
    void fakeConnectionClassIsFoundByNameThroughSubclasses() {
        class FakeClientConnection {}
        class Sub extends FakeClientConnection {}
        assertTrue(ConnectionBotDetector.isFakeConnectionClass(Sub.class));
        assertFalse(ConnectionBotDetector.isFakeConnectionClass(String.class));
    }

    @Test
    void snapshotIsSortedAndCapped() {
        List<BotEntry> many = new ArrayList<>();
        for (int i = 0; i < 100; i++) many.add(new BotEntry("bot" + (99 - i), "minecraft:overworld", i, 64, -i));
        many.add(new BotEntry("Alpha", "minecraft:the_end", 0, 0, 0));
        List<BotEntry> out = BotSnapshot.sortAndCap(many);
        assertEquals(BotEntry.MAX_ENTRIES, out.size());
        assertEquals("Alpha", out.get(0).name());
        assertEquals("bot0", out.get(1).name());
    }

    @Test
    void payloadsRoundTripAndAreVersioned() {
        BotListPayload p = new BotListPayload(List.of(new BotEntry("Steve_bot", "minecraft:the_nether", -120, 70, 5000),
                new BotEntry("ñu", "minecraft:overworld", 0, -60, 0)));
        assertEquals(p, roundTrip(BotListPayload.CODEC, p));
        assertEquals(new BotRequestPayload(), roundTrip(BotRequestPayload.CODEC, new BotRequestPayload()));
        assertEquals("lumenbotvanish:list_v1", BotListPayload.TYPE.id().toString());
        assertEquals("lumenbotvanish:request_v1", BotRequestPayload.TYPE.id().toString());
    }

    @Test
    void oversizedListIsRejectedOnDecodeAndEncode() {
        RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
        buf.writeVarInt(65);
        assertThrows(IllegalArgumentException.class, () -> BotListPayload.CODEC.decode(buf));
        List<BotEntry> big = new ArrayList<>();
        for (int i = 0; i < 65; i++) big.add(new BotEntry("b" + i, "minecraft:overworld", 0, 0, 0));
        RegistryFriendlyByteBuf out = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
        assertThrows(IllegalArgumentException.class, () -> BotListPayload.CODEC.encode(out, new BotListPayload(big)));
    }

    @Test
    void rateLimiterAllowsThreeThenRefuses() {
        RateLimiter r = new RateLimiter(3, 100);
        UUID u = UUID.randomUUID();
        assertTrue(r.allow(u, 0));
        assertTrue(r.allow(u, 1));
        assertTrue(r.allow(u, 2));
        assertFalse(r.allow(u, 3));
        assertTrue(r.allow(u, 101));
    }

    @Test
    void langFilesHaveTheSameKeys() {
        var en = Lang.load("en_us");
        var es = Lang.load("es_ar");
        assertFalse(en.isEmpty());
        assertEquals(en.keySet(), es.keySet());
        for (String k : en.keySet()) assertEquals(en.get(k).contains("%1$s"), es.get(k).contains("%1$s"), k);
        assertEquals("es_ar", Lang.fileFor("es_MX"));
        assertEquals("Bots online: 2", Lang.tr("en_us", "lumenbotvanish.chat.header", 2));
        assertEquals("Bots conectados: 2", Lang.tr("es_ar", "lumenbotvanish.chat.header", 2));
    }

    @Test
    void chatLineShowsNameDimensionAndCoordinates() {
        assertEquals("- Bob: Nether, 1 2 3", BotService.line("en_us", new BotEntry("Bob", "minecraft:the_nether", 1, 2, 3)));
        assertEquals("- Bob: minecraft:foo, 1 2 3", BotService.line("en_us", new BotEntry("Bob", "minecraft:foo", 1, 2, 3)));
    }

    @org.junit.jupiter.api.io.TempDir java.nio.file.Path tmp;

    @Test
    void brokenConfigIsNotOverwritten() throws Exception {
        java.nio.file.Path f = tmp.resolve("lumenbotvanish.json");
        java.nio.file.Files.writeString(f, "{ \"hideFromTab\": tru");
        Config.load(f);
        assertTrue(Config.INSTANCE.hideFromTab);
        assertEquals("{ \"hideFromTab\": tru", java.nio.file.Files.readString(f));
        java.nio.file.Path fresh = tmp.resolve("new.json");
        Config.load(fresh);
        assertTrue(java.nio.file.Files.readString(fresh).contains("hideFromServerList"));
    }

    @Test
    void longNamesAreClippedToTheCodecLimits() {
        assertEquals(32, BotSnapshot.clip("x".repeat(100), 32).length());
        assertEquals("abc", BotSnapshot.clip("abc", 32));
    }
}
