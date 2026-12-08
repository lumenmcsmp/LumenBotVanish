package dev.lumenmc.botvanish.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.lumenmc.botvanish.LumenBotVanish;
import dev.lumenmc.botvanish.net.BotListPayload;
import dev.lumenmc.botvanish.net.BotRequestPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** The key (unbound by default) asks the server for the bot list; the answer opens the LumenUI list. The server decides what is sent. */
public final class LumenBotVanishClient implements ClientModInitializer {
    /** True after the player asked, so an answer opens the screen (and an unsolicited one never does). */
    static volatile boolean awaiting;
    private static KeyMapping openKey;

    @Override
    public void onInitializeClient() {
        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(LumenBotVanish.MODID, "main"));
        // No default key: players pick one in Controls so it never collides with anything.
        openKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.lumenbotvanish.open",
                InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), category));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openKey.consumeClick()) if (client.player != null) request(client);
        });
        ClientPlayNetworking.registerGlobalReceiver(BotListPayload.TYPE, (payload, context) -> context.client().execute(() -> {
            boolean asked = awaiting;
            awaiting = false;
            if (!asked && !BotScreensHolder.isOpen()) return;
            if (FabricLoader.getInstance().isModLoaded("lumenui")) BotScreensHolder.show(payload.bots());
            else if (context.client().player != null) {
                context.client().player.sendOverlayMessage(Component.translatable("lumenbotvanish.no_lumenui"));
            }
        }));
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> awaiting = false);
    }

    static void request(Minecraft client) {
        if (!ClientPlayNetworking.canSend(BotRequestPayload.TYPE)) {
            if (client.player != null) client.player.sendOverlayMessage(Component.translatable("lumenbotvanish.no_server"));
            return;
        }
        awaiting = true;
        ClientPlayNetworking.send(new BotRequestPayload());
    }
}
