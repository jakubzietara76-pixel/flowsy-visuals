package dev.flowsy.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

/** Burzowe niebo i nakładka na wskazywany blok. */
final class Scenery {
    private static final int AROUND = 96, UP = 26;
    private static final int[] SKY = new int[(AROUND + 1) * (UP + 1)];
    private static final float[] POINTS = new float[(AROUND + 1) * (UP + 1) * 3];

    private static Box shown;
    private static long lastFrame;

    static {
        for (int j = 0; j <= UP; j++) {
            float elevation = -0.08f + (MathHelper.HALF_PI + 0.08f) * j / UP;
            for (int i = 0; i <= AROUND; i++) {
                float a = MathHelper.TAU * (i % AROUND) / AROUND;
                int k = (j * (AROUND + 1) + i) * 3;
                POINTS[k] = MathHelper.cos(a) * MathHelper.cos(elevation);
                POINTS[k + 1] = MathHelper.sin(elevation);
                POINTS[k + 2] = MathHelper.sin(a) * MathHelper.cos(elevation);
            }
        }
    }

    /** Kopuła z chmurami i świetlistymi żyłami, rysowana daleko za terenem. */
    static void storm(MatrixStack m, VertexConsumer out, Config c, int viewDistance, long now) {
        float radius = Math.max(96f, viewDistance * 16f * 1.6f);
        float t = (now % 3_600_000L) / 1000f * c.stormSpeed;
        int tint = Effects.rgb(Effects.cycled(c.stormHue, c.colorCycle));
        int tr = (tint >> 16) & 255, tg = (tint >> 8) & 255, tb = tint & 255;

        for (int n = 0; n < SKY.length; n++) {
            float x = POINTS[n * 3], y = POINTS[n * 3 + 1], z = POINTS[n * 3 + 2];
            float cloud = noise(x * 2.2f + t * 0.12f, y * 3.5f, z * 2.2f);
            float warp = noise(x * 5f, y * 5f + t * 0.25f, z * 5f);
            float field = noise(x * 3.5f + warp, y * 3.5f, z * 3.5f - t * 0.18f + warp);
            float vein = Math.max(0f, 1f - Math.abs(field - 0.5f) * 9f);
            vein *= vein;
            float light = Math.min(1f, vein * (0.35f + cloud));
            float body = 0.04f + 0.34f * cloud * cloud;
            int r = Math.round(MathHelper.lerp(light, tr * body, 255));
            int g = Math.round(MathHelper.lerp(light, tg * body, 255));
            int b = Math.round(MathHelper.lerp(light, tb * body, 255));
            float fade = MathHelper.clamp((y + 0.08f) * 5f, 0f, 1f); // miękko przy horyzoncie
            int a = Math.round(255 * c.stormAlpha * fade * Math.min(1f, 0.82f + cloud * 0.2f + light));
            SKY[n] = (a << 24) | (r << 16) | (g << 8) | b;
        }

        Matrix4f mat = m.peek().getPositionMatrix();
        for (int j = 0; j < UP; j++) {
            for (int i = 0; i < AROUND; i++) {
                int k = j * (AROUND + 1) + i;
                point(out, mat, k, radius);
                point(out, mat, k + 1, radius);
                point(out, mat, k + AROUND + 2, radius);
                point(out, mat, k + AROUND + 1, radius);
            }
        }
    }

    private static void point(VertexConsumer out, Matrix4f mat, int n, float radius) {
        out.vertex(mat, POINTS[n * 3] * radius, POINTS[n * 3 + 1] * radius, POINTS[n * 3 + 2] * radius).color(SKY[n]);
    }

    private static float noise(float x, float y, float z) {
        int xi = MathHelper.floor(x), yi = MathHelper.floor(y), zi = MathHelper.floor(z);
        float fx = smooth(x - xi), fy = smooth(y - yi), fz = smooth(z - zi);
        float a = MathHelper.lerp(fx, hash(xi, yi, zi), hash(xi + 1, yi, zi));
        float b = MathHelper.lerp(fx, hash(xi, yi + 1, zi), hash(xi + 1, yi + 1, zi));
        float d = MathHelper.lerp(fx, hash(xi, yi, zi + 1), hash(xi + 1, yi, zi + 1));
        float e = MathHelper.lerp(fx, hash(xi, yi + 1, zi + 1), hash(xi + 1, yi + 1, zi + 1));
        return MathHelper.lerp(fz, MathHelper.lerp(fy, a, b), MathHelper.lerp(fy, d, e));
    }

