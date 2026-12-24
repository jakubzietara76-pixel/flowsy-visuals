package dev.flowsy.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Random;

/** Pioruny, własna mgła z cząsteczkami i smuga za graczem. */
final class Atmosphere {
    private static final Random RANDOM = new Random();
    private static final List<Bolt> BOLTS = new ArrayList<>();
    private static final Deque<Point> TRAIL = new ArrayDeque<>();
    private static long nextBolt;

    private record Segment(Vec3d a, Vec3d b, float width) {}
    private record Bolt(List<Segment> segments, long start, float life) {}
    private record Point(Vec3d pos, long time) {}

    static void clear() {
        BOLTS.clear();
        TRAIL.clear();
        nextBolt = 0;
    }

    static void render(MatrixStack m, VertexConsumerProvider.Immediate buffers, Camera camera, float delta, long now) {
        Config c = Config.get();
        MinecraftClient client = MinecraftClient.getInstance();
        Matrix4f mat = m.peek().getPositionMatrix();
        Vec3d cam = camera.getPos();

        if (c.lightning) lightning(client, mat, buffers, cam, now, c);
        if (c.mistFx) mist(client, mat, buffers, camera, delta, now, c);
        if (c.trail) trail(client, mat, buffers, cam, delta, now, c);
    }

    // ---------- pioruny ----------

