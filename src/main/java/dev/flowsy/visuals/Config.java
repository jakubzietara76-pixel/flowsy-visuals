package dev.flowsy.visuals;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Wszystkie ustawienia moda. Zapisywane w config/flowsyvisuals.json. */
public final class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("flowsyvisuals.json");
    private static Config instance = new Config();

    public boolean enabled = true;

    // PvP
    public boolean playersOnly = false;
    public boolean hitSound = true;
    public boolean damageNumbers = true;
    public boolean killEffect = true;
    public boolean killBanner = true;
    public boolean killSound = true;

    // Hit effects
    public boolean hitMarker = true;
    public boolean strongPulse = true;
    public boolean itemKick = true;
    public float hitHue = 0.52f;
    public float hitIntensity = 1.0f;

    // Critical effects
    public boolean critEffects = true;
    public boolean critParticles = true;
    public boolean critText = true;
    public int critStyle = 0;
    public float critHue = 0.12f;

    // Particles
    public boolean hitParticles = true;
    public int particleType = 0;
    public float particleHue = 0.76f;
    public float particleAmount = 1.0f;
    public float particleSize = 1.0f;

    // Item visuals
    public boolean itemTransform = false;
    public boolean swordsOnly = true;
    public float itemScale = 1.0f;
    public float itemX = 0f;
    public float itemY = 0f;
    public float itemZ = 0f;
    public float itemTilt = 0f;

    // Animations
    public boolean swingAnim = true;
    public int swingStyle = 0;
    public float swingStrength = 1.0f;
    public float swingSlowdown = 1.0f;
    public boolean holdSway = false;
    public boolean smoothUse = true;

    // Settings
    public boolean menuAnimations = true;
    public float uiHue = 0.72f;
    public int particleLimit = 150;

    public static Config get() {
        return instance;
    }

    public static void load() {
        if (!Files.exists(FILE)) return;
        try {
            Config loaded = GSON.fromJson(Files.readString(FILE), Config.class);
            if (loaded != null) instance = loaded;
        } catch (IOException | RuntimeException e) {
            System.err.println("[FLOWSY] Nie udało się wczytać konfiguracji: " + e.getMessage());
        }
    }

    public static void save() {
        try {
            Files.writeString(FILE, GSON.toJson(instance));
        } catch (IOException e) {
            System.err.println("[FLOWSY] Nie udało się zapisać konfiguracji: " + e.getMessage());
        }
    }

    public static void reset() {
        instance = new Config();
        save();
    }
}
