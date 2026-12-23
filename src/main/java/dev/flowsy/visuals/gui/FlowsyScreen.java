package dev.flowsy.visuals.gui;

import dev.flowsy.visuals.Config;
import dev.flowsy.visuals.Effects;
import dev.flowsy.visuals.Hud;
import dev.flowsy.visuals.ItemAnim;
import dev.flowsy.visuals.Packs;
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
    private static final String[] TABS = {"PvP", "Hit Effects", "Critical Effects", "Particles",
            "Item Visuals", "Animations", "Settings"};
    private static final int ROW = 24, SIDE = 112, HEAD = 40;
    private static int tab;

    private final List<Row> rows = new ArrayList<>();
    private Slider dragging;
    private float scroll, open, slide;
    private long lastFrame = System.currentTimeMillis();
    private int px, py, pw, ph;

    public FlowsyScreen() {
        super(Text.literal("FLOWSY VISUALS"));
    }

    // ---------- kontrolki ----------

    private abstract static class Row {
        final String label;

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
        scroll = 0;
        dragging = null;
        Config c = Config.get();
        switch (tab) {
            case 0 -> {
                toggle("Mod włączony", () -> c.enabled, v -> c.enabled = v);
                toggle("Tylko gracze", () -> c.playersOnly, v -> c.playersOnly = v);
                toggle("Dźwięk trafienia", () -> c.hitSound, v -> c.hitSound = v);
                toggle("Liczby obrażeń", () -> c.damageNumbers, v -> c.damageNumbers = v);
                toggle("Efekt eliminacji", () -> c.killEffect, v -> c.killEffect = v);
                toggle("Baner eliminacji", () -> c.killBanner, v -> c.killBanner = v);
                toggle("Dźwięk eliminacji", () -> c.killSound, v -> c.killSound = v);
            }
            case 1 -> {
                toggle("Znacznik trafienia", () -> c.hitMarker, v -> c.hitMarker = v);
                toggle("Puls mocnego ciosu", () -> c.strongPulse, v -> c.strongPulse = v);
                toggle("Odrzut broni", () -> c.itemKick, v -> c.itemKick = v);
                hue("Kolor", () -> c.hitHue, v -> c.hitHue = v);
                slider("Intensywność", 0f, 2f, () -> c.hitIntensity, v -> c.hitIntensity = v);
            }
            case 2 -> {
                toggle("Efekty krytyka", () -> c.critEffects, v -> c.critEffects = v);
                toggle("Cząsteczki krytyka", () -> c.critParticles, v -> c.critParticles = v);
                toggle("Napis CRITICAL", () -> c.critText, v -> c.critText = v);
                cycle("Styl", Effects.CRIT_NAMES, () -> c.critStyle, v -> c.critStyle = v);
                hue("Kolor", () -> c.critHue, v -> c.critHue = v);
            }
            case 3 -> {
                toggle("Cząsteczki przy trafieniu", () -> c.hitParticles, v -> c.hitParticles = v);
                cycle("Rodzaj", Effects.PARTICLE_NAMES, () -> c.particleType, v -> c.particleType = v);
                hue("Kolor pyłu", () -> c.particleHue, v -> c.particleHue = v);
                slider("Ilość", 0.1f, 3f, () -> c.particleAmount, v -> c.particleAmount = v);
                slider("Rozmiar pyłu", 0.3f, 2.5f, () -> c.particleSize, v -> c.particleSize = v);
            }
            case 4 -> {
                cycle("Tekstury", Packs.NAMES, Packs::current, Packs::select);
                toggle("Własne ułożenie", () -> c.itemTransform, v -> c.itemTransform = v);
                toggle("Tylko miecze", () -> c.swordsOnly, v -> c.swordsOnly = v);
                slider("Skala", 0.4f, 1.6f, () -> c.itemScale, v -> c.itemScale = v);
                slider("Poziomo", -0.4f, 0.4f, () -> c.itemX, v -> c.itemX = v);
                slider("Pionowo", -0.4f, 0.4f, () -> c.itemY, v -> c.itemY = v);
                slider("Głębokość", -0.4f, 0.4f, () -> c.itemZ, v -> c.itemZ = v);
                slider("Nachylenie", -45f, 45f, () -> c.itemTilt, v -> c.itemTilt = v);
            }
            case 5 -> {
                toggle("Animacja miecza", () -> c.swingAnim, v -> c.swingAnim = v);
                cycle("Styl", ItemAnim.SWING_NAMES, () -> c.swingStyle, v -> c.swingStyle = v);
                slider("Siła animacji", 0f, 2f, () -> c.swingStrength, v -> c.swingStrength = v);
                slider("Czas machnięcia", 0.7f, 2f, () -> c.swingSlowdown, v -> c.swingSlowdown = v);
                toggle("Kołysanie w dłoni", () -> c.holdSway, v -> c.holdSway = v);
                toggle("Płynne używanie", () -> c.smoothUse, v -> c.smoothUse = v);
            }
            default -> {
                toggle("Animacje menu", () -> c.menuAnimations, v -> c.menuAnimations = v);
                hue("Kolor menu", () -> c.uiHue, v -> c.uiHue = v);
                slider("Limit cząsteczek/tick", 20f, 400f, () -> (float) c.particleLimit,
                        v -> c.particleLimit = Math.round(v));
                rows.add(new Button("Przywróć domyślne", () -> {
                    Config.reset();
                    build();
                }));
            }
        }
    }

    // ---------- rysowanie ----------

    @Override
    protected void init() {
        pw = Math.min(430, width - 16);
        ph = Math.min(264, height - 16);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        build();
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0x99000000);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        Config c = Config.get();
        long now = System.currentTimeMillis();
        float dt = Math.min(100, now - lastFrame) / 1000f;
        lastFrame = now;
        float ease = c.menuAnimations ? 1f - (float) Math.exp(-14f * dt) : 1f;
        open += (1 - open) * ease;
        slide += (0 - slide) * ease;

        renderBackground(ctx, mouseX, mouseY, delta);
        int accent = 0xFF000000 | Effects.rgb(c.uiHue);
        int y = py + Math.round((1 - open) * 24);

        round(ctx, px, y, pw, ph, 0xF20D0F17);
        round(ctx, px, y, SIDE, ph, 0xFF121521);
        ctx.fill(px + SIDE, y + HEAD - 1, px + pw - 1, y + HEAD, 0xFF23273A);

        ctx.drawTexture(RenderLayer::getGuiTextured, LOGO, px + 8, y + 8, 0, 0, 24, 24, 24, 24);
        ctx.drawTextWithShadow(textRenderer, "FLOWSY", px + 37, y + 11, 0xFFFFFFFF);
        ctx.drawTextWithShadow(textRenderer, "VISUALS", px + 37, y + 22, accent);
        ctx.drawTextWithShadow(textRenderer, TABS[tab], px + SIDE + 12, y + 16, 0xFFFFFFFF);

        for (int i = 0; i < TABS.length; i++) {
            int ty = y + 46 + i * tabHeight();
            boolean hover = inside(mouseX, mouseY, px + 6, ty, SIDE - 12, tabHeight() - 3);
            if (i == tab || hover) {
                round(ctx, px + 6, ty, SIDE - 12, tabHeight() - 3, i == tab ? 0xFF222740 : 0xFF1A1E2F);
            }
            if (i == tab) ctx.fill(px + 6, ty + 3, px + 8, ty + tabHeight() - 6, accent);
            ctx.drawTextWithShadow(textRenderer, TABS[i], px + 14, ty + (tabHeight() - 11) / 2,
                    i == tab ? 0xFFFFFFFF : 0xFF9AA0B8);
        }

        ctx.enableScissor(px + SIDE, y + HEAD, px + pw, y + ph - 4);
        int x = px + SIDE + 8 + Math.round(slide);
        int w = pw - SIDE - 16;
        for (int i = 0; i < rows.size(); i++) {
            Row row = rows.get(i);
            int ry = y + HEAD + 6 + i * ROW - Math.round(scroll);
            boolean hover = inside(mouseX, mouseY, x, ry, w, ROW - 3);
            round(ctx, x, ry, w, ROW - 3, hover ? 0xFF1C2032 : 0xFF151826);
            ctx.drawTextWithShadow(textRenderer, row.label, x + 8, ry + 7, 0xFFE4E7F5);

            if (row instanceof Toggle t) {
                t.knob += ((t.get.getAsBoolean() ? 1 : 0) - t.knob) * ease;
                int sx = x + w - 34;
                round(ctx, sx, ry + 5, 26, 11, t.get.getAsBoolean() ? accent : 0xFF353A52);
                round(ctx, sx + 2 + Math.round(t.knob * 15), ry + 7, 7, 7, 0xFFFFFFFF);
            } else if (row instanceof Slider s) {
                int bx = barX(x, w), bw = barW(w);
                float f = (s.get.get() - s.min) / (s.max - s.min);
                f = Math.max(0, Math.min(1, f));
                if (s.hue) {
                    for (int k = 0; k < bw; k += 3) {
                        ctx.fill(bx + k, ry + 8, bx + Math.min(k + 3, bw), ry + 13,
                                0xFF000000 | Effects.rgb(k / (float) bw));
                    }
                } else {
                    ctx.fill(bx, ry + 9, bx + bw, ry + 12, 0xFF353A52);
                    ctx.fill(bx, ry + 9, bx + Math.round(f * bw), ry + 12, accent);
                    String value = s.max > 50 ? String.valueOf(Math.round(s.get.get()))
                            : String.format(Locale.ROOT, "%.2f", s.get.get());
                    ctx.drawTextWithShadow(textRenderer, value, bx - textRenderer.getWidth(value) - 6, ry + 7, 0xFF9AA0B8);
                }
                int hx = bx + Math.round(f * bw);
                ctx.fill(hx - 2, ry + 5, hx + 2, ry + 16, 0xFFFFFFFF);
            } else if (row instanceof Cycle cy) {
                String value = "‹ " + cy.values[Math.floorMod(cy.get.getAsInt(), cy.values.length)] + " ›";
                ctx.drawTextWithShadow(textRenderer, value, x + w - textRenderer.getWidth(value) - 8, ry + 7, accent);
            } else {
                ctx.fill(x + 8, ry + 17, x + 8 + textRenderer.getWidth(row.label), ry + 18, Hud.argb(0.8f, accent));
            }
        }
        ctx.disableScissor();
    }

    private void round(DrawContext ctx, int x, int y, int w, int h, int color) {
        ctx.fill(x + 1, y, x + w - 1, y + 1, color);
        ctx.fill(x, y + 1, x + w, y + h - 1, color);
        ctx.fill(x + 1, y + h - 1, x + w - 1, y + h, color);
    }

    private int tabHeight() {
        return Math.min(26, (ph - 50) / TABS.length);
    }

    private static int barW(int w) {
        return Math.min(100, w / 3);
    }

    private static int barX(int x, int w) {
        return x + w - barW(w) - 8;
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    // ---------- obsługa wejścia ----------

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        for (int i = 0; i < TABS.length; i++) {
            if (inside(mx, my, px + 6, py + 46 + i * tabHeight(), SIDE - 12, tabHeight() - 3)) {
                tab = i;
                slide = Config.get().menuAnimations ? 30 : 0;
                build();
                return true;
            }
        }
        if (!inside(mx, my, px + SIDE, py + HEAD, pw - SIDE, ph - HEAD - 4)) return false;

        int x = px + SIDE + 8, w = pw - SIDE - 16;
        for (int i = 0; i < rows.size(); i++) {
            if (!inside(mx, my, x, py + HEAD + 6 + i * ROW - Math.round(scroll), w, ROW - 3)) continue;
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
        int x = px + SIDE + 8, w = pw - SIDE - 16;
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
        float max = Math.max(0, rows.size() * ROW + 12 - (ph - HEAD - 4));
        scroll = (float) Math.max(0, Math.min(max, scroll - vertical * ROW));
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
