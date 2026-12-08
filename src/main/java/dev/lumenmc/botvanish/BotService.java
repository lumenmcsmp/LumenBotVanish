package dev.lumenmc.botvanish;

import dev.lumenmc.botvanish.net.BotEntry;
import dev.lumenmc.botvanish.net.BotListPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.UUID;

/** Server side of the list: answers the client request and prints the chat fallback. Read only, same data for everybody. */
public final class BotService {
    /** At most 3 requests per player every 5 seconds. */
    private static final RateLimiter LIMITER = new RateLimiter(3, 100);

    private BotService() {}

    public static List<BotEntry> snapshot(MinecraftServer server) {
        return BotSnapshot.of(server.getPlayerList().getPlayers());
    }

    /** The GUI request. Only answered to clients that registered the list channel. */
    public static void handleRequest(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        if (!LIMITER.allow(player.getUUID(), server.getTickCount())) return;
        if (!ServerPlayNetworking.canSend(player, BotListPayload.TYPE)) return;
        ServerPlayNetworking.send(player, new BotListPayload(snapshot(server)));
    }

    /** The /bots command. {@code player} is null for the console. Returns the number of bots. */
    public static int chatList(net.minecraft.commands.CommandSourceStack source) {
        ServerPlayer player = source.getEntity() instanceof ServerPlayer sp ? sp : null;
        MinecraftServer server = source.getServer();
        String lang = player == null ? null : player.clientInformation().language();
        if (player != null && !LIMITER.allow(player.getUUID(), server.getTickCount())) {
            source.sendSuccess(() -> Component.literal(Lang.tr(lang, "lumenbotvanish.chat.slow")), false);
            return 0;
        }
        List<BotEntry> bots = snapshot(server);
        if (bots.isEmpty()) {
            source.sendSuccess(() -> Component.literal(Lang.tr(lang, "lumenbotvanish.chat.none")), false);
            return 0;
        }
        source.sendSuccess(() -> Component.literal(Lang.tr(lang, "lumenbotvanish.chat.header", bots.size())), false);
        for (BotEntry b : bots) {
            source.sendSuccess(() -> Component.literal(line(lang, b)), false);
        }
        return bots.size();
    }

    static String line(String lang, BotEntry b) {
        return Lang.tr(lang, "lumenbotvanish.chat.line", b.name(), Lang.tr(lang, dimensionKey(b.dimension()), b.dimension()), b.x(), b.y(), b.z());
    }

    static String dimensionKey(String dim) {
        return switch (dim) {
            case "minecraft:overworld" -> "lumenbotvanish.dimension.overworld";
            case "minecraft:the_nether" -> "lumenbotvanish.dimension.the_nether";
            case "minecraft:the_end" -> "lumenbotvanish.dimension.the_end";
            default -> "lumenbotvanish.dimension.other";
        };
    }

    public static void forget(UUID player) {
        LIMITER.forget(player);
    }
}
