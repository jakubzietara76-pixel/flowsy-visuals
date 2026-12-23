package dev.flowsy.visuals.gui;

import dev.flowsy.visuals.Config;
import dev.flowsy.visuals.Effects;
import dev.flowsy.visuals.Hud;
import dev.flowsy.visuals.ItemAnim;
import dev.flowsy.visuals.Packs;
import dev.flowsy.visuals.Ui;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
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

public final class FlowsyScreen extends Screen {
    private static final Identifier LOGO = Identifier.of("flowsyvisuals", "icon.png");
    public static final String[] TABS = {"PvP", "Podświetlenie", "Krytyki", "Target", "Świat",
            "Kosmetyki", "Przedmioty", "Animacje", "Ustawienia", "Blok", "Widgety"};
    private static final int ROW = 25, SIDE = 112, HEAD = 40;
    private static int tab;

    private final List<Row> rows = new ArrayList<>();
    private final float[] tabHover = new float[TABS.length];
    private Slider dragging;
    private float scroll, scrollShown, open, slide, marker = -1;
    private long lastFrame = System.currentTimeMillis();
    private int px, py, pw, ph;

    public FlowsyScreen() {
        super(Text.literal("FLOWSY VISUALS"));
    }

    // ---------- kontrolki ----------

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
        float knob;

