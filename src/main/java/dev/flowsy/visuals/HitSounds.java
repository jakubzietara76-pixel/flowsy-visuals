package dev.flowsy.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

/** Własne dźwięki trafienia i wyciszanie oryginalnych. */
public final class HitSounds {
    public static final String[] NAMES = {"Strzała", "Bubble", "Pop", "Smooth"};
    private static final String[] IDS = {"", "bubble", "pop", "smooth"};
    private static long attackAt;
    private static Vec3d attackPos = Vec3d.ZERO;

    static void attacked(Vec3d pos) {
        attackAt = System.currentTimeMillis();
        attackPos = pos;
    }

    public static void play(boolean crit) {
        Config c = Config.get();
        int type = Math.floorMod(c.hitSoundType, NAMES.length);
        SoundEvent sound = type == 0 ? SoundEvents.ENTITY_ARROW_HIT_PLAYER
                : SoundEvent.of(Identifier.of("flowsyvisuals", IDS[type]));
        float pitch = crit ? 1.35f : 1f;
        MinecraftClient.getInstance().getSoundManager()
                .play(PositionedSoundInstance.master(sound, pitch, c.hitSoundVolume));
    }

    /** Dźwięki ataku oraz okrzyk bólu atakowanego celu (tuż po ciosie). */
    public static boolean muted(SoundInstance sound) {
        Config c = Config.get();
        if (!c.enabled || !c.muteVanillaHits || !sound.getId().getNamespace().equals("minecraft")) return false;
        String path = sound.getId().getPath();
        if (path.startsWith("entity.player.attack.")) return true;
        return path.startsWith("entity.") && path.contains(".hurt")
                && System.currentTimeMillis() - attackAt < 800
                && attackPos.squaredDistanceTo(sound.getX(), sound.getY(), sound.getZ()) < 9;
    }
}
