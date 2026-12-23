package dev.flowsy.visuals.gui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;

/** Gładkie zaokrąglone kształty w stylu "liquid glass", rysowane w prawdziwych pikselach. */
public final class Glass {

    /** Zaokrąglony prostokąt z pionowym gradientem. */
    public static void fill(DrawContext ctx, float x, float y, float w, float h, float radius, int top, int bottom) {
        float s = (float) MinecraftClient.getInstance().getWindow().getScaleFactor();
        int px = Math.round(x * s), py = Math.round(y * s), pw = Math.round(w * s), ph = Math.round(h * s);
        if (pw <= 0 || ph <= 0) return;
        int r = Math.min(Math.round(radius * s), Math.min(pw, ph) / 2);

        MatrixStack m = ctx.getMatrices();
        m.push();
        m.scale(1f / s, 1f / s, 1f);
        for (int i = 0; i < r; i++) {
            float inset = inset(r, i);
            int whole = (int) Math.ceil(inset);
            float edge = whole - inset; // wygładzanie krawędzi
            for (int row : new int[]{i, ph - 1 - i}) {
                int color = mix(top, bottom, row / (float) ph);
                ctx.fill(px + whole, py + row, px + pw - whole, py + row + 1, color);
                if (whole > 0 && edge > 0.05f) {
                    int soft = alpha(color, edge);
                    ctx.fill(px + whole - 1, py + row, px + whole, py + row + 1, soft);
                    ctx.fill(px + pw - whole, py + row, px + pw - whole + 1, py + row + 1, soft);
                }
            }
        }
        if (ph > 2 * r) {
            ctx.fillGradient(px, py + r, px + pw, py + ph - r,
                    mix(top, bottom, r / (float) ph), mix(top, bottom, (ph - r) / (float) ph));
        }
        m.pop();
    }

    /** Cienka świetlista ramka: jaśniejsza u góry. */
    public static void rim(DrawContext ctx, float x, float y, float w, float h, float radius, int top, int bottom) {
        float s = (float) MinecraftClient.getInstance().getWindow().getScaleFactor();
        int px = Math.round(x * s), py = Math.round(y * s), pw = Math.round(w * s), ph = Math.round(h * s);
        if (pw <= 2 || ph <= 2) return;
        int r = Math.min(Math.round(radius * s), Math.min(pw, ph) / 2);

        MatrixStack m = ctx.getMatrices();
        m.push();
        m.scale(1f / s, 1f / s, 1f);
        for (int row = 0; row < ph; row++) {
            int i = Math.min(row, ph - 1 - row);
            int color = mix(top, bottom, row / (float) ph);
            int left = i < r ? (int) Math.ceil(inset(r, i)) : 0;
            if (row == 0 || row == ph - 1) {
                ctx.fill(px + left, py + row, px + pw - left, py + row + 1, color);
                continue;
            }
            int next = i + 1 < r ? (int) Math.ceil(inset(r, i + 1)) : 0;
            int previous = i - 1 < r && i > 0 ? (int) Math.ceil(inset(r, i - 1)) : left;
            int width = Math.max(1, Math.max(previous - left, left - next));
            ctx.fill(px + left, py + row, px + left + width, py + row + 1, color);
            ctx.fill(px + pw - left - width, py + row, px + pw - left, py + row + 1, color);
        }
        m.pop();
    }

    /** Szklana płytka: przyciemnienie, barwa, połysk i ramka. */
    public static void panel(DrawContext ctx, float x, float y, float w, float h, float radius, int tint, float hover) {
        fill(ctx, x, y + 1.5f, w, h, radius, 0x22000000, 0x38000000); // cień
        fill(ctx, x, y, w, h, radius, tint, alpha(tint, 0.75f));
        fill(ctx, x + 1, y + 0.5f, w - 2, h * 0.45f, Math.max(1, radius - 1),
                white(0.13f + 0.10f * hover), white(0.01f));
        rim(ctx, x, y, w, h, radius, white(0.42f + 0.30f * hover), white(0.10f + 0.12f * hover));
    }

    static int white(float a) {
        return (Math.round(Math.max(0, Math.min(1, a)) * 255) << 24) | 0xFFFFFF;
    }

    private static float inset(int r, int row) {
        float dy = r - row - 0.5f;
        return r - (float) Math.sqrt(Math.max(0, r * r - dy * dy));
    }

    private static int alpha(int color, float factor) {
        return (Math.round((color >>> 24) * factor) << 24) | (color & 0xFFFFFF);
    }

    private static int mix(int a, int b, float t) {
        int out = 0;
        for (int shift = 0; shift <= 24; shift += 8) {
            int ca = (a >>> shift) & 255, cb = (b >>> shift) & 255;
            out |= Math.round(ca + (cb - ca) * t) << shift;
        }
        return out;
    }
}
