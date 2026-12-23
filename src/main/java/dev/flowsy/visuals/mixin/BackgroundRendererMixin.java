package dev.flowsy.visuals.mixin;

import dev.flowsy.visuals.Config;
import dev.flowsy.visuals.Effects;
import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.render.BackgroundRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.world.ClientWorld;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Własny kolor mgły (nie zmienia wody ani lawy i nie zwiększa widoczności). */
@Mixin(BackgroundRenderer.class)
public abstract class BackgroundRendererMixin {
    @Inject(method = "getFogColor", at = @At("RETURN"), cancellable = true)
    private static void flowsy$fog(Camera camera, float tickDelta, ClientWorld world, int viewDistance,
                                   float skyDarkness, CallbackInfoReturnable<Vector4f> cir) {
        Config c = Config.get();
        if (!c.enabled || !c.customFog || camera.getSubmersionType() != CameraSubmersionType.NONE) return;
        int rgb = Effects.color(c.fogHue, c.fogSat, c.fogVal);
        cir.setReturnValue(new Vector4f(((rgb >> 16) & 255) / 255f, ((rgb >> 8) & 255) / 255f,
                (rgb & 255) / 255f, cir.getReturnValue().w));
    }
}
