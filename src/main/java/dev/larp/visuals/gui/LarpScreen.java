package dev.larp.visuals.gui;

import dev.larp.visuals.Config;
import dev.larp.visuals.Configs;
import dev.larp.visuals.Effects;
import dev.larp.visuals.HitSounds;
import dev.larp.visuals.Hud;
import dev.larp.visuals.ItemAnim;
import dev.larp.visuals.Lang;
import dev.larp.visuals.Packs;
import dev.larp.visuals.Ui;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/** Menu: pasek zakładek po lewej, karty funkcji po prawej. LPM włącza, PPM otwiera ustawienia. */
public final class LarpScreen extends Screen {
    private static final Identifier LOGO = Identifier.of("larpvisuals", "logo.png");
    private static final Identifier ICONS = Identifier.of("larpvisuals", "icons.png");
    public static final String[] TABS = {"Combat", "Movement", "Player", "Visuals", "Client",
            "Friends", "Configs", "Hud"};
    // wymiary w "jednostkach projektu"; całość skaluje się do okna
    private static final String[] HATS = {"Korona", "Aureola", "Czapka Mikołaja", "Cylinder", "Rogi", "Uszy królika"};
    private static final String[] WINGS = {"Anielskie", "Demoniczne", "Tęczowe"};
    private static final int W = 570, H = 376, SIDE = 140, HEAD = 46, CARD = 46, ROW = 30;
    private static int tab;

    private final List<Module> modules = new ArrayList<>();
    private final List<Row> rows = new ArrayList<>();
    private Module opened;
    private Module hovered;
    private String search;
    private Slider dragging;
    private Input typing;
    private float scale = 1, scroll, scrollShown, open, marker = -1, slide;
    private float left, top;
    private long lastFrame = System.currentTimeMillis();

    public LarpScreen() {
        super(Text.literal("LARP VISUALS"));
    }

    // ---------- funkcje i kontrolki ----------

    private static final class Module {
        final String name, description;
        BooleanSupplier on;
        Consumer<Boolean> set;
        Runnable settings;
        Runnable click;
        float hover;

        Module(String name, String description) {
            this.name = name;
            this.description = description;
        }
    }

    private abstract static class Row {
        final String label;
        float hover;

        Row(String label) {
            this.label = label;
        }
    }

    private static final class Toggle extends Row {
        final BooleanSupplier get;
        final Consumer<Boolean> set;

        Toggle(String label, BooleanSupplier get, Consumer<Boolean> set) {
            super(label);
            this.get = get;
            this.set = set;
        }
    }

    private static final class Slider extends Row {
        final float min, max;
        final Supplier<Float> get;
        final Consumer<Float> set;
        final boolean hue;

        Slider(String label, float min, float max, boolean hue, Supplier<Float> get, Consumer<Float> set) {
            super(label);
            this.min = min;
            this.max = max;
            this.hue = hue;
            this.get = get;
            this.set = set;
        }
    }

    private static final class Cycle extends Row {
        final String[] values;
        final IntSupplier get;
        final IntConsumer set;

        Cycle(String label, String[] values, IntSupplier get, IntConsumer set) {
            super(label);
            this.values = values;
            this.get = get;
            this.set = set;
        }
    }

    private static final class Input extends Row {
        final Supplier<String> get;
        final Consumer<String> set;

        Input(String label, Supplier<String> get, Consumer<String> set) {
            super(label);
            this.get = get;
            this.set = set;
        }
    }

    private void toggle(String l, BooleanSupplier g, Consumer<Boolean> s) {
        rows.add(new Toggle(l, g, s));
    }

    private void slider(String l, float min, float max, Supplier<Float> g, Consumer<Float> s) {
        rows.add(new Slider(l, min, max, false, g, s));
    }

    private void hue(String l, Supplier<Float> g, Consumer<Float> s) {
        rows.add(new Slider(l, 0f, 0.999f, true, g, s));
    }

    private void cycle(String l, String[] v, IntSupplier g, IntConsumer s) {
        rows.add(new Cycle(l, v, g, s));
    }

    private Module module(String name, String description, BooleanSupplier on, Consumer<Boolean> set, Runnable settings) {
        Module m = new Module(name, description);
        m.on = on;
        m.set = set;
        m.settings = settings;
        modules.add(m);
        return m;
    }

    private void action(String name, String description, Runnable click) {
        module(name, description, null, null, null).click = click;
    }

