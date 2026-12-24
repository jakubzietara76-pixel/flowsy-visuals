package dev.larp.visuals;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Wszystkie ustawienia moda. Zapisywane w config/larpvisuals.json. */
public final class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("larpvisuals.json");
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

    public boolean colorCycle = false;
    public float cycleSpeed = 0.05f;
    public boolean storm = false;
    public float stormHue = 0.62f;
    public float stormAlpha = 0.95f;
    public float stormSpeed = 1.0f;
    public boolean mist = false;
    public float mistDistance = 0.6f;

    // Blok
    public boolean blockOverlay = true;
    public float blockHue = 0.55f;
    public float blockAlpha = 0.25f;
    public float blockLine = 0.008f;
    public boolean blockRainbow = false;
    public boolean blockSmooth = true;

    // Świecący przedmiot
    public boolean itemGlow = false;
    public float itemHue = 0.62f;
    public float itemAlpha = 0.65f;
    public float itemGlowStrength = 0.7f;
    public boolean itemRainbow = false;

    // Widgety
    public boolean wBar = true;
    public boolean wHotkeys = false;
    public boolean wPotions = true;
    public boolean wInventory = true;
    public boolean wArmor = true;
    public boolean wInfo = true;
    public boolean wKeystrokes = false;
    public boolean wTarget = true;
    public float widgetAlpha = 0.55f;
    public java.util.Map<String, float[]> positions = new java.util.HashMap<>();

    // Atmosfera
    public boolean mistFx = false;
    public float mistHue = 0.76f;
    public float mistDensity = 1.0f;
    public float moteAmount = 1.0f;
    public float mistRadius = 18f;
    public boolean lightning = false;
    public float lightningHue = 0.66f;
    public float lightningRate = 1.0f;
    public boolean thunder = false;
    public boolean trail = false;
    public float trailHue = 0.76f;
    public float trailTime = 0.9f;
    public boolean itemOutlineOnly = false;
    public float widgetScale = 1.0f;
    public java.util.Map<String, Float> scales = new java.util.HashMap<>();
    public java.util.Set<String> friends = new java.util.LinkedHashSet<>();
    public float friendHue = 0.38f;

    // Nick, aura, dźwięki
    public boolean nameProtect = false;
    public String fakeName = "Larp";
    public boolean aura = false;
    public boolean auraTarget = true;
    public boolean auraSelf = true;
    public boolean auraRainbow = true;
    public float auraHue = 0.8f;
    public int auraCount = 3;
    public float auraSpeed = 1.0f;
    public float auraSize = 1.0f;
    public int hitSoundType = 1;
    public float hitSoundVolume = 0.8f;
    public boolean muteVanillaHits = false;

    public int language = 0;
    public float bannerScale = 1.0f;
    public boolean wings = false;
    public int wingStyle = 0;
    public float wingHue = 0.76f;
    public float wingSaturation = 0.45f;
    public float wingSize = 1.0f;
    public boolean hat = false;
    public int hatStyle = 0;
    public float hatStyleHue = 0.82f;
    public boolean cosmeticsOthers = false;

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
        migrate();
        if (!Files.exists(FILE)) return;
        try {
            Config loaded = GSON.fromJson(Files.readString(FILE), Config.class);
            if (loaded != null) instance = loaded;
        } catch (IOException | RuntimeException e) {
            System.err.println("[LARP] Nie udało się wczytać konfiguracji: " + e.getMessage());
        }
    }

    /** Kopiuje ustawienia i profile z poprzedniej nazwy moda. */
    private static void migrate() {
        for (String suffix : new String[]{"", "-profil-1", "-profil-2", "-profil-3"}) {
            Path old = FILE.resolveSibling("flowsyvisuals" + suffix + ".json");
            Path now = FILE.resolveSibling("larpvisuals" + suffix + ".json");
            try {
                if (Files.exists(old) && !Files.exists(now)) Files.copy(old, now);
            } catch (IOException e) {
                System.err.println("[LARP] Nie udało się przenieść ustawień: " + e.getMessage());
            }
        }
    }

    public static void save() {
        try {
            Files.writeString(FILE, GSON.toJson(instance));
        } catch (IOException e) {
            System.err.println("[LARP] Nie udało się zapisać konfiguracji: " + e.getMessage());
        }
    }

    public static void reset() {
        instance = new Config();
        save();
    }
}
