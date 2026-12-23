package dev.flowsy.visuals.mixin;

import dev.flowsy.visuals.Config;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Spowolnienie lub przyspieszenie animacji machnięcia własnego gracza. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @Inject(method = "getHandSwingDuration", at = @At("RETURN"), cancellable = true)
    private void flowsy$swingDuration(CallbackInfoReturnable<Integer> cir) {
        Config c = Config.get();
        if (c.enabled && c.swingAnim && (Object) this == MinecraftClient.getInstance().player) {
            cir.setReturnValue(Math.max(1, Math.round(cir.getReturnValueI() * c.swingSlowdown)));
        }
    }
}