    private void collect(int category) {
        Config c = Config.get();
        switch (category) {
            case 0 -> {
                module("Podświetlenie", "Koloruje trafioną postać", () -> c.highlight, v -> c.highlight = v, () -> {
                    toggle("Kolorowa postać", () -> c.highlightFill, v -> c.highlightFill = v);
                    toggle("Świecący obrys", () -> c.highlightOutline, v -> c.highlightOutline = v);
                    hue("Kolor", () -> c.hitHue, v -> c.hitHue = v);
                    slider("Siła koloru", 0.1f, 1f, () -> c.highlightStrength, v -> c.highlightStrength = v);
                    slider("Czas (s)", 0.1f, 2f, () -> c.highlightTime, v -> c.highlightTime = v);
                });
                module("Efekty krytyka", "Gwiazdy i meteory po krytyku", () -> c.critEffects, v -> c.critEffects = v, () -> {
                    cycle("Styl", Effects.CRIT_NAMES, () -> c.critStyle, v -> c.critStyle = v);
                    hue("Kolor", () -> c.critHue, v -> c.critHue = v);
                    slider("Ilość", 0.2f, 3f, () -> c.critAmount, v -> c.critAmount = v);
                    slider("Rozmiar", 0.4f, 2.5f, () -> c.critSize, v -> c.critSize = v);
                    toggle("Napis CRITICAL", () -> c.critText, v -> c.critText = v);
                });
                module("Kwadrat na celu", "Kręci się na wskazanej postaci", () -> c.target, v -> c.target = v, () -> {
                    hue("Kolor", () -> c.targetHue, v -> c.targetHue = v);
                    slider("Rozmiar", 0.2f, 1.5f, () -> c.targetSize, v -> c.targetSize = v);
                    slider("Obrót (°/s)", -720f, 720f, () -> c.targetSpeed, v -> c.targetSpeed = v);
                    slider("Zasięg (bloki)", 3f, 32f, () -> c.targetRange, v -> c.targetRange = v);
                });
                module("Aura", "Komety i blask wokół postaci", () -> c.aura, v -> c.aura = v, () -> {
                    toggle("Na celu", () -> c.auraTarget, v -> c.auraTarget = v);
                    toggle("Na tobie (widok F5)", () -> c.auraSelf, v -> c.auraSelf = v);
                    toggle("Zmienne kolory", () -> c.auraRainbow, v -> c.auraRainbow = v);
                    hue("Kolor", () -> c.auraHue, v -> c.auraHue = v);
                    slider("Liczba komet", 1f, 6f, () -> (float) c.auraCount, v -> c.auraCount = Math.round(v));
                    slider("Prędkość", 0.2f, 3f, () -> c.auraSpeed, v -> c.auraSpeed = v);
                    slider("Rozmiar", 0.5f, 2f, () -> c.auraSize, v -> c.auraSize = v);
                });
                module("Znacznik trafienia", "Krzyżyk przy celowniku", () -> c.hitMarker, v -> c.hitMarker = v, null);
                module("Puls ciosu", "Błysk ekranu przy mocnym ciosie", () -> c.strongPulse, v -> c.strongPulse = v,
                        () -> slider("Intensywność", 0f, 2f, () -> c.hitIntensity, v -> c.hitIntensity = v));
                module("Liczby obrażeń", "Pokazuje zadane obrażenia", () -> c.damageNumbers, v -> c.damageNumbers = v, null);
                module("Dźwięk trafienia", "Bubble, Pop, Smooth", () -> c.hitSound, v -> c.hitSound = v, () -> {
                    cycle("Dźwięk", HitSounds.NAMES, () -> c.hitSoundType, v -> {
                        c.hitSoundType = v;
                        HitSounds.play(false); // podsłuch
                    });
                    slider("Głośność", 0.1f, 1f, () -> c.hitSoundVolume, v -> c.hitSoundVolume = v);
                });
                module("Wycisz oryginalne", "Bez dźwięków ciosu z gry", () -> c.muteVanillaHits,
                        v -> c.muteVanillaHits = v, null);
                module("Eliminacja", "Żniwiarz z nickiem ofiary", () -> c.killEffect, v -> c.killEffect = v, () -> {
                    toggle("Baner", () -> c.killBanner, v -> c.killBanner = v);
                    toggle("Dźwięk", () -> c.killSound, v -> c.killSound = v);
                    slider("Rozmiar baneru", 0.4f, 2f, () -> c.bannerScale, v -> c.bannerScale = v);
                    toggle("Podgląd baneru", () -> Hud.preview, v -> Hud.preview = v);
                });
                module("Odrzut broni", "Broń odskakuje po trafieniu", () -> c.itemKick, v -> c.itemKick = v, null);
            }
            case 1 -> {
                module("Jump Circles", "Kręgi przy skoku", () -> c.jumpCircles, v -> c.jumpCircles = v, () -> {
                    toggle("Także inni gracze", () -> c.jumpCirclesOthers, v -> c.jumpCirclesOthers = v);
                    hue("Kolor", () -> c.circleHue, v -> c.circleHue = v);
                    slider("Promień", 0.4f, 3f, () -> c.circleSize, v -> c.circleSize = v);
                    slider("Czas (s)", 0.3f, 2f, () -> c.circleTime, v -> c.circleTime = v);
                });
                module("Smuga", "Świetlisty ślad za tobą", () -> c.trail, v -> c.trail = v, () -> {
                    hue("Kolor", () -> c.trailHue, v -> c.trailHue = v);
                    slider("Długość (s)", 0.2f, 2.5f, () -> c.trailTime, v -> c.trailTime = v);
                });
            }
            case 2 -> {
                module("China Hat", "Kapelusz w widoku F5", () -> c.chinaHat, v -> c.chinaHat = v, () -> {
                    toggle("Także inni gracze", () -> c.chinaHatOthers, v -> c.chinaHatOthers = v);
                    hue("Kolor", () -> c.hatHue, v -> c.hatHue = v);
                    slider("Szerokość", 0.3f, 1.2f, () -> c.hatRadius, v -> c.hatRadius = v);
                    slider("Wysokość", 0.1f, 0.8f, () -> c.hatHeight, v -> c.hatHeight = v);
                    slider("Krycie", 0.1f, 1f, () -> c.hatAlpha, v -> c.hatAlpha = v);
                });
                module("Skrzydła", "Anielskie, demoniczne, tęczowe", () -> c.wings, v -> c.wings = v, () -> {
                    cycle("Styl", LarpScreen.WINGS, () -> c.wingStyle, v -> c.wingStyle = v);
                    hue("Kolor", () -> c.wingHue, v -> c.wingHue = v);
                    slider("Nasycenie", 0f, 1f, () -> c.wingSaturation, v -> c.wingSaturation = v);
                    slider("Rozmiar", 0.5f, 1.8f, () -> c.wingSize, v -> c.wingSize = v);
                    toggle("Także inni gracze", () -> c.cosmeticsOthers, v -> c.cosmeticsOthers = v);
                });
                module("Czapka", "Korona, aureola i inne", () -> c.hat, v -> c.hat = v, () -> {
                    cycle("Model", LarpScreen.HATS, () -> c.hatStyle, v -> c.hatStyle = v);
                    hue("Kolor", () -> c.hatStyleHue, v -> c.hatStyleHue = v);
                    toggle("Także inni gracze", () -> c.cosmeticsOthers, v -> c.cosmeticsOthers = v);
                });
                module("Świecący przedmiot", "Poświata i przezroczystość", () -> c.itemGlow, v -> c.itemGlow = v, () -> {
                    toggle("Miecz tylko jako obwódka", () -> c.itemOutlineOnly, v -> c.itemOutlineOnly = v);
                    hue("Kolor poświaty", () -> c.itemHue, v -> c.itemHue = v);
                    slider("Siła poświaty", 0f, 1f, () -> c.itemGlowStrength, v -> c.itemGlowStrength = v);
                    slider("Krycie przedmiotu", 0f, 1f, () -> c.itemAlpha, v -> c.itemAlpha = v);
                    toggle("Tęczowa poświata", () -> c.itemRainbow, v -> c.itemRainbow = v);
                });
                module("Ułożenie przedmiotu", "Skala i pozycja w ręce", () -> c.itemTransform, v -> c.itemTransform = v, () -> {
                    toggle("Tylko miecze", () -> c.swordsOnly, v -> c.swordsOnly = v);
                    slider("Skala", 0.4f, 1.6f, () -> c.itemScale, v -> c.itemScale = v);
                    slider("Poziomo", -0.4f, 0.4f, () -> c.itemX, v -> c.itemX = v);
                    slider("Pionowo", -0.4f, 0.4f, () -> c.itemY, v -> c.itemY = v);
                    slider("Głębokość", -0.4f, 0.4f, () -> c.itemZ, v -> c.itemZ = v);
                    slider("Nachylenie", -45f, 45f, () -> c.itemTilt, v -> c.itemTilt = v);
                });
                module("Animacja miecza", "Własne style machnięcia", () -> c.swingAnim, v -> c.swingAnim = v, () -> {
                    cycle("Styl", ItemAnim.SWING_NAMES, () -> c.swingStyle, v -> c.swingStyle = v);
                    slider("Siła", 0f, 2f, () -> c.swingStrength, v -> c.swingStrength = v);
                    slider("Czas machnięcia", 0.7f, 2f, () -> c.swingSlowdown, v -> c.swingSlowdown = v);
                });
                module("Tekstury", "Zestawy mieczy i przedmiotów", null, null,
                        () -> cycle("Zestaw", Packs.NAMES, Packs::current, Packs::select));
                module("Płynne używanie", "Łagodne przejścia itemów", () -> c.smoothUse, v -> c.smoothUse = v, null);
                module("Kołysanie", "Broń lekko porusza się w dłoni", () -> c.holdSway, v -> c.holdSway = v, null);
            }
            case 3 -> {
                module("Mgła Larp", "Mgła i cząsteczki wokół ciebie", () -> c.mistFx, v -> c.mistFx = v, () -> {
                    hue("Kolor", () -> c.mistHue, v -> c.mistHue = v);
                    slider("Gęstość mgły", 0f, 2f, () -> c.mistDensity, v -> c.mistDensity = v);
                    slider("Cząsteczki", 0f, 2f, () -> c.moteAmount, v -> c.moteAmount = v);
                    slider("Promień", 8f, 32f, () -> c.mistRadius, v -> c.mistRadius = v);
                });
                module("Pioruny", "Rozgałęzione błyskawice", () -> c.lightning, v -> c.lightning = v, () -> {
                    hue("Kolor", () -> c.lightningHue, v -> c.lightningHue = v);
                    slider("Częstotliwość", 0.2f, 4f, () -> c.lightningRate, v -> c.lightningRate = v);
                    toggle("Grzmot", () -> c.thunder, v -> c.thunder = v);
                });
                module("Burzowe niebo", "Ciemne, płynące chmury", () -> c.storm, v -> c.storm = v, () -> {
                    hue("Kolor", () -> c.stormHue, v -> c.stormHue = v);
                    slider("Krycie", 0.2f, 1f, () -> c.stormAlpha, v -> c.stormAlpha = v);
                    slider("Prędkość", 0f, 2.5f, () -> c.stormSpeed, v -> c.stormSpeed = v);
                });
                module("Kolor nieba", "Własna barwa nieba", () -> c.customSky, v -> c.customSky = v, () -> {
                    hue("Kolor", () -> c.skyHue, v -> c.skyHue = v);
                    slider("Nasycenie", 0f, 1f, () -> c.skySat, v -> c.skySat = v);
                    slider("Jasność", 0f, 1f, () -> c.skyVal, v -> c.skyVal = v);
                });
                module("Kolor mgły", "Barwa mgły w oddali", () -> c.customFog, v -> c.customFog = v, () -> {
                    hue("Kolor", () -> c.fogHue, v -> c.fogHue = v);
                    slider("Nasycenie", 0f, 1f, () -> c.fogSat, v -> c.fogSat = v);
                    slider("Jasność", 0f, 1f, () -> c.fogVal, v -> c.fogVal = v);
                });
                module("Gęsta mgła", "Skraca widoczność", () -> c.mist, v -> c.mist = v,
                        () -> slider("Widoczność", 0.2f, 1f, () -> c.mistDistance, v -> c.mistDistance = v));
                module("Zmienne kolory", "Barwy świata płynnie się zmieniają", () -> c.colorCycle, v -> c.colorCycle = v,
                        () -> slider("Tempo", 0.01f, 0.5f, () -> c.cycleSpeed, v -> c.cycleSpeed = v));
                module("Podświetlenie bloku", "Pokazuje wskazywany blok", () -> c.blockOverlay, v -> c.blockOverlay = v, () -> {
                    hue("Kolor", () -> c.blockHue, v -> c.blockHue = v);
                    slider("Krycie", 0f, 0.8f, () -> c.blockAlpha, v -> c.blockAlpha = v);
                    slider("Grubość krawędzi", 0.002f, 0.03f, () -> c.blockLine, v -> c.blockLine = v);
                    toggle("Płynne przesuwanie", () -> c.blockSmooth, v -> c.blockSmooth = v);
                    toggle("Tęczowy kolor", () -> c.blockRainbow, v -> c.blockRainbow = v);
                });
            }
            case 4 -> {
                module("LARP VISUALS", "Włącza i wyłącza cały mod", () -> c.enabled, v -> c.enabled = v, null);
                module("Język / Language", "Polski lub angielski", null, null,
                        () -> cycle("Język / Language", Lang.NAMES, () -> c.language, v -> c.language = v));
                module("Name Protect", "Ukrywa twój nick na ekranie", () -> c.nameProtect, v -> c.nameProtect = v,
                        () -> rows.add(new Input("Wyświetlana nazwa", () -> c.fakeName, v -> c.fakeName = v)));
                module("Tylko gracze", "Efekty bez mobów", () -> c.playersOnly, v -> c.playersOnly = v, null);
                module("Animacje menu", "Płynne przejścia", () -> c.menuAnimations, v -> c.menuAnimations = v, null);
                module("Rozmycie tła", "Rozmywa grę za menu", () -> c.menuBlur, v -> c.menuBlur = v, null);
                module("Kolor menu", "Akcent menu i widgetów", null, null,
                        () -> hue("Kolor", () -> c.uiHue, v -> c.uiHue = v));
            }
            case 5 -> {
                module("Kolor znajomych", "Kwadrat i podświetlenie", null, null,
                        () -> hue("Kolor", () -> c.friendHue, v -> c.friendHue = v));
                List<String> names = new ArrayList<>(c.friends);
                if (client != null && client.getNetworkHandler() != null) {
                    for (PlayerListEntry entry : client.getNetworkHandler().getPlayerList()) {
                        String name = entry.getProfile().getName();
                        if (!names.contains(name) && !entry.getProfile().getId().equals(client.getSession().getUuidOrNull())) {
                            names.add(name);
                        }
                    }
                }
                for (String name : names) {
                    module(name, "Kliknij, aby dodać lub usunąć", () -> c.friends.contains(name), v -> {
                        if (v) c.friends.add(name);
                        else c.friends.remove(name);
                    }, null);
                }
            }
            case 6 -> {
                for (int i = 1; i <= 3; i++) {
                    int slot = i;
                    action("Zapisz profil " + i, "Nadpisuje slot " + i, () -> {
                        Configs.save(slot);
                        refresh();
                    });
                    action("Wczytaj profil " + i, Configs.exists(i) ? "Gotowy do wczytania" : "Slot jest pusty", () -> {
                        Configs.load(slot);
                        refresh();
                    });
                }
                action("Przywróć domyślne", "Zeruje wszystkie ustawienia", () -> {
                    Config.reset();
                    refresh();
                });
            }
            default -> {
                action("Przesuń i skaluj", "Myszka przesuwa, kółko zmienia rozmiar",
                        () -> client.setScreen(new HudEditScreen()));
                module("Wielkość widgetów", "Skala wszystkich naraz", null, null, () -> {
                    slider("Skala", 0.5f, 2f, () -> c.widgetScale, v -> c.widgetScale = v);
                    slider("Krycie tła", 0.1f, 0.9f, () -> c.widgetAlpha, v -> c.widgetAlpha = v);
                });
                module("Pasek górny", "Logo, nick, avatar i FPS", () -> c.wBar, v -> c.wBar = v, null);
                module("Ekwipunek", "Zawartość plecaka", () -> c.wInventory, v -> c.wInventory = v, null);
                module("Zbroja i ręce", "Wytrzymałość sprzętu", () -> c.wArmor, v -> c.wArmor = v, null);
                module("Mikstury", "Aktywne efekty", () -> c.wPotions, v -> c.wPotions = v, null);
                module("Cel", "Życie wskazanej postaci", () -> c.wTarget, v -> c.wTarget = v, null);
                module("Pozycja i ping", "Współrzędne i prędkość", () -> c.wInfo, v -> c.wInfo = v, null);
                module("Klawisze i CPS", "WASD, mysz i spacja", () -> c.wKeystrokes, v -> c.wKeystrokes = v, null);
                module("Skróty", "Lista klawiszy", () -> c.wHotkeys, v -> c.wHotkeys = v, null);
            }
        }
    }

