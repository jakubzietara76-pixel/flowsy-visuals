package dev.flowsy.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Random;

/** Wykrywanie trafień oraz efekty w świecie. */
public final class Effects {
    public static final String[] PARTICLE_NAMES = {"Kolorowy pył", "Iskry", "Magia", "Gwiazdki", "Dusze", "Serca"};
    public static final String[] CRIT_NAMES = {"Pierścień", "Eksplozja", "Spirala", "Korona"};

    private static final Random RANDOM = new Random();
    private static final Map<Integer, Tracked> TARGETS = new HashMap<>();
    private static int spawnedThisTick;

    private static final class Tracked {
        LivingEntity entity;
        int lastHurtTime;
        float healthBefore;
        int waiting;      // ile ticków czekamy na potwierdzenie z serwera
        int sinceHit;     // do wykrycia eliminacji
        int damageDelay = -1;
        boolean crit;
        boolean strong;
    }

    public static void onAttack(PlayerEntity player, Entity target) {
        Config c = Config.get();
        if (!c.enabled || player.isSpectator() || !(target instanceof LivingEntity living) || !living.isAlive()) return;
        if (c.playersOnly && !(target instanceof PlayerEntity)) return;

        float charge = player.getAttackCooldownProgress(0.5f);
        Tracked t = TARGETS.computeIfAbsent(target.getId(), id -> new Tracked());
        t.entity = living;
        t.lastHurtTime = living.hurtTime;
        t.healthBefore = living.getHealth();
        t.waiting = 30;
        t.sinceHit = 0;
        t.strong = charge > 0.9f;
        // te same warunki, których gra używa do krytyka
        t.crit = t.strong && player.fallDistance > 0f && !player.isOnGround() && !player.isClimbing()
                && !player.isTouchingWater() && !player.hasStatusEffect(StatusEffects.BLINDNESS)
                && !player.hasVehicle() && !player.isSprinting();
    }

    public static void tick(MinecraftClient client) {
        spawnedThisTick = 0;
        if (client.world == null || client.player == null) {
            TARGETS.clear();
            Bursts.clear();
            return;
        }
        if (client.isPaused()) return;
        Bursts.tick(client);

        Iterator<Tracked> it = TARGETS.values().iterator();
        while (it.hasNext()) {
            Tracked t = it.next();
            LivingEntity e = t.entity;
            if (e.getWorld() != client.world) {
                it.remove();
                continue;
            }
            t.sinceHit++;
            // efekt trafienia dopiero, gdy serwer potwierdzi obrażenia
            if (t.waiting > 0) {
                t.waiting--;
                if (e.hurtTime > t.lastHurtTime) {
                    t.waiting = 0;
                    t.damageDelay = 2;
                    onHit(client, e, t.crit, t.strong);
                }
                t.lastHurtTime = e.hurtTime;
            }
            if (t.damageDelay >= 0 && t.damageDelay-- == 0) {
                float damage = t.healthBefore - Math.max(0f, e.getHealth());
                if (damage > 0.05f && Config.get().damageNumbers) Hud.damage(damage, t.crit);
            }
            if (e.isDead()) {
                if (t.sinceHit <= 100) onKill(client, e);
                it.remove();
            } else if (t.sinceHit > 100 || e.isRemoved()) {
                it.remove();
            }
        }
    }

