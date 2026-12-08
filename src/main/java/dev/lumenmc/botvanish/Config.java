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

    /** Hide bots from the server list ping player sample (hover list). The online count still includes them. */
    public boolean hideFromServerList = true;

    public static void load() {
        load(FabricLoader.getInstance().getConfigDir().resolve("lumenbotvanish.json"));
    }

    /** A missing file is created with the defaults. A file that cannot be read is left untouched (the user fixes it) and defaults are used. */
    static void load(Path path) {
        Config c = null;
        boolean broken = false;
        try {
            if (Files.exists(path)) c = GSON.fromJson(Files.readString(path), Config.class);
        } catch (Exception e) {
            broken = true;
            LumenBotVanish.LOGGER.error("Bad config {}: using defaults and NOT overwriting the file, fix or delete it", path, e);
        }
        if (c == null) c = new Config();
        INSTANCE = c;
        if (broken) return;
        try {
            Files.createDirectories(path.getParent());
            Files.writeString(path, GSON.toJson(c));
        } catch (Exception e) {
            LumenBotVanish.LOGGER.error("Could not save {}", path, e);
        }
    }
}