    /** Buduje listę kart bieżącej zakładki (albo wyników wyszukiwania). */
    private void refresh() {
        modules.clear();
        rows.clear();
        dragging = null;
        typing = null;
        if (search == null || search.isEmpty()) {
            collect(tab);
        } else {
            for (int i = 0; i < TABS.length; i++) collect(i);
            String wanted = search.toLowerCase(Locale.ROOT);
            modules.removeIf(m -> !Lang.tr(m.name).toLowerCase(Locale.ROOT).contains(wanted));
        }
        if (opened != null) {
            String name = opened.name;
            opened = modules.stream().filter(m -> m.name.equals(name)).findFirst().orElse(null);
        }
        if (opened != null) {
            if (opened.on != null) toggle("Włączone", opened.on, opened.set);
            opened.settings.run();
        }
    }

    public void select(int index) {
        tab = index;
        opened = null;
        search = null;
        scroll = scrollShown = 0;
        slide = Config.get().menuAnimations ? 24 : 0;
        refresh();
    }

    /** Otwiera ustawienia funkcji o podanej nazwie z bieżącej zakładki. */
    public void openSettings(String name) {
        modules.stream().filter(m -> m.name.equals(name)).findFirst().ifPresent(m -> {
            opened = m;
            scroll = scrollShown = 0;
            refresh();
        });
    }

