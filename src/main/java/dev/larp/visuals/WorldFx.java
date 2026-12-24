package dev.larp.visuals;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/** Wszystko, co mod rysuje w świecie: gwiazdy, meteory, kwadrat na celu, kręgi i kapelusz. */
public final class WorldFx {
    private static final Random RANDOM = new Random();
    private static final int LIMIT = 220;

    private static final List<Star> STARS = new ArrayList<>();
    private static final List<Meteor> METEORS = new ArrayList<>();
    private static final List<Circle> CIRCLES = new ArrayList<>();
    private static final Map<UUID, Ground> GROUND = new HashMap<>();

    private static Entity aimed;
    private static long aimedAt;

    private record Star(Vec3d pos, Vec3d velocity, long start, float life, float size, float spin, int rgb) {}
    private record Meteor(Vec3d from, Vec3d to, long start, float life, float size, int rgb) {}
    private record Circle(Vec3d pos, long start, float life, float radius, int rgb) {}
    private record Ground(boolean onGround, Vec3d pos) {}

    // ---------- tworzenie efektów ----------

    static void crit(LivingEntity target) {
        Config c = Config.get();
        int rgb = Effects.rgb(c.critHue);
        Vec3d center = target.getPos().add(0, target.getHeight() * 0.65, 0);
        if (c.critStyle != 1) burst(center, Math.round(14 * c.critAmount), rgb, 0.16f * c.critSize, 3.5);
        if (c.critStyle != 0) {
            int n = Math.max(1, Math.round(5 * c.critAmount));
            for (int i = 0; i < n && METEORS.size() < 40; i++) {
                Vec3d to = target.getPos().add(rand(1.6), 0.1 + RANDOM.nextFloat() * target.getHeight() * 0.6, rand(1.6));
                Vec3d from = to.add(rand(4), 3.5 + RANDOM.nextFloat() * 2, rand(4));
                METEORS.add(new Meteor(from, to, System.currentTimeMillis() + i * 60L, 0.45f, 0.14f * c.critSize, rgb));
            }
        }
    }

    static void kill(LivingEntity target) {
        Config c = Config.get();
        int rgb = Effects.rgb(c.hitHue);
        burst(target.getPos().add(0, target.getHeight() * 0.5, 0), Math.round(36 * c.critAmount), rgb, 0.2f * c.critSize, 5.0);
        ring(target.getPos(), 2.2f, 0.9f, rgb);
    }

    private static void burst(Vec3d center, int count, int rgb, float size, double speed) {
        for (int i = 0; i < count && STARS.size() < LIMIT; i++) {
            Vec3d v = new Vec3d(rand(1), RANDOM.nextDouble() * 0.9, rand(1)).normalize()
                    .multiply(speed * (0.5 + RANDOM.nextDouble() * 0.5));
            STARS.add(new Star(center, v, System.currentTimeMillis(), 0.7f + RANDOM.nextFloat() * 0.5f,
                    size * (0.7f + RANDOM.nextFloat() * 0.6f), (float) rand(500), rgb));
        }
    }

    private static void ring(Vec3d pos, float radius, float life, int rgb) {
        if (CIRCLES.size() >= 40) CIRCLES.remove(0);
        CIRCLES.add(new Circle(pos.add(0, 0.03, 0), System.currentTimeMillis(), life, radius, rgb));
    }

    static void testLightning() {
        Atmosphere.strike(MinecraftClient.getInstance());
    }

    // ---------- logika co tick ----------

    public static void tick(MinecraftClient client) {
        if (client.world == null || client.player == null) {
            STARS.clear();
            METEORS.clear();
            CIRCLES.clear();
            GROUND.clear();
            aimed = null;
            Atmosphere.clear();
            return;
        }
        if (client.isPaused()) return;
        Config c = Config.get();

        if (c.enabled && c.jumpCircles) {
            for (PlayerEntity p : client.world.getPlayers()) {
                if (p != client.player && !c.jumpCirclesOthers) continue;
                Ground last = GROUND.get(p.getUuid());
                // skok = przed chwilą na ziemi, teraz w powietrzu i wyżej
                if (last != null && last.onGround() && !p.isOnGround() && p.getY() > last.pos().y + 0.05
                        && !p.getAbilities().flying && !p.isSpectator() && !p.isInvisible()) {
                    ring(last.pos(), c.circleSize, c.circleTime, Effects.rgb(c.circleHue));
                }
                GROUND.put(p.getUuid(), new Ground(p.isOnGround(), p.getPos()));
            }
        }

        Entity found = c.enabled && (c.target || c.aura && c.auraTarget) ? findTarget(client, c.targetRange) : null;
        if (found != null) {
            aimed = found;
            aimedAt = System.currentTimeMillis();
        }
        if (aimed != null && (aimed.isRemoved() || aimed.getWorld() != client.world || !aimed.isAlive()
                || System.currentTimeMillis() - aimedAt > 400)) {
            aimed = null;
        }
    }

