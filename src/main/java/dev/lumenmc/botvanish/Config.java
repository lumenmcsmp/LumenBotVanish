package dev.lumenmc.botvanish;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

/** config/lumenbotvanish.json. Read when the server starts. */
public final class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    public static Config INSTANCE = new Config();

    /** Mark bots as "not listed" in the tab list. They still render in the world. */
    public boolean hideFromTab = true;
    /** Register the read-only {@code /bots} chat command (for players without the client mod). Needs a restart to change. */
    public boolean command = true;

    public static void load() {
        Path path = FabricLoader.getInstance().getConfigDir().resolve("lumenbotvanish.json");
        Config c = null;
        try {
            if (Files.exists(path)) c = GSON.fromJson(Files.readString(path), Config.class);
        } catch (Exception e) {
            LumenBotVanish.LOGGER.error("Bad config {}, using defaults", path, e);
        }
        if (c == null) c = new Config();
        INSTANCE = c;
        try {
            Files.createDirectories(path.getParent());
            Files.writeString(path, GSON.toJson(c));
        } catch (Exception e) {
            LumenBotVanish.LOGGER.error("Could not save {}", path, e);
        }
    }
}