    // ---------- rysowanie ----------

    @Override
    protected void init() {
        scale = Math.min(1f, Math.min((width - 8f) / W, (height - 8f) / H));
        left = (width - W * scale) / 2f;
        top = (height - H * scale) / 2f;
        refresh();
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        if (Config.get().menuBlur) super.renderBackground(ctx, mouseX, mouseY, delta);
        else ctx.fill(0, 0, width, height, 0x66000000);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        Config c = Config.get();
        long now = System.currentTimeMillis();
        float dt = Math.min(100, now - lastFrame) / 1000f;
        lastFrame = now;
        float ease = c.menuAnimations ? 1f - (float) Math.exp(-14f * dt) : 1f;
        open += (1 - open) * ease;
        slide -= slide * ease;
        scroll = Math.min(scroll, maxScroll());
        scrollShown += (scroll - scrollShown) * ease;

        renderBackground(ctx, mouseX, mouseY, delta);
        double mx = (mouseX - left) / scale, my = (mouseY - top) / scale;
        int rgb = Effects.rgb(c.uiHue);
        int accent = 0xFF000000 | rgb;

        ctx.getMatrices().push();
        ctx.getMatrices().translate(left, top + (1 - open) * 20, 0);
        ctx.getMatrices().scale(scale, scale, 1f);

        Glass.fill(ctx, 0, 0, W, H, 12, 0xF5151620, 0xF5151620);
        Glass.fill(ctx, 0, 0, SIDE, H, 12, 0xF5191B26, 0xF5191B26);
        ctx.fill(SIDE, 12, SIDE + 1, H - 12, 0x22FFFFFF);
        ctx.fill(SIDE, HEAD, W - 12, HEAD + 1, 0x18FFFFFF);
        Glass.rim(ctx, 0, 0, W, H, 12, 0x30FFFFFF, 0x10FFFFFF);

        // logo i nazwa
        ctx.drawTexture(RenderLayer::getGuiTextured, LOGO, 8, 9, 0, 0, 36, 36, 128, 128, 128, 128);
        Ui.draw(ctx, "Larp Visuals", 48, 17, 0xFFFFFFFF);
        small(ctx, "Version: 1.5", 48, 30, 0xFF8B90A6);

        small(ctx, "FEATURES", 14, 60, 0xFF666B82);
        small(ctx, "OTHER", 14, tabY(5) - 14, 0xFF666B82);
        float wanted = tabY(tab);
        marker = marker < 0 ? wanted : marker + (wanted - marker) * ease;
        Glass.fill(ctx, 8, marker, SIDE - 16, 26, 7, accent, accent);
        for (int i = 0; i < TABS.length; i++) {
            int y = tabY(i);
            boolean hover = inside(mx, my, 8, y, SIDE - 16, 26);
            if (hover && i != tab) Glass.fill(ctx, 8, y, SIDE - 16, 26, 7, 0x14FFFFFF, 0x14FFFFFF);
            icon(ctx, i, 17, y + 7, i == tab ? 0xFFFFFFFF : 0xFFC7CADA);
            Ui.draw(ctx, TABS[i], 38, y + 8, i == tab ? 0xFFFFFFFF : 0xFFC7CADA);
        }

        // nagłówek
        icon(ctx, tab, SIDE + 14, 17, 0xFFFFFFFF);
        String title = opened != null ? opened.name : TABS[tab];
        Ui.draw(ctx, title, SIDE + 34, 18, 0xFFFFFFFF);
        String hint = opened != null ? opened.description
                : hovered != null ? hovered.description : "LPM włącza, PPM ustawienia";
        int hx = SIDE + 34 + Ui.width(title) + 8;
        small(ctx, "•  " + fit(search != null ? Lang.tr("Szukaj") + ": " + search + "_" : hint, W - 44 - hx), hx, 19, 0xFF8B90A6);
        icon(ctx, 8, W - 30, 16, search != null ? accent : 0xFF9DA1B5);

        ctx.getMatrices().pop();

        int clipLeft = Math.round(left + (SIDE + 2) * scale), clipTop = Math.round(top + (HEAD + 4) * scale);
        ctx.enableScissor(clipLeft, clipTop, Math.round(left + (W - 2) * scale), Math.round(top + (H - 6) * scale));
        ctx.getMatrices().push();
        ctx.getMatrices().translate(left, top + (1 - open) * 20, 0);
        ctx.getMatrices().scale(scale, scale, 1f);
        ctx.getMatrices().translate(slide, -scrollShown, 0);

        hovered = null;
        double contentY = my + scrollShown;
        boolean inView = my > HEAD && my < H - 6;
        if (opened == null) {
            for (int i = 0; i < modules.size(); i++) {
                Module m = modules.get(i);
                int x = cardX(i), y = cardY(i), w = cardWidth();
                boolean hover = inView && inside(mx, contentY, x, y, w, CARD - 6);
                if (hover) hovered = m;
                m.hover += ((hover ? 1 : 0) - m.hover) * ease;
                boolean on = m.on != null && m.on.getAsBoolean();
                Glass.fill(ctx, x, y, w, CARD - 6, 7, Glass.white(0.035f + 0.045f * m.hover),
                        Glass.white(0.025f + 0.04f * m.hover));
                if (on) {
                    Glass.fill(ctx, x, y, w, CARD - 6, 7, Hud.argb(0.20f, rgb), Hud.argb(0.08f, rgb));
                    Glass.fill(ctx, x + 1, y + 9, 2.5f, CARD - 24, 1.2f, accent, accent);
                }
                int room = w - (m.settings != null ? 38 : 20);
                Ui.draw(ctx, fit(m.name, room), x + 11, y + 9, on ? 0xFFFFFFFF : 0xFFD3D6E4);
                small(ctx, fit(m.description, Math.round(room / 0.8f)), x + 11, y + 24, 0xFF8388A0);
                if (m.settings != null) {
                    for (int d = 0; d < 3; d++) {
                        Glass.fill(ctx, x + w - 22 + d * 5, y + 19, 2.5f, 2.5f, 1.2f, 0xFF8B90A6, 0xFF8B90A6);
                    }
                }
            }
        } else {
            for (int i = 0; i < rows.size(); i++) drawRow(ctx, rows.get(i), i, mx, contentY, ease, accent, rgb);
            int by = HEAD + 10 + rows.size() * ROW;
            Glass.fill(ctx, SIDE + 12, by, 74, ROW - 5, 7, Hud.argb(0.5f, rgb), Hud.argb(0.35f, rgb));
            Ui.centered(ctx, "‹ Wróć", SIDE + 49, by + 8, 0xFFFFFFFF);
        }
        ctx.getMatrices().pop();
        ctx.disableScissor();
    }

