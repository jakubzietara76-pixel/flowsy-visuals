package dev.flowsy.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.MathHelper;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** Wykrywanie trafień, podświetlenie trafionych i eliminacje. */
public final class Effects {
    public static final String[] CRIT_NAMES = {"Gwiazdy", "Meteory", "Gwiazdy i meteory"};

    private static final Map<Integer, Tracked> TARGETS = new HashMap<>();
    private static final Map<Integer, Long> HIGHLIGHTS = new HashMap<>();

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
        if (client.world == null || client.player == null) {
            TARGETS.clear();
            HIGHLIGHTS.clear();
            return;
        }
        if (client.isPaused()) return;
        long now = System.currentTimeMillis();
        HIGHLIGHTS.values().removeIf(start -> now - start > 5000);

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
        if (c.highlight) HIGHLIGHTS.put(target.getId(), System.currentTimeMillis());
        if (c.hitMarker) Hud.hit(crit);
        if (c.strongPulse && strong) Hud.pulse(crit);
        if (c.itemKick) ItemAnim.kick(strong ? 1f : 0.45f);
        if (c.hitSound) {
            client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.ENTITY_ARROW_HIT_PLAYER, crit ? 1.6f : 1.1f));
        }
        if (crit && c.critEffects) {
            if (c.critText) Hud.crit();
            WorldFx.crit(target);
        }
    }

    private static void onKill(MinecraftClient client, LivingEntity target) {
        Config c = Config.get();
        if (!c.killEffect) return;
        if (c.killBanner) Hud.kill(target.getName().getString());
        if (c.killSound) client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.ENTITY_PLAYER_LEVELUP, 1.5f));
        WorldFx.kill(target);
    }

    /** Kolor podświetlenia i kwadratu: znajomi mają własny. */
    public static float hueFor(Entity entity, float normal) {
        Config c = Config.get();
        return entity instanceof PlayerEntity p && c.friends.contains(p.getGameProfile().getName()) ? c.friendHue : normal;
    }

    /** Siła podświetlenia 0..1; wygasa płynnie po trafieniu. */
    public static float highlight(Entity entity) {
        Config c = Config.get();
        if (!c.enabled || !c.highlight || entity == null) return 0f;
        Long start = HIGHLIGHTS.get(entity.getId());
        if (start == null) return 0f;
        float p = (System.currentTimeMillis() - start) / (c.highlightTime * 1000f);
        return p >= 1f ? 0f : 1f - p * p;
    }

    /** Barwa płynnie zmieniająca się w czasie, gdy cycle = true. */
    public static float cycled(float hue, boolean cycle) {
        if (!cycle) return hue;
        double turns = System.currentTimeMillis() / 1000.0 * Config.get().cycleSpeed;
        return (float) ((hue + turns) % 1.0);
    }

    public static int rgb(float hue) {
        return color(hue, 0.75f, 1f);
    }

    public static int color(float hue, float saturation, float value) {
        return MathHelper.hsvToRgb(MathHelper.clamp(hue, 0f, 0.999f),
                MathHelper.clamp(saturation, 0f, 1f), MathHelper.clamp(value, 0f, 1f)) & 0xFFFFFF;
    }
}
