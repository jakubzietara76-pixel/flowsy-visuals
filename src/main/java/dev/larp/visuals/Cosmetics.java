package dev.larp.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

/** Skrzydła i czapki, rysowane z płaskich ścianek przy modelu gracza. */
final class Cosmetics {
    private static final int HATS = 6;

    static void render(MatrixStack m, VertexConsumer out, PlayerEntity p, float delta, Vec3d cam, long now) {
        Config c = Config.get();
        if (!c.wings && !c.hat) return;
        if (p.isInvisible() || p.isSpectator() || p.isSleeping() || p.isGliding() || p.isInSwimmingPose()) return;
        Vec3d feet = p.getLerpedPos(delta).subtract(cam);
        boolean sneaking = p.isInSneakingPose();

        if (c.wings) {
            float body = MathHelper.lerpAngleDegrees(delta, p.prevBodyYaw, p.bodyYaw);
            double moving = Math.hypot(p.getX() - p.prevX, p.getZ() - p.prevZ);
            float flap = (float) Math.sin((now % 1_000_000L) / (moving > 0.05 || !p.isOnGround() ? 110.0 : 480.0));
            m.push();
            m.translate(feet.x, feet.y + (sneaking ? 1.08 : 1.28), feet.z);
            m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-body));
            for (int side = -1; side <= 1; side += 2) {
                m.push();
                m.translate(side * 0.06, 0, sneaking ? -0.28 : -0.17);
                m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * (28f + flap * 20f)));
                m.scale(c.wingSize, c.wingSize, c.wingSize);
                Matrix4f mat = m.peek().getPositionMatrix();
                if (c.wingStyle == 1) demonWing(out, mat, side, c);
                else featherWing(out, mat, side, c, now);
                m.pop();
            }
            m.pop();
        }

        if (c.hat) {
            float head = MathHelper.lerpAngleDegrees(delta, p.prevHeadYaw, p.headYaw);
            m.push();
            m.translate(feet.x, feet.y + (sneaking ? 1.15 : 1.41), feet.z);
            m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-head));
            m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(p.getPitch(delta)));
            hat(out, m.peek().getPositionMatrix(), c, now);
            m.pop();
        }
    }

    // ---------- skrzydła ----------

    /** Punkt na "kości" skrzydła: u to odległość w bok, v wysokość. */
    private static float[] bone(float t) {
        float[][] points = {{0f, 0f}, {0.32f, 0.36f}, {0.74f, 0.52f}, {1.2f, 0.28f}};
        float scaled = Math.min(2.999f, t * 3f);
        int i = (int) scaled;
        float f = scaled - i;
        return new float[]{MathHelper.lerp(f, points[i][0], points[i + 1][0]),
                MathHelper.lerp(f, points[i][1], points[i + 1][1])};
    }

    private static void featherWing(VertexConsumer out, Matrix4f mat, int side, Config c, long now) {
        for (int layer = 0; layer < 3; layer++) {
            int count = layer == 0 ? 17 : layer == 1 ? 13 : 10;
            float length = layer == 0 ? 1f : layer == 1 ? 0.62f : 0.34f;
            for (int i = 0; i < count; i++) {
                float t = i / (float) (count - 1);
                float[] base = bone(t);
                double angle = Math.toRadians(-96 + 82 * t * t);
                float l = (0.38f + 0.5f * MathHelper.sin(t * 2.3f)) * length;
                float dx = (float) Math.cos(angle) * l, dy = (float) Math.sin(angle) * l;
                float width = 0.075f - layer * 0.012f;
                float nx = -(float) Math.sin(angle) * width, ny = (float) Math.cos(angle) * width;
                float z = -0.014f * layer - 0.0012f * i;
                float hue = c.wingStyle == 2 ? (t * 0.7f + (now % 5000L) / 5000f) % 1f : c.wingHue;
                float tipSaturation = c.wingStyle == 2 ? 0.75f : c.wingSaturation;
                int root = 0xF4000000 | Effects.color(hue, c.wingStyle == 2 ? 0.35f : 0f, 1f - 0.04f * (2 - layer));
                int tip = 0xD8000000 | Effects.color(hue, tipSaturation, layer == 0 ? 1f : 0.93f);
                v(out, mat, side, base[0] - nx, base[1] - ny, z, root);
                v(out, mat, side, base[0] + nx, base[1] + ny, z, root);
                v(out, mat, side, base[0] + dx * 0.8f + nx * 0.8f, base[1] + dy * 0.8f + ny * 0.8f, z, tip);
                v(out, mat, side, base[0] + dx * 0.8f - nx * 0.8f, base[1] + dy * 0.8f - ny * 0.8f, z, tip);
                v(out, mat, side, base[0] + dx * 0.8f - nx * 0.8f, base[1] + dy * 0.8f - ny * 0.8f, z, tip);
                v(out, mat, side, base[0] + dx * 0.8f + nx * 0.8f, base[1] + dy * 0.8f + ny * 0.8f, z, tip);
                v(out, mat, side, base[0] + dx, base[1] + dy, z, tip);
                v(out, mat, side, base[0] + dx, base[1] + dy, z, tip);
            }
        }
        spar(out, mat, side, -0.06f, 0xFFF6F6FF, 0.045f);
    }

    private static void demonWing(VertexConsumer out, Matrix4f mat, int side, Config c) {
        float[][] tips = {{0.05f, -0.45f}, {0.42f, -0.55f}, {0.86f, -0.38f}, {1.22f, -0.2f}, {1.34f, 0.3f}};
        int dark = 0xE6000000 | Effects.color(c.wingHue, c.wingSaturation, 0.22f);
        int edge = 0xE6000000 | Effects.color(c.wingHue, c.wingSaturation, 0.75f);
        for (int i = 0; i < tips.length - 1; i++) {
            float[] a = bone(i / 4f), b = bone((i + 1) / 4f);
            // wycięcie między "palcami"
            float mx = (tips[i][0] + tips[i + 1][0]) / 2f, my = (tips[i][1] + tips[i + 1][1]) / 2f + 0.14f;
            quad(out, mat, side, a, dark, tips[i], edge, new float[]{mx, my}, edge, b, dark);
            quad(out, mat, side, b, dark, new float[]{mx, my}, edge, tips[i + 1], edge, b, dark);
        }
        for (int i = 0; i < tips.length; i++) {
            float[] a = bone(i / 4f);
            line(out, mat, side, a[0], a[1], tips[i][0], tips[i][1], 0.018f, -0.012f, edge);
        }
        spar(out, mat, side, -0.02f, edge, 0.04f);
    }

    private static void spar(VertexConsumer out, Matrix4f mat, int side, float z, int color, float width) {
        for (int i = 0; i < 12; i++) {
            float[] a = bone(i / 12f), b = bone((i + 1) / 12f);
            line(out, mat, side, a[0], a[1], b[0], b[1], width * (1f - i / 16f), z, color);
        }
    }

    private static void line(VertexConsumer out, Matrix4f mat, int side, float x1, float y1, float x2, float y2,
                             float width, float z, int color) {
        float length = Math.max(0.001f, (float) Math.hypot(x2 - x1, y2 - y1));
        float nx = -(y2 - y1) / length * width, ny = (x2 - x1) / length * width;
        v(out, mat, side, x1 - nx, y1 - ny, z, color);
        v(out, mat, side, x1 + nx, y1 + ny, z, color);
        v(out, mat, side, x2 + nx, y2 + ny, z, color);
        v(out, mat, side, x2 - nx, y2 - ny, z, color);
    }

    private static void quad(VertexConsumer out, Matrix4f mat, int side, float[] a, int ca, float[] b, int cb,
                             float[] d, int cd, float[] e, int ce) {
        v(out, mat, side, a[0], a[1], 0, ca);
        v(out, mat, side, b[0], b[1], 0, cb);
        v(out, mat, side, d[0], d[1], 0, cd);
        v(out, mat, side, e[0], e[1], 0, ce);
    }

    private static void v(VertexConsumer out, Matrix4f mat, int side, float x, float y, float z, int color) {
        out.vertex(mat, side * x, y, z).color(color);
    }

    // ---------- czapki ----------

    private static void hat(VertexConsumer out, Matrix4f mat, Config c, long now) {
        int rgb = Effects.rgb(c.hatStyleHue);
        float top = 0.475f;
        switch (Math.floorMod(c.hatStyle, HATS)) {
            case 0 -> { // korona
                int gold = 0xFFF4C542;
                frustum(out, mat, 0, top - 0.04f, 0, 0.29f, 0, top + 0.07f, 0, 0.30f, gold);
                for (int i = 0; i < 8; i++) {
                    float a = MathHelper.TAU * i / 8;
                    float x = MathHelper.cos(a) * 0.29f, z = MathHelper.sin(a) * 0.29f;
                    frustum(out, mat, x, top + 0.06f, z, 0.05f, x, top + 0.19f, z, 0.002f, gold);
                    cube(out, mat, x * 1.04f, top + 0.015f, z * 1.04f, 0.028f, 0xFF000000 | rgb);
                }
            }
            case 1 -> { // aureola
                float y = top + 0.2f + MathHelper.sin((now % 100_000L) / 400f) * 0.025f;
                frustum(out, mat, 0, y, 0, 0.22f, 0, y, 0, 0.30f, 0xFF000000 | rgb);
                frustum(out, mat, 0, y, 0, 0.18f, 0, y, 0, 0.36f, 0x55000000 | rgb);
                frustum(out, mat, 0, y - 0.015f, 0, 0.26f, 0, y + 0.015f, 0, 0.26f, 0xFFFFF4C8);
            }
            case 2 -> { // czapka Mikołaja
                int red = 0xFFD22B33, white = 0xFFF7F7F7;
                frustum(out, mat, 0, top - 0.06f, 0, 0.32f, 0, top + 0.05f, 0, 0.32f, white);
                frustum(out, mat, 0, top + 0.04f, 0, 0.29f, 0.05f, top + 0.24f, -0.03f, 0.17f, red);
                frustum(out, mat, 0.05f, top + 0.24f, -0.03f, 0.17f, 0.2f, top + 0.32f, -0.08f, 0.08f, red);
                frustum(out, mat, 0.2f, top + 0.32f, -0.08f, 0.08f, 0.34f, top + 0.2f, -0.1f, 0.03f, red);
                cube(out, mat, 0.36f, top + 0.17f, -0.1f, 0.065f, white);
            }
            case 3 -> { // cylinder
                int black = 0xFF1A1A22;
                frustum(out, mat, 0, top, 0, 0.001f, 0, top, 0, 0.42f, black);
                frustum(out, mat, 0, top, 0, 0.25f, 0, top + 0.36f, 0, 0.27f, black);
                frustum(out, mat, 0, top + 0.36f, 0, 0.001f, 0, top + 0.36f, 0, 0.27f, 0xFF2A2A36);
                frustum(out, mat, 0, top + 0.02f, 0, 0.258f, 0, top + 0.1f, 0, 0.262f, 0xFF000000 | rgb);
            }
            case 4 -> { // rogi
                for (int s = -1; s <= 1; s += 2) {
                    frustum(out, mat, s * 0.17f, top - 0.05f, 0.05f, 0.08f, s * 0.29f, top + 0.12f, 0.05f, 0.055f, 0xFF000000 | rgb);
                    frustum(out, mat, s * 0.29f, top + 0.12f, 0.05f, 0.055f, s * 0.27f, top + 0.3f, 0.12f, 0.004f, 0xFF000000 | rgb);
                }
            }
            default -> { // uszy królika
                for (int s = -1; s <= 1; s += 2) {
                    frustum(out, mat, s * 0.11f, top - 0.02f, 0, 0.055f, s * 0.15f, top + 0.24f, -0.02f, 0.085f, 0xFFF4F4F8);
                    frustum(out, mat, s * 0.15f, top + 0.24f, -0.02f, 0.085f, s * 0.19f, top + 0.5f, -0.05f, 0.012f, 0xFFF4F4F8);
                    frustum(out, mat, s * 0.12f, top + 0.05f, 0.055f, 0.012f, s * 0.15f, top + 0.25f, 0.07f, 0.042f, 0xFF000000 | rgb);
                    frustum(out, mat, s * 0.15f, top + 0.25f, 0.07f, 0.042f, s * 0.175f, top + 0.42f, 0.025f, 0.004f, 0xFF000000 | rgb);
                }
            }
        }
    }

    /** Ścięty stożek między dwoma okręgami; równe wysokości dają płaski pierścień. */
    private static void frustum(VertexConsumer out, Matrix4f mat, float x1, float y1, float z1, float r1,
                                float x2, float y2, float z2, float r2, int color) {
        int sides = 20;
        for (int i = 0; i < sides; i++) {
            float a = MathHelper.TAU * i / sides, b = MathHelper.TAU * (i + 1) / sides;
            // proste cieniowanie, żeby bryła nie była płaską plamą
            int shaded = shade(color, y1 == y2 ? 1f : 0.78f + 0.22f * MathHelper.cos(a - 0.8f));
            out.vertex(mat, x1 + MathHelper.cos(a) * r1, y1, z1 + MathHelper.sin(a) * r1).color(shaded);
            out.vertex(mat, x2 + MathHelper.cos(a) * r2, y2, z2 + MathHelper.sin(a) * r2).color(shaded);
            out.vertex(mat, x2 + MathHelper.cos(b) * r2, y2, z2 + MathHelper.sin(b) * r2).color(shaded);
            out.vertex(mat, x1 + MathHelper.cos(b) * r1, y1, z1 + MathHelper.sin(b) * r1).color(shaded);
        }
    }

    private static void cube(VertexConsumer out, Matrix4f mat, float x, float y, float z, float r, int color) {
        frustum(out, mat, x, y - r, z, r * 0.3f, x, y, z, r, color);
        frustum(out, mat, x, y, z, r, x, y + r, z, r * 0.3f, color);
    }

    private static int shade(int color, float k) {
        int red = Math.round(((color >> 16) & 255) * k);
        int green = Math.round(((color >> 8) & 255) * k);
        int blue = Math.round((color & 255) * k);
        return (color & 0xFF000000) | (red << 16) | (green << 8) | blue;
    }
}