    private static Entity findTarget(MinecraftClient client, float range) {
        Vec3d eye = client.player.getEyePos();
        Vec3d end = eye.add(client.player.getRotationVec(1f).multiply(range));
        Entity best = null;
        double bestDistance = Double.MAX_VALUE;
        for (Entity e : client.world.getEntities()) {
            if (e == client.player || !(e instanceof LivingEntity living) || !living.isAlive() || e.isInvisible()) continue;
            if (Config.get().playersOnly && !(e instanceof PlayerEntity)) continue;
            Box box = e.getBoundingBox().expand(0.15);
            var hit = box.raycast(eye, end);
            if (hit.isEmpty()) continue;
            double d = eye.squaredDistanceTo(hit.get());
            // canSee: kwadrat nie pojawia się przez ściany
            if (d < bestDistance && client.player.canSee(e)) {
                bestDistance = d;
                best = e;
            }
        }
        return best;
    }

    // ---------- rysowanie ----------

    public static void render(WorldRenderContext context) {
        Config c = Config.get();
        MinecraftClient client = MinecraftClient.getInstance();
        MatrixStack m = context.matrixStack();
        if (!c.enabled || m == null || client.world == null || client.player == null) return;

        float delta = context.tickCounter().getTickDelta(false);
        Vec3d cam = context.camera().getPos();
        long now = System.currentTimeMillis();
        VertexConsumerProvider.Immediate buffers = client.getBufferBuilders().getEntityVertexConsumers();
        VertexConsumer out = buffers.getBuffer(RenderLayer.getDebugQuads());

        if (c.storm && context.camera().getSubmersionType() == CameraSubmersionType.NONE) {
            Scenery.storm(m, out, c, client.options.getClampedViewDistance(), now);
        }
        if (c.blockOverlay) Scenery.block(m, out, c, cam);
        renderCircles(m, out, cam, now);
        renderStars(context, m, out, cam, now);
        renderMeteors(context, m, out, cam, now);

        if (c.chinaHat) {
            for (PlayerEntity p : client.world.getPlayers()) {
                boolean self = p == client.player;
                if (self && !context.camera().isThirdPerson()) continue;
                if (!self && !c.chinaHatOthers) continue;
                if (p.isInvisible() || p.isSpectator() || p.isSleeping() || p.squaredDistanceTo(cam) > 48 * 48) continue;
                renderHat(m, out, p.getLerpedPos(delta).add(0, p.getHeight() + 0.02, 0).subtract(cam), c);
            }
        }
        for (PlayerEntity p : client.world.getPlayers()) {
            boolean self = p == client.player;
            if (self ? !context.camera().isThirdPerson() : !c.cosmeticsOthers || p.squaredDistanceTo(cam) > 48 * 48) continue;
            Cosmetics.render(m, out, p, delta, cam, now);
        }
        if (c.target && aimed != null) renderTarget(context, m, out, cam, delta, now, c);

        buffers.draw(RenderLayer.getDebugQuads());
        Atmosphere.render(m, buffers, context.camera(), delta, now);
        Aura.render(m, buffers, context.camera(), aimed, delta, now);
    }