    private void drawRow(DrawContext ctx, Row row, int i, double mx, double my, float ease, int accent, int rgb) {
        int x = SIDE + 12, w = W - SIDE - 24, y = HEAD + 10 + i * ROW;
        boolean hover = inside(mx, my, x, y, w, ROW - 5);
        row.hover += ((hover ? 1 : 0) - row.hover) * ease;
        Glass.fill(ctx, x, y, w, ROW - 5, 7, Glass.white(0.035f + 0.04f * row.hover),
                Glass.white(0.025f + 0.035f * row.hover));
        Ui.draw(ctx, row.label, x + 11, y + 8, 0xFFE3E5F0);

        if (row instanceof Toggle t) {
            boolean on = t.get.getAsBoolean();
            Glass.fill(ctx, x + w - 40, y + 6, 30, 13, 6.5f, on ? accent : 0xFF3A3E52, on ? accent : 0xFF3A3E52);
            Glass.fill(ctx, x + w - (on ? 22 : 38), y + 7.5f, 10, 10, 5, 0xFFFFFFFF, 0xFFE3E6F5);
        } else if (row instanceof Slider s) {
            int bx = barX(), bw = barWidth();
            float f = Math.max(0, Math.min(1, (s.get.get() - s.min) / (s.max - s.min)));
            if (s.hue) {
                for (int k = 0; k < bw; k += 2) {
                    ctx.fill(bx + k, y + 10, bx + Math.min(k + 2, bw), y + 15, 0xFF000000 | Effects.rgb(k / (float) bw));
                }
            } else {
                Glass.fill(ctx, bx, y + 10, bw, 5, 2.5f, 0xFF33374A, 0xFF33374A);
                Glass.fill(ctx, bx, y + 10, Math.max(5, f * bw), 5, 2.5f, accent, accent);
                String value = s.max < 0.1f ? String.format(Locale.ROOT, "%.3f", s.get.get())
                        : s.max > 4f ? String.valueOf(Math.round(s.get.get()))
                        : String.format(Locale.ROOT, "%.2f", s.get.get());
                Ui.draw(ctx, value, bx - Ui.width(value) - 10, y + 8, 0xFFAAB0C8);
            }
            Glass.fill(ctx, bx + f * bw - 6, y + 6.5f, 12, 12, 6,
                    s.hue ? 0xFF000000 | Effects.rgb(s.get.get()) : 0xFFFFFFFF,
                    s.hue ? 0xFF000000 | Effects.rgb(s.get.get()) : 0xFFE3E6F5);
            Glass.rim(ctx, bx + f * bw - 6, y + 6.5f, 12, 12, 6, 0xFFFFFFFF, 0xC0FFFFFF);
        } else if (row instanceof Input in) {
            boolean active = typing == in;
            Glass.fill(ctx, x + w - 176, y + 4, 170, 17, 7, active ? Hud.argb(0.45f, rgb) : 0xFF262A3A,
                    active ? Hud.argb(0.3f, rgb) : 0xFF222534);
            // podkreślnik jako kursor podczas pisania
            Ui.draw(ctx, in.get.get() + (active ? "_" : " "), x + w - 168, y + 8, 0xFFFFFFFF);
        } else if (row instanceof Cycle cy) {
            String value = "‹  " + Lang.tr(cy.values[Math.floorMod(cy.get.getAsInt(), cy.values.length)]) + "  ›";
            int bw = Ui.width(value) + 16;
            Glass.fill(ctx, x + w - bw - 6, y + 4, bw, 17, 7, Hud.argb(0.45f, rgb), Hud.argb(0.3f, rgb));
            Ui.draw(ctx, value, x + w - bw + 2, y + 8, 0xFFFFFFFF);
        }
    }

