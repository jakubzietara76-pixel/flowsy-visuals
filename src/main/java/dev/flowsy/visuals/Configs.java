package dev.flowsy.visuals;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Zapisane profile ustawień (config/flowsyvisuals-profil-N.json). */
public final class Configs {
    public static Path slot(int n) {
        return FabricLoader.getInstance().getConfigDir().resolve("flowsyvisuals-profil-" + n + ".json");
    }

    public static boolean exists(int n) {
        return Files.exists(slot(n));
    }

    public static void save(int n) {
        Config.save();
        try {
            Files.copy(Config.FILE, slot(n), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            System.err.println("[FLOWSY] Nie udało się zapisać profilu: " + e.getMessage());
        }
    }

    public static void load(int n) {
        if (!exists(n)) return;
        try {
            Files.copy(slot(n), Config.FILE, StandardCopyOption.REPLACE_EXISTING);
            Config.load();
        } catch (IOException e) {
            System.err.println("[FLOWSY] Nie udało się wczytać profilu: " + e.getMessage());
        }
    }
}