    private static void renderTarget(WorldRenderContext context, MatrixStack m, VertexConsumer out, Vec3d cam,
                                     float delta, long now, Config c) {
        Vec3d center = aimed.getLerpedPos(delta).add(0, aimed.getHeight() * 0.55, 0);
        // wysuwamy kwadrat przed postać, żeby nie chował się w modelu
        Vec3d pos = center.add(cam.subtract(center).normalize().multiply(aimed.getWidth() * 0.9)).subtract(cam);
        m.push();
        m.translate(pos.x, pos.y, pos.z);
        m.multiply(context.camera().getRotation());
        m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees((now % 3_600_000L) / 1000f * c.targetSpeed % 360f));
        float s = c.targetSize * (1f + 0.05f * MathHelper.sin((now % 100_000L) / 160f));
        int rgb = Effects.rgb(Effects.hueFor(aimed, c.targetHue));
        for (int i = 0; i < 4; i++) {
            Matrix4f mat = m.peek().getPositionMatrix();
            float len = s * 0.55f, th = s * 0.14f, g = s * 0.07f;
            // poświata, potem jasny rdzeń
            rect(out, mat, -s - g, s - th - g, -s + len + g, s + g, -0.002f, 0x45000000 | rgb);
            rect(out, mat, -s - g, s - len - g, -s + th + g, s - th - g, -0.002f, 0x45000000 | rgb);
            rect(out, mat, -s, s - th, -s + len, s, 0f, 0xF0000000 | rgb);
            rect(out, mat, -s, s - len, -s + th, s - th, 0f, 0xF0000000 | rgb);
            m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(90));
        }
        m.pop();
    }

    private static void renderStars(WorldRenderContext context, MatrixStack m, VertexConsumer out, Vec3d cam, long now) {
        STARS.removeIf(s -> now - s.start() > s.life() * 1000);
        for (Star s : STARS) {
            float t = (now - s.start()) / 1000f;
            float fade = 1f - t / s.life();
            // hamowanie w powietrzu i grawitacja
            double travel = (1 - Math.exp(-2.5 * t)) / 2.5;
            Vec3d p = s.pos().add(s.velocity().multiply(travel)).add(0, -2.2 * t * t, 0).subtract(cam);
            m.push();
            m.translate(p.x, p.y, p.z);
            m.multiply(context.camera().getRotation());
            m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(s.spin() * t));
            Matrix4f mat = m.peek().getPositionMatrix();
            star(out, mat, s.size() * 1.8f, argb(fade * 0.25f, s.rgb()), -0.002f);
            star(out, mat, s.size(), argb(fade, s.rgb()), 0f);
            star(out, mat, s.size() * 0.45f, argb(fade, 0xFFFFFF), 0.002f);
            m.pop();
        }
    }

    private static void renderMeteors(WorldRenderContext context, MatrixStack m, VertexConsumer out, Vec3d cam, long now) {
        List<Meteor> landed = new ArrayList<>();
        for (Meteor q : METEORS) {
            float t = (now - q.start()) / 1000f / q.life();
            if (t < 0) continue;
            if (t >= 1) {
                landed.add(q);
                continue;
            }
            Vec3d way = q.to().subtract(q.from());
            Vec3d head = q.from().add(way.multiply(t)).subtract(cam);
            Vec3d tail = head.subtract(way.normalize().multiply(1.4 * Math.min(1f, t * 3)));
            Vec3d side = way.crossProduct(head).normalize().multiply(q.size() * 0.8);
            Matrix4f mat = m.peek().getPositionMatrix();
            vertex(out, mat, head.add(side), argb(0.85f, q.rgb()));
            vertex(out, mat, head.subtract(side), argb(0.85f, q.rgb()));
            vertex(out, mat, tail, argb(0f, q.rgb()));
            vertex(out, mat, tail, argb(0f, q.rgb()));

            m.push();
            m.translate(head.x, head.y, head.z);
            m.multiply(context.camera().getRotation());
            m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(t * 400));
            star(out, m.peek().getPositionMatrix(), q.size() * 1.7f, argb(1f, q.rgb()), 0f);
            star(out, m.peek().getPositionMatrix(), q.size() * 0.8f, 0xFFFFFFFF, 0.002f);
            m.pop();
        }
        for (Meteor q : landed) {
            METEORS.remove(q);
            burst(q.to(), 5, q.rgb(), q.size() * 0.7f, 2.0);
        }
    }

    private static void renderCircles(MatrixStack m, VertexConsumer out, Vec3d cam, long now) {
        CIRCLES.removeIf(q -> now - q.start() > q.life() * 1000);
        Matrix4f mat = m.peek().getPositionMatrix();
        for (Circle q : CIRCLES) {
            float t = (now - q.start()) / 1000f / q.life();
            float r = q.radius() * (1f - (1f - t) * (1f - t) * (1f - t));
            Vec3d p = q.pos().subtract(cam);
            annulus(out, mat, p, r * 0.55f, r * 0.9f, argb(0f, q.rgb()), argb((1 - t) * 0.55f, q.rgb()));
            annulus(out, mat, p, r * 0.9f, r, argb(1 - t, q.rgb()), argb(1 - t, q.rgb()));
        }
    }

    private static void annulus(VertexConsumer out, Matrix4f mat, Vec3d p, float inner, float outer, int in, int ex) {
        for (int i = 0; i < 48; i++) {
            float a = MathHelper.TAU * i / 48, b = MathHelper.TAU * (i + 1) / 48;
            float x = (float) p.x, y = (float) p.y, z = (float) p.z;
            out.vertex(mat, x + MathHelper.cos(a) * inner, y, z + MathHelper.sin(a) * inner).color(in);
            out.vertex(mat, x + MathHelper.cos(a) * outer, y, z + MathHelper.sin(a) * outer).color(ex);
            out.vertex(mat, x + MathHelper.cos(b) * outer, y, z + MathHelper.sin(b) * outer).color(ex);
            out.vertex(mat, x + MathHelper.cos(b) * inner, y, z + MathHelper.sin(b) * inner).color(in);
        }
    }

    private static void renderHat(MatrixStack m, VertexConsumer out, Vec3d p, Config c) {
        Matrix4f mat = m.peek().getPositionMatrix();
        int rgb = Effects.rgb(c.hatHue);
        int top = argb(Math.min(1f, c.hatAlpha + 0.25f), rgb);
        int edge = argb(c.hatAlpha, rgb);
        float x = (float) p.x, y = (float) p.y - 0.08f, z = (float) p.z;
        float r = c.hatRadius;
        for (int i = 0; i < 40; i++) {
            float a = MathHelper.TAU * i / 40, b = MathHelper.TAU * (i + 1) / 40;
            out.vertex(mat, x, y + c.hatHeight, z).color(top);
            out.vertex(mat, x, y + c.hatHeight, z).color(top);
            out.vertex(mat, x + MathHelper.cos(a) * r, y, z + MathHelper.sin(a) * r).color(edge);
            out.vertex(mat, x + MathHelper.cos(b) * r, y, z + MathHelper.sin(b) * r).color(edge);
        }
        annulus(out, mat, new Vec3d(x, y, z), r - 0.025f, r + 0.005f, 0xFF000000 | rgb, 0xFF000000 | rgb);
    }

    private static void star(VertexConsumer out, Matrix4f mat, float radius, int color, float z) {
        for (int i = 0; i < 10; i++) {
            float a = MathHelper.TAU * i / 10, b = MathHelper.TAU * (i + 1) / 10;
            float ra = i % 2 == 0 ? radius : radius * 0.42f;
            float rb = i % 2 == 0 ? radius * 0.42f : radius;
            out.vertex(mat, 0, 0, z).color(color);
            out.vertex(mat, MathHelper.sin(a) * ra, MathHelper.cos(a) * ra, z).color(color);
            out.vertex(mat, MathHelper.sin(b) * rb, MathHelper.cos(b) * rb, z).color(color);
            out.vertex(mat, MathHelper.sin(b) * rb, MathHelper.cos(b) * rb, z).color(color);
        }
    }

    private static void rect(VertexConsumer out, Matrix4f mat, float x1, float y1, float x2, float y2, float z, int color) {
        out.vertex(mat, x1, y1, z).color(color);
        out.vertex(mat, x2, y1, z).color(color);
        out.vertex(mat, x2, y2, z).color(color);
        out.vertex(mat, x1, y2, z).color(color);
    }

    private static void vertex(VertexConsumer out, Matrix4f mat, Vec3d p, int color) {
        out.vertex(mat, (float) p.x, (float) p.y, (float) p.z).color(color);
    }

    private static int argb(float alpha, int rgb) {
        return Hud.argb(alpha, rgb);
    }

    private static double rand(double range) {
        return (RANDOM.nextDouble() - 0.5) * range;
    }
}
