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
    public boolean hitMarker = true;
    public boolean strongPulse = true;
    public boolean itemKick = true;
    public float hitIntensity = 1.0f;

    // Podświetlenie
    public boolean highlight = true;
    public boolean highlightFill = true;
    public boolean highlightOutline = true;
    public float hitHue = 0.86f;
    public float highlightStrength = 0.85f;
    public float highlightTime = 0.45f;

    // Krytyki
    public boolean critEffects = true;
    public boolean critText = true;
    public int critStyle = 0;
    public float critHue = 0.13f;
    public float critAmount = 1.0f;
    public float critSize = 1.0f;

    // Kwadrat na celu
    public boolean target = true;
    public float targetHue = 0.86f;
    public float targetSize = 0.55f;
    public float targetSpeed = 120f;
    public float targetRange = 8f;

    // Świat
    public boolean customSky = false;
    public float skyHue = 0.72f;
    public float skySat = 0.7f;
    public float skyVal = 0.8f;
    public boolean customFog = false;
    public float fogHue = 0.83f;
    public float fogSat = 0.5f;
    public float fogVal = 0.85f;

    // Kosmetyki
    public boolean jumpCircles = true;
    public boolean jumpCirclesOthers = false;
    public float circleHue = 0.55f;
    public float circleSize = 1.2f;
    public float circleTime = 0.8f;
    public boolean chinaHat = false;
    public boolean chinaHatOthers = false;
    public float hatHue = 0.86f;
    public float hatRadius = 0.6f;
    public float hatHeight = 0.3f;
    public float hatAlpha = 0.6f;

    // Przedmioty
    public boolean itemTransform = false;
    public boolean swordsOnly = true;
    public float itemScale = 1.0f;
    public float itemX = 0f;
    public float itemY = 0f;
    public float itemZ = 0f;
    public float itemTilt = 0f;

    // Animacje
    public boolean swingAnim = true;
    public int swingStyle = 0;
    public float swingStrength = 1.0f;
    public float swingSlowdown = 1.0f;
    public boolean holdSway = false;
    public boolean smoothUse = true;

    // Ustawienia
    public boolean menuAnimations = true;
    public boolean menuBlur = true;
    public float uiHue = 0.72f;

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