    private static void onHit(MinecraftClient client, LivingEntity target, boolean crit, boolean strong) {
        Config c = Config.get();
        Vec3d pos = target.getPos().add(0, target.getHeight() * 0.6, 0);

        if (c.hitMarker) Hud.hit(crit);
        if (c.strongPulse && strong) Hud.pulse(crit);
        if (c.itemKick) ItemAnim.kick(strong ? 1f : 0.45f);
        if (c.hitSound) {
            client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.ENTITY_ARROW_HIT_PLAYER, crit ? 1.6f : 1.1f));
        }
        if (c.hitParticles) {
            ParticleEffect effect = particle(c.particleType, c.particleHue);
            int count = Math.round((strong ? 14 : 7) * c.particleAmount);
            for (int i = 0; i < count; i++) {
                spawn(client, effect, pos.add(rand(0.3), rand(0.4), rand(0.3)), rand(0.6), rand(0.6), rand(0.6));
            }
        }
        if (crit && c.critEffects) {
            if (c.critText) Hud.crit();
            if (c.critParticles) critBurst(client, target, c);
        }
    }

    private static void critBurst(MinecraftClient client, LivingEntity target, Config c) {
        DustParticleEffect dust = new DustParticleEffect(rgb(c.critHue), 1.2f * c.particleSize);
        Vec3d base = target.getPos();
        double h = target.getHeight();
        int n = Math.max(4, Math.round(28 * c.particleAmount));
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n;
            double cos = Math.cos(a), sin = Math.sin(a);
            switch (c.critStyle) {
                case 1 -> spawn(client, i % 2 == 0 ? dust : ParticleTypes.CRIT,
                        base.add(0, h * 0.6, 0), rand(1.2), rand(1.2), rand(1.2));
                case 2 -> {
                    double p = (double) i / n;
                    spawn(client, dust, base.add(Math.cos(p * Math.PI * 6) * 0.7, p * h, Math.sin(p * Math.PI * 6) * 0.7), 0, 0.1, 0);
                }
                case 3 -> spawn(client, i % 3 == 0 ? ParticleTypes.END_ROD : dust,
                        base.add(cos * 0.45, h + 0.25 + (i % 3 == 0 ? 0.2 : 0), sin * 0.45), 0, 0.02, 0);
                default -> spawn(client, dust, base.add(cos * 0.9, h * 0.5, sin * 0.9), cos, 0, sin);
            }
        }
    }

    private static void onKill(MinecraftClient client, LivingEntity target) {
        Config c = Config.get();
        if (!c.killEffect) return;
        if (c.killBanner) Hud.kill(target.getName().getString());
        if (c.killSound) client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.ENTITY_PLAYER_LEVELUP, 1.5f));
        Bursts.add(target.getPos(), target.getHeight());
    }

    /** Animowany słup spirali po eliminacji (ok. pół sekundy). */
    private static final class Bursts {
        private static Vec3d pos;
        private static double height;
        private static int age = -1;

        static void add(Vec3d p, double h) {
            pos = p;
            height = h;
            age = 0;
        }

        static void clear() {
            age = -1;
        }

        static void tick(MinecraftClient client) {
            if (age < 0) return;
            Config c = Config.get();
            DustParticleEffect dust = new DustParticleEffect(rgb(c.hitHue), 1.4f * c.particleSize);
            int n = Math.max(2, Math.round(10 * c.particleAmount));
            for (int i = 0; i < n; i++) {
                double p = (age + (double) i / n) / 12.0;
                double a = p * Math.PI * 5 + (i % 2) * Math.PI;
                spawn(client, dust, pos.add(Math.cos(a) * 0.8, p * (height + 0.8), Math.sin(a) * 0.8), 0, 0.3, 0);
                if (i % 3 == 0) spawn(client, ParticleTypes.END_ROD, pos.add(0, height * 0.5, 0), rand(0.25), rand(0.25), rand(0.25));
            }
            if (++age >= 12) age = -1;
        }
    }

    private static ParticleEffect particle(int type, float hue) {
        return switch (type) {
            case 1 -> ParticleTypes.ELECTRIC_SPARK;
            case 2 -> ParticleTypes.ENCHANTED_HIT;
            case 3 -> ParticleTypes.END_ROD;
            case 4 -> ParticleTypes.SOUL_FIRE_FLAME;
            case 5 -> ParticleTypes.HEART;
            default -> new DustParticleEffect(rgb(hue), Config.get().particleSize);
        };
    }

    private static void spawn(MinecraftClient client, ParticleEffect effect, Vec3d p, double vx, double vy, double vz) {
        if (spawnedThisTick >= Config.get().particleLimit) return; // ochrona FPS
        spawnedThisTick++;
        client.particleManager.addParticle(effect, p.x, p.y, p.z, vx, vy, vz);
    }

    private static double rand(double range) {
        return (RANDOM.nextDouble() - 0.5) * range;
    }

    public static int rgb(float hue) {
        return MathHelper.hsvToRgb(MathHelper.clamp(hue, 0f, 0.999f), 0.75f, 1f) & 0xFFFFFF;
    }
}
