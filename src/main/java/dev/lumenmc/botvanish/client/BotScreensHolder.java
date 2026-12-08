package dev.lumenmc.botvanish.client;

import dev.lumenmc.botvanish.net.BotEntry;

import java.util.List;

/** Bridge that never touches LumenUI classes unless LumenUI is present: it only calls {@link BotScreens} inside {@link #show}. */
final class BotScreensHolder {
    private BotScreensHolder() {}

    static boolean isOpen() {
        return BotScreens.isOpen();
    }

    static void show(List<BotEntry> bots) {
        BotScreens.show(bots);
    }
}
