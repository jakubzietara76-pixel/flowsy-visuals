package dev.flowsy.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.math.MatrixStack;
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

    public static void render(DrawContext ctx, RenderTickCounter counter) {
        Config c = Config.get();
        MinecraftClient client = MinecraftClient.getInstance();
        if (!c.enabled || client.options.hudHidden) return;

        TextRenderer font = client.textRenderer;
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
            ctx.drawTextWithShadow(font, d.text(), cx + 14 + d.offset(), cy - 6 - Math.round(easeOut(t) * 22), color);
        }

        // napis CRITICAL
        p = progress(now, critAt, 600);
        if (p < 1f) {
            float scale = 1f + (1f - easeOut(Math.min(1f, p * 3))) * 0.8f;
            m.push();
            m.translate(cx, cy + 22, 0);
            m.scale(scale, scale, 1f);
            ctx.drawCenteredTextWithShadow(font, "✦ CRITICAL ✦", 0, 0,
                    argb(Math.max(0.05f, 1 - p * p), Effects.rgb(c.critHue)));
            m.pop();
        }

        // baner eliminacji
        p = progress(now, killAt, 1800);
        if (p < 1f) {
            float in = easeOut(Math.min(1f, p * 6));
            float alpha = p < 0.75f ? 1f : (1f - p) * 4f;
            int y = Math.round(h * 0.2f - (1 - in) * 20);
            int half = Math.round(Math.max(70, font.getWidth(victim) / 2 + 20) * in);
            int accent = Effects.rgb(c.hitHue);
            ctx.fill(cx - half, y, cx + half, y + 30, argb(alpha * 0.75f, 0x0D0F17));
            ctx.fill(cx - half, y + 29, cx + half, y + 30, argb(alpha, accent));
            if (alpha > 0.05f) {
                ctx.drawCenteredTextWithShadow(font, "ELIMINACJA", cx, y + 5, argb(alpha, accent));
                ctx.drawCenteredTextWithShadow(font, victim, cx, y + 17, argb(alpha, 0xFFFFFF));
            }
        }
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