        Toggle(String label, BooleanSupplier get, Consumer<Boolean> set) {
            super(label);
            this.get = get;
            this.set = set;
            this.knob = get.getAsBoolean() ? 1 : 0;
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

    private static final class Button extends Row {
        final Runnable action;

        Button(String label, Runnable action) {
            super(label);
            this.action = action;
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

    private void build() {
        rows.clear();
        scroll = scrollShown = 0;
        dragging = null;
        Config c = Config.get();
        switch (tab) {
            case 0 -> {
                toggle("Mod włączony", () -> c.enabled, v -> c.enabled = v);
                toggle("Tylko gracze", () -> c.playersOnly, v -> c.playersOnly = v);
                toggle("Dźwięk trafienia", () -> c.hitSound, v -> c.hitSound = v);
                toggle("Znacznik trafienia", () -> c.hitMarker, v -> c.hitMarker = v);
                toggle("Puls mocnego ciosu", () -> c.strongPulse, v -> c.strongPulse = v);
                toggle("Odrzut broni", () -> c.itemKick, v -> c.itemKick = v);
                slider("Intensywność", 0f, 2f, () -> c.hitIntensity, v -> c.hitIntensity = v);
                toggle("Liczby obrażeń", () -> c.damageNumbers, v -> c.damageNumbers = v);
                toggle("Efekt eliminacji", () -> c.killEffect, v -> c.killEffect = v);
                toggle("Baner eliminacji", () -> c.killBanner, v -> c.killBanner = v);
                toggle("Dźwięk eliminacji", () -> c.killSound, v -> c.killSound = v);
            }
            case 1 -> {
                toggle("Podświetlaj trafionych", () -> c.highlight, v -> c.highlight = v);
                toggle("Kolorowa postać", () -> c.highlightFill, v -> c.highlightFill = v);
                toggle("Świecący obrys", () -> c.highlightOutline, v -> c.highlightOutline = v);
                hue("Kolor", () -> c.hitHue, v -> c.hitHue = v);
                slider("Siła koloru", 0.1f, 1f, () -> c.highlightStrength, v -> c.highlightStrength = v);
                slider("Czas (s)", 0.1f, 2f, () -> c.highlightTime, v -> c.highlightTime = v);
            }
            case 2 -> {
                toggle("Efekty krytyka", () -> c.critEffects, v -> c.critEffects = v);
                cycle("Styl", Effects.CRIT_NAMES, () -> c.critStyle, v -> c.critStyle = v);
                hue("Kolor", () -> c.critHue, v -> c.critHue = v);
                slider("Ilość", 0.2f, 3f, () -> c.critAmount, v -> c.critAmount = v);
                slider("Rozmiar", 0.4f, 2.5f, () -> c.critSize, v -> c.critSize = v);
                toggle("Napis CRITICAL", () -> c.critText, v -> c.critText = v);
            }
            case 3 -> {
                toggle("Kwadrat na celu", () -> c.target, v -> c.target = v);
                hue("Kolor", () -> c.targetHue, v -> c.targetHue = v);
                slider("Rozmiar", 0.2f, 1.5f, () -> c.targetSize, v -> c.targetSize = v);
                slider("Obrót (°/s)", -720f, 720f, () -> c.targetSpeed, v -> c.targetSpeed = v);
                slider("Zasięg (bloki)", 3f, 32f, () -> c.targetRange, v -> c.targetRange = v);
            }
            case 4 -> {
                toggle("Własne niebo", () -> c.customSky, v -> c.customSky = v);
                hue("Kolor nieba", () -> c.skyHue, v -> c.skyHue = v);
                slider("Nasycenie nieba", 0f, 1f, () -> c.skySat, v -> c.skySat = v);
                slider("Jasność nieba", 0f, 1f, () -> c.skyVal, v -> c.skyVal = v);
                toggle("Własna mgła", () -> c.customFog, v -> c.customFog = v);
                hue("Kolor mgły", () -> c.fogHue, v -> c.fogHue = v);
                slider("Nasycenie mgły", 0f, 1f, () -> c.fogSat, v -> c.fogSat = v);
                slider("Jasność mgły", 0f, 1f, () -> c.fogVal, v -> c.fogVal = v);
                toggle("Gęsta mgła", () -> c.mist, v -> c.mist = v);
                slider("Widoczność we mgle", 0.2f, 1f, () -> c.mistDistance, v -> c.mistDistance = v);
                toggle("Burzowe niebo", () -> c.storm, v -> c.storm = v);
                hue("Kolor burzy", () -> c.stormHue, v -> c.stormHue = v);
                slider("Krycie chmur", 0.2f, 1f, () -> c.stormAlpha, v -> c.stormAlpha = v);
                slider("Prędkość chmur", 0f, 2.5f, () -> c.stormSpeed, v -> c.stormSpeed = v);
                toggle("Zmienne kolory", () -> c.colorCycle, v -> c.colorCycle = v);
                slider("Tempo zmian", 0.01f, 0.5f, () -> c.cycleSpeed, v -> c.cycleSpeed = v);
            }
            case 5 -> {
                toggle("Jump circles", () -> c.jumpCircles, v -> c.jumpCircles = v);
                toggle("Kręgi innych graczy", () -> c.jumpCirclesOthers, v -> c.jumpCirclesOthers = v);
                hue("Kolor kręgów", () -> c.circleHue, v -> c.circleHue = v);
                slider("Promień kręgu", 0.4f, 3f, () -> c.circleSize, v -> c.circleSize = v);
                slider("Czas kręgu (s)", 0.3f, 2f, () -> c.circleTime, v -> c.circleTime = v);
                toggle("China hat (widok F5)", () -> c.chinaHat, v -> c.chinaHat = v);
                toggle("Kapelusze innych", () -> c.chinaHatOthers, v -> c.chinaHatOthers = v);
                hue("Kolor kapelusza", () -> c.hatHue, v -> c.hatHue = v);
                slider("Szerokość", 0.3f, 1.2f, () -> c.hatRadius, v -> c.hatRadius = v);
                slider("Wysokość", 0.1f, 0.8f, () -> c.hatHeight, v -> c.hatHeight = v);
                slider("Krycie", 0.1f, 1f, () -> c.hatAlpha, v -> c.hatAlpha = v);
            }
            case 6 -> {
                cycle("Tekstury", Packs.NAMES, Packs::current, Packs::select);
                toggle("Świecący przedmiot", () -> c.itemGlow, v -> c.itemGlow = v);
                hue("Kolor poświaty", () -> c.itemHue, v -> c.itemHue = v);
                slider("Siła poświaty", 0f, 1f, () -> c.itemGlowStrength, v -> c.itemGlowStrength = v);
                slider("Krycie przedmiotu", 0.15f, 1f, () -> c.itemAlpha, v -> c.itemAlpha = v);
                toggle("Tęczowa poświata", () -> c.itemRainbow, v -> c.itemRainbow = v);
                toggle("Własne ułożenie", () -> c.itemTransform, v -> c.itemTransform = v);
                toggle("Tylko miecze", () -> c.swordsOnly, v -> c.swordsOnly = v);
                slider("Skala", 0.4f, 1.6f, () -> c.itemScale, v -> c.itemScale = v);
                slider("Poziomo", -0.4f, 0.4f, () -> c.itemX, v -> c.itemX = v);
                slider("Pionowo", -0.4f, 0.4f, () -> c.itemY, v -> c.itemY = v);
                slider("Głębokość", -0.4f, 0.4f, () -> c.itemZ, v -> c.itemZ = v);
                slider("Nachylenie", -45f, 45f, () -> c.itemTilt, v -> c.itemTilt = v);
            }
            case 7 -> {
                toggle("Animacja miecza", () -> c.swingAnim, v -> c.swingAnim = v);
                cycle("Styl", ItemAnim.SWING_NAMES, () -> c.swingStyle, v -> c.swingStyle = v);
                slider("Siła animacji", 0f, 2f, () -> c.swingStrength, v -> c.swingStrength = v);
                slider("Czas machnięcia", 0.7f, 2f, () -> c.swingSlowdown, v -> c.swingSlowdown = v);
                toggle("Kołysanie w dłoni", () -> c.holdSway, v -> c.holdSway = v);
                toggle("Płynne używanie", () -> c.smoothUse, v -> c.smoothUse = v);
            }
            case 9 -> {
                toggle("Podświetlaj blok", () -> c.blockOverlay, v -> c.blockOverlay = v);
                hue("Kolor", () -> c.blockHue, v -> c.blockHue = v);
                slider("Krycie wypełnienia", 0f, 0.8f, () -> c.blockAlpha, v -> c.blockAlpha = v);
                slider("Grubość krawędzi", 0.002f, 0.03f, () -> c.blockLine, v -> c.blockLine = v);
                toggle("Płynne przesuwanie", () -> c.blockSmooth, v -> c.blockSmooth = v);
                toggle("Tęczowy kolor", () -> c.blockRainbow, v -> c.blockRainbow = v);
            }
            case 10 -> {
                rows.add(new Button("Przesuń widgety", () -> client.setScreen(new HudEditScreen())));
                toggle("Pasek górny", () -> c.wBar, v -> c.wBar = v);
                toggle("Ekwipunek", () -> c.wInventory, v -> c.wInventory = v);
                toggle("Zbroja i ręce", () -> c.wArmor, v -> c.wArmor = v);
                toggle("Mikstury", () -> c.wPotions, v -> c.wPotions = v);
                toggle("Cel (życie)", () -> c.wTarget, v -> c.wTarget = v);
                toggle("Pozycja i ping", () -> c.wInfo, v -> c.wInfo = v);
                toggle("Klawisze i CPS", () -> c.wKeystrokes, v -> c.wKeystrokes = v);
                toggle("Skróty", () -> c.wHotkeys, v -> c.wHotkeys = v);
                slider("Krycie tła", 0.1f, 0.9f, () -> c.widgetAlpha, v -> c.widgetAlpha = v);
            }
            default -> {
                toggle("Animacje menu", () -> c.menuAnimations, v -> c.menuAnimations = v);
                toggle("Rozmycie tła", () -> c.menuBlur, v -> c.menuBlur = v);
                hue("Kolor menu", () -> c.uiHue, v -> c.uiHue = v);
                rows.add(new Button("Przywróć domyślne", () -> {
                    Config.reset();
                    build();
                }));
            }
        }
    }

    public void select(int index) {
        tab = index;
        slide = Config.get().menuAnimations ? 30 : 0;
        build();
    }

    // ---------- rysowanie ----------

    @Override
    protected void init() {
        pw = Math.min(450, width - 12);
        ph = Math.min(276, height - 12);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        build();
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
        scrollShown += (scroll - scrollShown) * ease;

        renderBackground(ctx, mouseX, mouseY, delta);
        int rgb = Effects.rgb(c.uiHue);
        int accent = 0xFF000000 | rgb;
        int y = py + Math.round((1 - open) * 24);

        // barwne "krople" światła za szkłem
        float t = (now % 60_000L) / 60_000f * 6.2832f;
        blob(ctx, px + pw * 0.75f + (float) Math.sin(t * 3) * 30, y + 20, 70, Effects.rgb(c.uiHue));
        blob(ctx, px + 40 + (float) Math.cos(t * 2) * 25, y + ph - 30, 60, Effects.rgb((c.uiHue + 0.2f) % 1f));

        Glass.panel(ctx, px, y, pw, ph, 14, 0x8C11131F, 0f);
        Glass.panel(ctx, px + 5, y + 5, SIDE - 8, ph - 10, 11, 0x40202640, 0f);

        ctx.drawTexture(RenderLayer::getGuiTextured, LOGO, px + 11, y + 11, 0, 0, 22, 22, 22, 22);
        Ui.draw(ctx, "FLOWSY", px + 38, y + 12, 0xFFFFFFFF);
        Ui.draw(ctx, "VISUALS", px + 38, y + 22, accent);
        Ui.draw(ctx, TABS[tab], px + SIDE + 12, y + 17, 0xFFFFFFFF);

        // zaznaczenie zakładki płynnie przesuwa się jak kropla
        float wanted = tab * tabHeight();
        marker = marker < 0 ? wanted : marker + (wanted - marker) * ease;
        Glass.panel(ctx, px + 10, y + 40 + marker, SIDE - 18, tabHeight() - 2, 8, 0x70000000 | rgb, 0.3f);
        for (int i = 0; i < TABS.length; i++) {
            int ty = y + 40 + i * tabHeight();
            boolean hover = inside(mouseX, mouseY, px + 10, ty, SIDE - 18, tabHeight() - 2);
            tabHover[i] += ((hover ? 1 : 0) - tabHover[i]) * ease;
            if (i != tab && tabHover[i] > 0.02f) {
                Glass.fill(ctx, px + 10, ty, SIDE - 18, tabHeight() - 2, 8,
                        Glass.white(0.10f * tabHover[i]), Glass.white(0.05f * tabHover[i]));
            }
            Ui.draw(ctx, TABS[i], px + 17 + Math.round(tabHover[i] * 2), ty + (tabHeight() - 11) / 2,
                    i == tab ? 0xFFFFFFFF : 0xFFC3C8DC);
        }

        ctx.enableScissor(px + SIDE, y + HEAD - 4, px + pw - 2, y + ph - 6);
        int x = px + SIDE + 6 + Math.round(slide);
        int w = pw - SIDE - 14;
        for (int i = 0; i < rows.size(); i++) {
            Row row = rows.get(i);
            int ry = y + HEAD + i * ROW - Math.round(scrollShown);
            if (ry > y + ph || ry + ROW < y + HEAD - 4) continue;
            boolean hover = inside(mouseX, mouseY, x, ry, w, ROW - 3);
            row.hover += ((hover ? 1 : 0) - row.hover) * ease;
            Glass.panel(ctx, x, ry, w, ROW - 3, 9, 0x38303858, row.hover);
            if (!(row instanceof Button)) Ui.draw(ctx, row.label, x + 9, ry + 6, 0xFFEDEFFA);

            if (row instanceof Toggle toggle) {
                toggle.knob += ((toggle.get.getAsBoolean() ? 1 : 0) - toggle.knob) * ease;
                int sx = x + w - 36;
                Glass.panel(ctx, sx, ry + 5, 28, 12, 6, toggle.get.getAsBoolean() ? 0xD0000000 | rgb : 0x80454C66, 0f);
                float kx = sx + 1.5f + toggle.knob * 14;
                float stretch = (float) Math.sin(toggle.knob * Math.PI) * 4; // efekt płynnej kropli
                Glass.fill(ctx, kx - stretch / 2, ry + 6.5f, 11 + stretch, 9, 4.5f, 0xFFFFFFFF, 0xFFDDE2F5);
            } else if (row instanceof Slider s) {
                int bx = barX(x, w), bw = barW(w);
                float f = Math.max(0, Math.min(1, (s.get.get() - s.min) / (s.max - s.min)));
                if (s.hue) {
                    for (int k = 0; k < bw; k += 2) {
                        ctx.fill(bx + k, ry + 9, bx + Math.min(k + 2, bw), ry + 13,
                                0xFF000000 | Effects.rgb(k / (float) bw));
                    }
                } else {
                    Glass.fill(ctx, bx, ry + 9, bw, 4, 2, 0x90404662, 0x90404662);
                    Glass.fill(ctx, bx, ry + 9, Math.max(4, f * bw), 4, 2, accent, accent);
                    String value = s.max < 0.1f ? String.format(Locale.ROOT, "%.3f", s.get.get()) : s.max > 2.5f ? String.valueOf(Math.round(s.get.get()))
                            : String.format(Locale.ROOT, "%.2f", s.get.get());
                    Ui.draw(ctx, value, bx - Ui.width(value) - 8, ry + 6, 0xFFB7BDD4);
                }
                Glass.panel(ctx, bx + f * bw - 5, ry + 5, 10, 12, 5,
                        s.hue ? 0xFF000000 | Effects.rgb(s.get.get()) : 0xF0E8ECFA, row.hover);
            } else if (row instanceof Cycle cy) {
                String value = "‹  " + cy.values[Math.floorMod(cy.get.getAsInt(), cy.values.length)] + "  ›";
                int bw = Ui.width(value) + 14;
                Glass.panel(ctx, x + w - bw - 4, ry + 3, bw, 16, 8, 0x60000000 | rgb, row.hover);
                Ui.draw(ctx, value, x + w - bw + 3, ry + 6, 0xFFFFFFFF);
            } else {
                Glass.panel(ctx, x, ry, w, ROW - 3, 9, 0x80000000 | rgb, row.hover);
                Ui.centered(ctx, row.label, x + w / 2, ry + 6, 0xFFFFFFFF);
            }
        }
        ctx.disableScissor();

        float max = maxScroll();
        if (max > 0) {
            float track = ph - HEAD - 10;
            float size = Math.max(20, track * track / (track + max));
            Glass.fill(ctx, px + pw - 6, y + HEAD + (track - size) * scrollShown / max, 2.5f, size, 1.2f,
                    Hud.argb(0.7f, rgb), Hud.argb(0.7f, rgb));
        }
    }

    private void blob(DrawContext ctx, float x, float y, float radius, int rgb) {
        for (int i = 4; i >= 1; i--) {
            float r = radius * i / 4f;
            Glass.fill(ctx, x - r, y - r, r * 2, r * 2, r, Hud.argb(0.07f, rgb), Hud.argb(0.07f, rgb));
        }
    }

    private int tabHeight() {
        return Math.min(25, (ph - 46) / TABS.length);
    }

    private float maxScroll() {
        return Math.max(0, rows.size() * ROW - (ph - HEAD - 8));
    }

    private static int barW(int w) {
        return Math.min(104, w / 3);
    }

    private static int barX(int x, int w) {
        return x + w - barW(w) - 10;
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    // ---------- obsługa wejścia ----------

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        for (int i = 0; i < TABS.length; i++) {
            if (inside(mx, my, px + 10, py + 40 + i * tabHeight(), SIDE - 18, tabHeight() - 2)) {
                select(i);
                return true;
            }
        }
        if (!inside(mx, my, px + SIDE, py + HEAD - 4, pw - SIDE, ph - HEAD - 2)) return false;

        int x = px + SIDE + 6, w = pw - SIDE - 14;
        for (int i = 0; i < rows.size(); i++) {
            if (!inside(mx, my, x, py + HEAD + i * ROW - Math.round(scrollShown), w, ROW - 3)) continue;
            Row row = rows.get(i);
            if (row instanceof Toggle t) {
                t.set.accept(!t.get.getAsBoolean());
            } else if (row instanceof Slider s) {
                dragging = s;
                drag(mx);
            } else if (row instanceof Cycle cy) {
                int step = button == 1 ? -1 : 1; // PPM cofa
                cy.set.accept(Math.floorMod(cy.get.getAsInt() + step, cy.values.length));
            } else if (row instanceof Button b) {
                b.action.run();
            }
            return true;
        }
        return false;
    }

    private void drag(double mx) {
        int x = px + SIDE + 6, w = pw - SIDE - 14;
        float f = (float) Math.max(0, Math.min(1, (mx - barX(x, w)) / barW(w)));
        dragging.set.accept(dragging.min + f * (dragging.max - dragging.min));
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragging == null) return false;
        drag(mx);
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        dragging = null;
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        scroll = (float) Math.max(0, Math.min(maxScroll(), scroll - vertical * ROW));
        return true;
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
