package dev.lumenmc.botvanish.client;

import dev.lumenmc.botvanish.net.BotEntry;
import dev.lumenmc.ui.screen.ListScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Comparator;
import java.util.List;

/** The bot list, built with LumenUI. Only loaded when LumenUI is present. Read only: nothing here changes anything on the server. */
final class BotScreens {
    private static volatile List<BotEntry> data = List.of();
    private static ListScreen<BotEntry> current;

    private BotScreens() {}

    static boolean isOpen() {
        return current != null && Minecraft.getInstance().gui.screen() == current;
    }

    static void show(List<BotEntry> bots) {
        data = List.copyOf(bots);
        Minecraft mc = Minecraft.getInstance();
        if (isOpen()) {
            current.refresh();
            return;
        }
        ListScreen.Builder<BotEntry> b = ListScreen.builder(Component.translatable("lumenbotvanish.screen.title"), () -> data,
                BotEntry::name, BotEntry::name);
        b.title(e -> Component.literal(e.name()))
                .subtitle(BotScreens::subtitle)
                .icon(e -> new ItemStack(Items.PLAYER_HEAD))
                .rowHeight(24)
                .sort(Component.translatable("lumenui.list.sort"), Comparator.comparing((BotEntry e) -> e.name().toLowerCase()))
                .emptyText(Component.translatable("lumenbotvanish.screen.empty"))
                .extra(Component.translatable("lumenbotvanish.screen.refresh"), () -> {
                    LumenBotVanishClient.request(Minecraft.getInstance());
                });
        current = b.build(null);
        mc.setScreenAndShow(current);
    }

    private static Component subtitle(BotEntry e) {
        return dimensionName(e.dimension()).copy().append("  " + e.x() + " " + e.y() + " " + e.z());
    }

    private static Component dimensionName(String dim) {
        return switch (dim) {
            case "minecraft:overworld" -> Component.translatable("lumenbotvanish.dimension.overworld");
            case "minecraft:the_nether" -> Component.translatable("lumenbotvanish.dimension.the_nether");
            case "minecraft:the_end" -> Component.translatable("lumenbotvanish.dimension.the_end");
            default -> Component.literal(dim);
        };
    }
}
