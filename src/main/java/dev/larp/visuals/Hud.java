package dev.larp.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;

/** Efekty ekranowe: znacznik trafienia, obrażenia, krytyk, puls i baner eliminacji. */
public final class Hud {
    private static long hitAt, pulseAt, critAt, killAt;
    private static boolean hitCrit, pulseCrit;
    private static String victim = "";
    private static final Deque<Damage> DAMAGE = new ArrayDeque<>();

    private record Damage(String text, boolean crit, long start, int offset) {}

    static void hit(boolean crit) {
        hitAt = System.currentTimeMillis();
        hitCrit = crit;
    }

    static void pulse(boolean crit) {
        pulseAt = System.currentTimeMillis();
        pulseCrit = crit;
    }

    static void crit() {
        critAt = System.currentTimeMillis();
    }

    static void kill(String name) {
        killAt = System.currentTimeMillis();
        victim = name;
    }

    static void damage(float amount, boolean crit) {
        if (DAMAGE.size() >= 6) DAMAGE.removeFirst();
        DAMAGE.addLast(new Damage(String.format(Locale.ROOT, "-%.1f", amount), crit,
                System.currentTimeMillis(), (int) (Math.random() * 20) - 10));
    }

    /** Stały podgląd baneru podczas ustawiania rozmiaru w menu. */
    public static boolean preview;

    public static void render(DrawContext ctx, RenderTickCounter counter) {
        Config c = Config.get();
        MinecraftClient client = MinecraftClient.getInstance();
        if (!c.enabled || client.options.hudHidden) return;

        MatrixStack m = ctx.getMatrices();
        long now = System.currentTimeMillis();
        int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();
        int cx = w / 2, cy = h / 2;
        float k = c.hitIntensity;

        // puls krawędzi ekranu przy mocnym uderzeniu
        float p = progress(now, pulseAt, 260);
        if (p < 1f) {
            int color = argb((1 - p) * 0.35f * Math.min(k, 2f), Effects.rgb(pulseCrit ? c.critHue : c.hitHue));
            int edge = (int) (h * 0.16f);
            ctx.fillGradient(0, 0, w, edge, color, color & 0xFFFFFF);
            ctx.fillGradient(0, h - edge, w, h, color & 0xFFFFFF, color);
        }

        // znacznik trafienia: cztery ramiona pod kątem 45 stopni
        p = progress(now, hitAt, 320);
        if (p < 1f && k > 0f) {
            int color = argb(1 - p * p, Effects.rgb(hitCrit ? c.critHue : c.hitHue));
            int gap = 3 + Math.round(easeOut(p) * 5 * k);
            int len = Math.round((hitCrit ? 7 : 5) * Math.max(0.5f, k));
            m.push();
            m.translate(cx, cy, 0);
            m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(45));
            ctx.fill(gap, -1, gap + len, 1, color);
            ctx.fill(-gap - len, -1, -gap, 1, color);
            ctx.fill(-1, gap, 1, gap + len, color);
            ctx.fill(-1, -gap - len, 1, -gap, color);
            m.pop();
        }

        // liczby obrażeń
        DAMAGE.removeIf(d -> now - d.start() > 800);
        for (Damage d : DAMAGE) {
            float t = progress(now, d.start(), 800);
            int color = argb(Math.max(0.05f, 1 - t * t), d.crit() ? Effects.rgb(c.critHue) : 0xFFFFFF);
            Ui.draw(ctx, d.text(), cx + 14 + d.offset(), cy - 6 - Math.round(easeOut(t) * 22), color);
        }

        // napis CRITICAL
        p = progress(now, critAt, 600);
        if (p < 1f) {
            float scale = 1f + (1f - easeOut(Math.min(1f, p * 3))) * 0.8f;
            m.push();
            m.translate(cx, cy + 22, 0);
            m.scale(scale, scale, 1f);
            Ui.centered(ctx, "✦ CRITICAL ✦", 0, 0,
                    argb(Math.max(0.05f, 1 - p * p), Effects.rgb(c.critHue)));
            m.pop();
        }

        // baner eliminacji: żniwiarz wyskakuje z tabliczką
        p = progress(now, killAt, 2600);
        if (preview && client.currentScreen == null) preview = false;
        if (preview) {
            victim = client.getSession().getUsername();
            reaper(ctx, w, h, 0.5f, now);
        } else if (p < 1f) {
            reaper(ctx, w, h, p, now);
        }
    }

    private static final Identifier REAPER = Identifier.of("larpvisuals", "reaper_sign.png");

    private static void reaper(DrawContext ctx, int w, int h, float p, long now) {
        Config c = Config.get();
        int size = Math.round(Math.min(128, h / 2) * c.bannerScale);
        float in = Math.min(1f, p / 0.18f);
        float back = 1f + 2.7f * (in - 1) * (in - 1) * (in - 1) + 1.7f * (in - 1) * (in - 1); // lekkie przestrzelenie
        float out = Math.max(0f, (p - 0.82f) / 0.18f);
        float alpha = 1f - out * out;
        int accent = Effects.rgb(c.hitHue);

        MatrixStack m = ctx.getMatrices();
        m.push();
        m.translate(w / 2f, h * 0.08f + size / 2f + (1 - back) * -h * 0.45f - out * out * 60, 0);
        m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees((float) Math.sin(now / 170.0) * 3.5f * (1 - out)));
        float scale = size / 128f * (0.6f + 0.4f * back);
        m.scale(scale, scale, 1f);
        ctx.drawTexture(RenderLayer::getGuiTextured, REAPER, -64, -64, 0, 0, 128, 128, 256, 256, 256, 256,
                argb(alpha, 0xFFFFFF));
        if (alpha > 0.1f) {
            Ui.centered(ctx, "ELIMINACJA", 0, 9, argb(alpha, accent));
            float fit = Math.min(1.35f, 100f / Math.max(1, Ui.width(victim)));
            m.translate(0, 26, 0);
            m.scale(fit, fit, 1f);
            Ui.centered(ctx, victim, 0, -4, argb(alpha, 0xFFFFFF));
        }
        m.pop();
    }

    private static float progress(long now, long start, int duration) {
        return Math.min(1f, (now - start) / (float) duration);
    }

    private static float easeOut(float t) {
        float u = 1f - t;
        return 1f - u * u * u;
    }

    public static int argb(float alpha, int rgb) {
        int a = Math.round(Math.max(0f, Math.min(1f, alpha)) * 255);
        return (a << 24) | (rgb & 0xFFFFFF);
    }
}
