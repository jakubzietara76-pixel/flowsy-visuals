package dev.flowsy.visuals.mixin;

import dev.flowsy.visuals.Config;
import dev.flowsy.visuals.Effects;
import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.render.BackgroundRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.Fog;
import net.minecraft.client.world.ClientWorld;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Własny kolor mgły (nie zmienia wody ani lawy i nie zwiększa widoczności). */
@Mixin(BackgroundRenderer.class)
public abstract class BackgroundRendererMixin {
    /** Gęstsza mgła: tylko skraca widoczność, nigdy jej nie wydłuża. */
    @Inject(method = "applyFog", at = @At("RETURN"), cancellable = true)
    private static void flowsy$mist(Camera camera, BackgroundRenderer.FogType type, Vector4f color, float viewDistance,
                                    boolean thick, float tickDelta, CallbackInfoReturnable<Fog> cir) {
        Config c = Config.get();
        if (!c.enabled || !c.mist || type != BackgroundRenderer.FogType.FOG_TERRAIN
                || camera.getSubmersionType() != CameraSubmersionType.NONE) return;
        Fog fog = cir.getReturnValue();
        float end = Math.min(fog.end(), Math.max(16f, viewDistance * c.mistDistance));
        float start = Math.min(fog.start(), end * 0.15f);
        cir.setReturnValue(new Fog(start, end, fog.shape(), fog.red(), fog.green(), fog.blue(), fog.alpha()));
    }

    @Inject(method = "getFogColor", at = @At("RETURN"), cancellable = true)
    private static void flowsy$fog(Camera camera, float tickDelta, ClientWorld world, int viewDistance,
                                   float skyDarkness, CallbackInfoReturnable<Vector4f> cir) {
        Config c = Config.get();
        if (!c.enabled || !c.customFog || camera.getSubmersionType() != CameraSubmersionType.NONE) return;
        int rgb = Effects.color(Effects.cycled(c.fogHue, c.colorCycle), c.fogSat, c.fogVal);
        cir.setReturnValue(new Vector4f(((rgb >> 16) & 255) / 255f, ((rgb >> 8) & 255) / 255f,
                (rgb & 255) / 255f, cir.getReturnValue().w));
    }
}
