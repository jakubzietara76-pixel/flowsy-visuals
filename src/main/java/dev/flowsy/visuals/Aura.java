package dev.flowsy.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Świetliste komety krążące wokół postaci, z poświatą i płynnie zmieniającymi się kolorami. */
final class Aura {
    private static final int STEPS = 22;

    static void render(MatrixStack m, VertexConsumerProvider.Immediate buffers, Camera camera, Entity target,
                       float delta, long now) {
        Config c = Config.get();
        MinecraftClient client = MinecraftClient.getInstance();
        if (!c.aura) return;
        if (c.auraTarget && target != null) around(m, buffers, camera, target, delta, now, c);
        if (c.auraSelf && camera.isThirdPerson() && !client.player.isInvisible()) {
            around(m, buffers, camera, client.player, delta, now, c);
        }
    }

    private static void around(MatrixStack m, VertexConsumerProvider.Immediate buffers, Camera camera,
                               Entity entity, float delta, long now, Config c) {
        Matrix4f mat = m.peek().getPositionMatrix();
        Vec3d feet = entity.getLerpedPos(delta).subtract(camera.getPos());
        double time = (now % 3_600_000L) / 1000.0 * c.auraSpeed * 3.2;
        double radius = (entity.getWidth() * 0.9 + 0.25) * c.auraSize;
        double height = entity.getHeight();
        int count = Math.max(1, c.auraCount);

        RenderLayer trailLayer = RenderLayer.getLightning();
        VertexConsumer out = buffers.getBuffer(trailLayer);
        for (int i = 0; i < count; i++) {
            Vec3d previous = null;
            for (int s = 0; s <= STEPS; s++) {
                Vec3d p = point(feet, time - s * 0.085, i, count, radius, height);
                if (previous != null) {
                    float fade = 1f - s / (float) STEPS;
                    Vec3d side = p.subtract(previous).crossProduct(previous).normalize();
                    int rgb = colour(c, i, s);
                    ribbon(out, mat, previous, p, side.multiply(0.14 * fade * c.auraSize), Hud.argb(fade * 0.30f, rgb));
                    ribbon(out, mat, previous, p, side.multiply(0.05 * fade * c.auraSize), Hud.argb(fade * 0.85f, rgb));
                    ribbon(out, mat, previous, p, side.multiply(0.016 * fade), Hud.argb(fade, 0xFFFFFF));
                }
                previous = p;
            }
        }
        buffers.draw(trailLayer);

        Vector3f right = new Vector3f(1, 0, 0).rotate(camera.getRotation());
        Vector3f up = new Vector3f(0, 1, 0).rotate(camera.getRotation());
        RenderLayer glowLayer = MistLayers.MOTES;
        VertexConsumer glow = buffers.getBuffer(glowLayer);
        for (int i = 0; i < count; i++) {
            Vec3d head = point(feet, time, i, count, radius, height);
            sprite(glow, mat, head, right, up, 0.42f * c.auraSize, 0, Hud.argb(0.8f, colour(c, i, 0)));
            sprite(glow, mat, head, right, up, 0.2f * c.auraSize, 1, 0xFFFFFFFF);
        }
        // miękki blask na środku postaci
        float pulse = 0.22f + 0.07f * (float) Math.sin(time);
        sprite(glow, mat, feet.add(0, height * 0.55, 0), right, up, (float) (height * 0.45), 0,
                Hud.argb(pulse, colour(c, 0, 8)));
        buffers.draw(glowLayer);
    }

    /** Pochylone, falujące orbity: każda kometa ma inną fazę. */
    private static Vec3d point(Vec3d feet, double time, int i, int count, double radius, double height) {
        double a = time + i * Math.PI * 2 / count;
        double y = height * 0.5 + Math.sin(time * 0.55 + i * 2.1) * height * 0.28 + Math.sin(a + i) * height * 0.18;
        return feet.add(Math.cos(a) * radius, y, Math.sin(a) * radius);
    }

    private static int colour(Config c, int comet, int step) {
        float hue = c.auraHue + comet * 0.12f + step * 0.006f;
        if (c.auraRainbow) hue += (System.currentTimeMillis() % 6000L) / 6000f;
        else hue = c.auraHue;
        return Effects.rgb(hue % 1f);
    }

    private static void sprite(VertexConsumer out, Matrix4f mat, Vec3d p, Vector3f right, Vector3f up,
                               float size, int cell, int color) {
        float u1 = cell / 4f, u2 = u1 + 0.25f;
        corner(out, mat, p, right, up, -size, -size, u1, 1, color);
        corner(out, mat, p, right, up, size, -size, u2, 1, color);
        corner(out, mat, p, right, up, size, size, u2, 0, color);
        corner(out, mat, p, right, up, -size, size, u1, 0, color);
    }

    private static void corner(VertexConsumer out, Matrix4f mat, Vec3d p, Vector3f right, Vector3f up,
                               float a, float b, float u, float v, int color) {
        out.vertex(mat, (float) p.x + right.x * a + up.x * b, (float) p.y + right.y * a + up.y * b,
                (float) p.z + right.z * a + up.z * b).texture(u, v).color(color);
    }

    private static void ribbon(VertexConsumer out, Matrix4f mat, Vec3d a, Vec3d b, Vec3d side, int color) {
        Vec3d[] q = {a.add(side), a.subtract(side), b.subtract(side), b.add(side)};
        for (int i = 0; i < 4; i++) vertex(out, mat, q[i], color);
        for (int i = 3; i >= 0; i--) vertex(out, mat, q[i], color);
    }

    private static void vertex(VertexConsumer out, Matrix4f mat, Vec3d p, int color) {
        out.vertex(mat, (float) p.x, (float) p.y, (float) p.z).color(color);
    }
}