    private static void small(DrawContext ctx, String text, int x, int y, int color) {
        ctx.getMatrices().push();
        ctx.getMatrices().translate(x, y, 0);
        ctx.getMatrices().scale(0.8f, 0.8f, 1f);
        Ui.draw(ctx, text, 0, 0, color);
        ctx.getMatrices().pop();
    }

    private static void icon(DrawContext ctx, int index, int x, int y, int color) {
        ctx.drawTexture(RenderLayer::getGuiTextured, ICONS, x, y, index * 48, 0, 12, 12, 48, 48, 432, 48, color);
    }

    private static String fit(String text, int max) {
        text = Lang.tr(text);
        if (Ui.width(text) <= max) return text;
        while (!text.isEmpty() && Ui.width(text + "…") > max) text = text.substring(0, text.length() - 1);
        return text + "…";
    }

    private static int tabY(int i) {
        return i < 5 ? 72 + i * 30 : 72 + i * 30 + 24;
    }

    private static int cardWidth() {
        return (W - SIDE - 32) / 2;
    }

    private static int cardX(int i) {
        return SIDE + 12 + (i % 2) * (cardWidth() + 8);
    }

    private static int cardY(int i) {
        return HEAD + 10 + (i / 2) * CARD;
    }

    private static int barWidth() {
        return 150;
    }