    static void strike(MinecraftClient client) {
        Config c = Config.get();
        Vec3d eye = client.player.getPos();
        double reach = Math.max(30, client.options.getClampedViewDistance() * 16 * 0.65);
        // częściej przed graczem, żeby było je widać
        double angle = Math.toRadians(client.player.getYaw() + 90) + (RANDOM.nextDouble() - 0.5) * 3.5;
        double distance = reach * (0.55 + RANDOM.nextDouble() * 0.45);
        Vec3d ground = eye.add(Math.cos(angle) * distance, -6, Math.sin(angle) * distance);
        Vec3d sky = ground.add(rand(16), 42 + RANDOM.nextDouble() * 14, rand(16));
        List<Segment> segments = new ArrayList<>();
        branch(segments, sky, ground, 0.42f, 6, 2);
        BOLTS.add(new Bolt(segments, System.currentTimeMillis(), 0.55f));
        if (c.thunder) {
            client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER,
                    0.8f + RANDOM.nextFloat() * 0.3f, 0.35f));
        }
    }

    /** Łamana z przesuwanymi środkami (fraktal), z cieńszymi odnogami. */
    private static void branch(List<Segment> out, Vec3d from, Vec3d to, float width, int detail, int forks) {
        List<Vec3d> points = new ArrayList<>(List.of(from, to));
        double jitter = from.distanceTo(to) * 0.14;
        for (int level = 0; level < detail; level++) {
            for (int i = points.size() - 1; i > 0; i--) {
                Vec3d mid = points.get(i - 1).add(points.get(i)).multiply(0.5);
                points.add(i, mid.add(rand(jitter * 2), rand(jitter), rand(jitter * 2)));
            }
            jitter *= 0.52;
        }
        int n = points.size() - 1;
        for (int i = 0; i < n; i++) {
            float taper = 1f - 0.6f * i / n;
            out.add(new Segment(points.get(i), points.get(i + 1), width * taper));
            if (forks > 0 && i > 2 && RANDOM.nextFloat() < 0.07f) {
                Vec3d start = points.get(i);
                Vec3d end = start.add(to.subtract(from).multiply(0.18 + RANDOM.nextDouble() * 0.25))
                        .add(rand(18), rand(6), rand(18));
                branch(out, start, end, width * taper * 0.45f, 4, forks - 1);
            }
        }
    }

    private static void lightning(MinecraftClient client, Matrix4f mat, VertexConsumerProvider.Immediate buffers,
                                  Vec3d cam, long now, Config c) {
        if (now >= nextBolt) {
            if (nextBolt != 0 && BOLTS.size() < 4) strike(client);
            nextBolt = now + (long) ((0.4 + RANDOM.nextDouble() * 1.2) * 1000 / Math.max(0.1f, c.lightningRate));
        }
        BOLTS.removeIf(b -> now - b.start() > b.life() * 1000);
        if (BOLTS.isEmpty()) return;

        RenderLayer layer = RenderLayer.getLightning();
        VertexConsumer out = buffers.getBuffer(layer);
        int rgb = Effects.rgb(Effects.cycled(c.lightningHue, c.colorCycle));
        for (Bolt bolt : BOLTS) {
            float t = (now - bolt.start()) / 1000f / bolt.life();
            // dwa mignięcia i wygaszanie
            float flicker = t < 0.12f ? 1f : t < 0.22f ? 0.25f : t < 0.34f ? 0.9f : (1f - t) * 0.9f;
            for (Segment s : bolt.segments()) {
                Vec3d a = s.a().subtract(cam), b = s.b().subtract(cam);
                Vec3d side = b.subtract(a).crossProduct(a).normalize();
                ribbon(out, mat, a, b, side.multiply(s.width() * 4.0), Hud.argb(flicker * 0.10f, rgb));
                ribbon(out, mat, a, b, side.multiply(s.width() * 1.6), Hud.argb(flicker * 0.35f, rgb));
                ribbon(out, mat, a, b, side.multiply(s.width() * 0.5), Hud.argb(flicker, 0xF4F8FF));
            }
        }
        buffers.draw(layer);
    }

    private static void ribbon(VertexConsumer out, Matrix4f mat, Vec3d a, Vec3d b, Vec3d side, int color) {
        Vec3d[] q = {a.add(side), a.subtract(side), b.subtract(side), b.add(side)};
        for (int i = 0; i < 4; i++) vertex(out, mat, q[i], color);
        for (int i = 3; i >= 0; i--) vertex(out, mat, q[i], color);
    }

    // ---------- mgła ----------

    private static void mist(MinecraftClient client, Matrix4f mat, VertexConsumerProvider.Immediate buffers,
                             Camera camera, float delta, long now, Config c) {
        Vec3d cam = camera.getPos();
        double floor = client.player.getLerpedPos(delta).y;
        Vector3f right = new Vector3f(1, 0, 0).rotate(camera.getRotation());
        Vector3f up = new Vector3f(0, 1, 0).rotate(camera.getRotation());
        int rgb = Effects.rgb(Effects.cycled(c.mistHue, c.colorCycle));
        double radius = c.mistRadius;
        double t = (now % 3_600_000L) / 1000.0;

        RenderLayer puffLayer = MistLayers.PUFF;
        VertexConsumer out = buffers.getBuffer(puffLayer);
        int puffs = Math.round(110 * c.mistDensity);
        for (int i = 0; i < puffs; i++) {
            // stałe miejsca w świecie, zawijane wokół gracza
            double x = wrap(hash(i, 1) * radius * 2 + t * 0.35 + Math.sin(t * 0.2 + i) - cam.x, radius);
            double z = wrap(hash(i, 2) * radius * 2 + t * 0.2 + Math.cos(t * 0.17 + i) - cam.z, radius);
            double distance = Math.hypot(x, z);
            float fade = (float) (MathHelper.clamp((distance - 2.5) / 4.0, 0, 1)
                    * MathHelper.clamp((radius - distance) / (radius * 0.3), 0, 1));
            if (fade <= 0) continue;
            double y = floor - cam.y + hash(i, 3) * 2.6 - 0.2;
            float size = 1.6f + hash(i, 4) * 2.6f;
            billboard(out, mat, x, y, z, right, up, size, 0, 0, 1, 1, Hud.argb(0.34f * fade, rgb));
        }
        buffers.draw(puffLayer);

        RenderLayer moteLayer = MistLayers.MOTES;
        VertexConsumer motes = buffers.getBuffer(moteLayer);
        int count = Math.round(170 * c.moteAmount);
        for (int i = 0; i < count; i++) {
            double x = wrap(hash(i, 5) * radius * 2 + Math.sin(t * 0.5 + i) * 0.8 - cam.x, radius);
            double z = wrap(hash(i, 6) * radius * 2 + Math.cos(t * 0.4 + i * 2) * 0.8 - cam.z, radius);
            double rise = (hash(i, 7) * 4 + t * (0.12 + hash(i, 8) * 0.25)) % 4.0;
            double distance = Math.hypot(x, z);
            if (distance < 1.2) continue;
            float fade = (float) (Math.sin(rise / 4.0 * Math.PI) * MathHelper.clamp((radius - distance) / 4.0, 0, 1));
            float twinkle = 0.6f + 0.4f * (float) Math.sin(t * 3 + i * 1.7);
            float size = 0.05f + hash(i, 9) * 0.09f;
            float u = (i % 4) / 4f;
            billboard(motes, mat, x, floor - cam.y + rise - 0.3, z, right, up, size, u, 0, u + 0.25f, 1,
                    Hud.argb(fade * twinkle, rgb));
        }
        buffers.draw(moteLayer);
    }

    private static void billboard(VertexConsumer out, Matrix4f mat, double x, double y, double z, Vector3f right,
                                  Vector3f up, float size, float u1, float v1, float u2, float v2, int color) {
        corner(out, mat, x, y, z, right, up, -size, -size, u1, v2, color);
        corner(out, mat, x, y, z, right, up, size, -size, u2, v2, color);
        corner(out, mat, x, y, z, right, up, size, size, u2, v1, color);
        corner(out, mat, x, y, z, right, up, -size, size, u1, v1, color);
    }

    private static void corner(VertexConsumer out, Matrix4f mat, double x, double y, double z, Vector3f right,
                               Vector3f up, float a, float b, float u, float v, int color) {
        out.vertex(mat, (float) x + right.x * a + up.x * b, (float) y + right.y * a + up.y * b,
                (float) z + right.z * a + up.z * b).texture(u, v).color(color);
    }

    // ---------- smuga ----------

    private static void trail(MinecraftClient client, Matrix4f mat, VertexConsumerProvider.Immediate buffers,
                              Vec3d cam, float delta, long now, Config c) {
        Vec3d pos = client.player.getLerpedPos(delta);
        Point last = TRAIL.peekLast();
        if (last == null || last.pos().squaredDistanceTo(pos) > 0.01) {
            if (last != null && last.pos().squaredDistanceTo(pos) > 25) TRAIL.clear(); // teleport
            TRAIL.add(new Point(pos, now));
        }
        while (!TRAIL.isEmpty() && now - TRAIL.peekFirst().time() > c.trailTime * 1000) TRAIL.pollFirst();
        if (TRAIL.size() < 2) return;

        RenderLayer layer = RenderLayer.getDebugQuads();
        VertexConsumer out = buffers.getBuffer(layer);
        int rgb = Effects.rgb(Effects.cycled(c.trailHue, c.colorCycle));
        Point previous = null;
        for (Point p : TRAIL) {
            if (previous != null) {
                float a = 1f - (now - previous.time()) / (c.trailTime * 1000f);
                float b = 1f - (now - p.time()) / (c.trailTime * 1000f);
                Vec3d from = previous.pos().subtract(cam), to = p.pos().subtract(cam);
                vertex(out, mat, from.add(0, 0.05, 0), Hud.argb(a * 0.6f, rgb));
                vertex(out, mat, to.add(0, 0.05, 0), Hud.argb(b * 0.6f, rgb));
                vertex(out, mat, to.add(0, 0.55, 0), Hud.argb(0f, rgb));
                vertex(out, mat, from.add(0, 0.55, 0), Hud.argb(0f, rgb));
            }
            previous = p;
        }
        buffers.draw(layer);
    }

    private static void vertex(VertexConsumer out, Matrix4f mat, Vec3d p, int color) {
        out.vertex(mat, (float) p.x, (float) p.y, (float) p.z).color(color);
    }

    private static double wrap(double value, double radius) {
        double span = radius * 2;
        return ((value % span) + span) % span - radius;
    }

    private static float hash(int i, int salt) {
        int h = i * 374761393 + salt * 668265263;
        h = (h ^ (h >>> 13)) * 1274126177;
        return ((h ^ (h >>> 16)) & 0xFFFF) / 65535f;
    }

    private static double rand(double range) {
        return (RANDOM.nextDouble() - 0.5) * range;
    }
}
