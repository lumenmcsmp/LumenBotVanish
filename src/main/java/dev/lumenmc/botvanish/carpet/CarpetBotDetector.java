package dev.lumenmc.botvanish.carpet;

import carpet.patches.EntityPlayerMPFake;
import dev.lumenmc.botvanish.BotDetector;
import net.minecraft.server.level.ServerPlayer;

/** The only class that references Carpet. Only loaded when {@code FabricLoader.isModLoaded("carpet")}. */
public final class CarpetBotDetector implements BotDetector {
    @Override
    public boolean isBot(ServerPlayer player) {
        return player instanceof EntityPlayerMPFake;
    }
}