    private static int barX() {
        return W - 12 - barWidth() - 14;
    }

    private float maxScroll() {
        int content = opened == null ? (modules.size() + 1) / 2 * CARD : (rows.size() + 1) * ROW;
        return Math.max(0, content + 16 - (H - HEAD));
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    // ---------- obsługa wejścia ----------

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double mx = (mouseX - left) / scale, my = (mouseY - top) / scale;
        for (int i = 0; i < TABS.length; i++) {
            if (inside(mx, my, 8, tabY(i), SIDE - 16, 26)) {
                select(i);
                return true;
            }
        }
        if (inside(mx, my, W - 36, 10, 26, 26)) {
            search = search == null ? "" : null;
            opened = null;
            scroll = scrollShown = 0;
            refresh();
            return true;
        }
        if (my <= HEAD || my >= H - 6 || mx <= SIDE) return false;
        double cy = my + scrollShown;
        typing = null;

        if (opened == null) {
            for (int i = 0; i < modules.size(); i++) {
                if (!inside(mx, cy, cardX(i), cardY(i), cardWidth(), CARD - 6)) continue;
                Module m = modules.get(i);
                boolean dots = m.settings != null && mx > cardX(i) + cardWidth() - 30;
                if (m.click != null) {
                    m.click.run();
                } else if (m.settings != null && (button == 1 || dots || m.on == null)) {
                    opened = m;
                    scroll = scrollShown = 0;
                    refresh();
                } else if (m.on != null) {
                    m.set.accept(!m.on.getAsBoolean());
                }
                return true;
            }
            return false;
        }

        if (inside(mx, cy, SIDE + 12, HEAD + 10 + rows.size() * ROW, 74, ROW - 5)) {
            opened = null;
            scroll = scrollShown = 0;
            refresh();
            return true;
        }
        for (int i = 0; i < rows.size(); i++) {
            if (!inside(mx, cy, SIDE + 12, HEAD + 10 + i * ROW, W - SIDE - 24, ROW - 5)) continue;
            Row row = rows.get(i);
            if (row instanceof Toggle t) {
                t.set.accept(!t.get.getAsBoolean());
            } else if (row instanceof Slider s) {
                dragging = s;
                drag(mx);
            } else if (row instanceof Input in) {
                typing = in;
            } else if (row instanceof Cycle c) {
                c.set.accept(Math.floorMod(c.get.getAsInt() + (button == 1 ? -1 : 1), c.values.length));
            }
            return true;
        }
        return false;
    }

    private void drag(double mx) {
        float f = (float) Math.max(0, Math.min(1, (mx - barX()) / barWidth()));
        dragging.set.accept(dragging.min + f * (dragging.max - dragging.min));
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        if (dragging == null) return false;
        drag((mouseX - left) / scale);
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        dragging = null;
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        scroll = (float) Math.max(0, Math.min(maxScroll(), scroll - vertical * 30));
        return true;
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (typing != null) {
            String value = typing.get.get();
            if (value.length() < 16 && chr >= ' ' && chr != 167) typing.set.accept(value + chr);
            return true;
        }
        if (search == null || search.length() >= 24) return false;
        search += chr;
        opened = null;
        scroll = scrollShown = 0;
        refresh();
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (typing != null) {
            String value = typing.get.get();
            if (keyCode == 259 && !value.isEmpty()) typing.set.accept(value.substring(0, value.length() - 1));
            if (keyCode == 257 || keyCode == 256) typing = null; // Enter lub Esc kończy pisanie
            return true;
        }
        if (keyCode == 259 && search != null && !search.isEmpty()) { // Backspace
            search = search.substring(0, search.length() - 1);
            opened = null;
            refresh();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void removed() {
        Config.save();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
