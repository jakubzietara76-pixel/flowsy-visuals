package dev.flowsy.visuals.mixin;

import dev.flowsy.visuals.Config;
import dev.flowsy.visuals.Effects;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Barwi model trafionej postaci na wybrany kolor. */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
    @Unique
    private float flowsy$strength;
    @Unique
    private float flowsy$hue;

    @Inject(method = "updateRenderState(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;F)V",
            at = @At("TAIL"))
    private void flowsy$remember(LivingEntity entity, LivingEntityRenderState state, float tickDelta, CallbackInfo ci) {
        flowsy$strength = Config.get().highlightFill ? Effects.highlight(entity) * Config.get().highlightStrength : 0f;
        flowsy$hue = Effects.hueFor(entity, Config.get().hitHue);
        if (flowsy$strength > 0f) state.hurt = false; // nasz kolor zamiast czerwonego mignięcia
    }

    @Inject(method = "getMixColor", at = @At("RETURN"), cancellable = true)
    private void flowsy$tint(LivingEntityRenderState state, CallbackInfoReturnable<Integer> cir) {
        if (flowsy$strength <= 0f || cir.getReturnValueI() != -1) return;
        int rgb = Effects.rgb(flowsy$hue);
        int out = 0xFF000000;
        for (int shift = 0; shift <= 16; shift += 8) {
            int channel = (rgb >> shift) & 255;
            out |= Math.round(255 + (channel - 255) * flowsy$strength) << shift;
        }
        cir.setReturnValue(out);
    }
}
