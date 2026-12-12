package dev.lumenmc.botvanish;

import com.mojang.brigadier.CommandDispatcher;
import dev.lumenmc.botvanish.api.BotRegistry;
import dev.lumenmc.botvanish.net.BotListPayload;
import dev.lumenmc.botvanish.net.BotRequestPayload;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class LumenBotVanish implements ModInitializer {
    public static final String MODID = "lumenbotvanish";
    public static final Logger LOGGER = LoggerFactory.getLogger(MODID);

    @Override
    public void onInitialize() {
        Config.load();
        BotRegistry.addDetector(new ConnectionBotDetector());
        if (FabricLoader.getInstance().isModLoaded("carpet")) {
            try {
                Class.forName("carpet.patches.EntityPlayerMPFake", false, LumenBotVanish.class.getClassLoader());
                BotRegistry.addDetector(new dev.lumenmc.botvanish.carpet.CarpetBotDetector());
                LOGGER.info("Carpet found: bots are detected by EntityPlayerMPFake");
            } catch (Throwable t) {
                LOGGER.warn("Carpet is present but its fake player class could not be used, falling back to the connection check", t);
            }
        }
        PayloadTypeRegistry.clientboundPlay().register(BotListPayload.TYPE, BotListPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(BotRequestPayload.TYPE, BotRequestPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(BotRequestPayload.TYPE, (payload, context) ->
                context.server().execute(() -> BotService.handleRequest(context.player())));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> BotService.forget(handler.getPlayer().getUUID()));
        if (Config.INSTANCE.command) CommandRegistrationCallback.EVENT.register((dispatcher, access, env) -> register(dispatcher));
    }

    static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("lumen").then(Commands.literal("bots").executes(ctx -> BotService.chatList(ctx.getSource()))));
    }
}