    private static float hash(int x, int y, int z) {
        int h = x * 374761393 + y * 668265263 + z * 1442695041;
        h = (h ^ (h >>> 13)) * 1274126177;
        return ((h ^ (h >>> 16)) & 0xFFFF) / 65535f;
    }

    private static float smooth(float t) {
        return t * t * (3f - 2f * t);
    }

    /** Półprzezroczysta nakładka z jasnymi krawędziami, płynnie przesuwana między blokami. */
    static void block(MatrixStack m, VertexConsumer out, Config c, Vec3d cam) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.options.hudHidden || !(client.crosshairTarget instanceof BlockHitResult hit)
                || hit.getType() != HitResult.Type.BLOCK) {
            shown = null;
            return;
        }
        BlockPos pos = hit.getBlockPos();
        var shape = client.world.getBlockState(pos).getOutlineShape(client.world, pos);
        if (shape.isEmpty()) return;
        Box goal = shape.getBoundingBox().offset(pos).expand(0.003);

        long now = System.currentTimeMillis();
        float dt = Math.min(100, now - lastFrame) / 1000f;
        lastFrame = now;
        double k = c.blockSmooth ? 1 - Math.exp(-18 * dt) : 1;
        shown = shown == null || shown.getCenter().squaredDistanceTo(goal.getCenter()) > 36 ? goal : new Box(
                MathHelper.lerp(k, shown.minX, goal.minX), MathHelper.lerp(k, shown.minY, goal.minY),
                MathHelper.lerp(k, shown.minZ, goal.minZ), MathHelper.lerp(k, shown.maxX, goal.maxX),
                MathHelper.lerp(k, shown.maxY, goal.maxY), MathHelper.lerp(k, shown.maxZ, goal.maxZ));

        int rgb = Effects.rgb(Effects.cycled(c.blockHue, c.blockRainbow));
        Box b = shown.offset(-cam.x, -cam.y, -cam.z);
        Matrix4f mat = m.peek().getPositionMatrix();
        cuboid(out, mat, b, Hud.argb(c.blockAlpha, rgb));

        double w = c.blockLine;
        int line = Hud.argb(1f, rgb);
        for (double y : new double[]{b.minY, b.maxY}) {
            for (double z : new double[]{b.minZ, b.maxZ}) {
                cuboid(out, mat, new Box(b.minX - w, y - w, z - w, b.maxX + w, y + w, z + w), line);
            }
            for (double x : new double[]{b.minX, b.maxX}) {
                cuboid(out, mat, new Box(x - w, y - w, b.minZ + w, x + w, y + w, b.maxZ - w), line);
            }
        }
        for (double x : new double[]{b.minX, b.maxX}) {
            for (double z : new double[]{b.minZ, b.maxZ}) {
                cuboid(out, mat, new Box(x - w, b.minY + w, z - w, x + w, b.maxY - w, z + w), line);
            }
        }
    }

    private static void cuboid(VertexConsumer out, Matrix4f mat, Box b, int color) {
        float x1 = (float) b.minX, y1 = (float) b.minY, z1 = (float) b.minZ;
        float x2 = (float) b.maxX, y2 = (float) b.maxY, z2 = (float) b.maxZ;
        float[][] faces = {
                {x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2},
                {x1, y2, z1, x1, y2, z2, x2, y2, z2, x2, y2, z1},
                {x1, y1, z1, x1, y2, z1, x2, y2, z1, x2, y1, z1},
                {x1, y1, z2, x2, y1, z2, x2, y2, z2, x1, y2, z2},
                {x1, y1, z1, x1, y1, z2, x1, y2, z2, x1, y2, z1},
                {x2, y1, z1, x2, y2, z1, x2, y2, z2, x2, y1, z2}};
        for (float[] f : faces) {
            for (int i = 0; i < 12; i += 3) out.vertex(mat, f[i], f[i + 1], f[i + 2]).color(color);
        }
    }
}
