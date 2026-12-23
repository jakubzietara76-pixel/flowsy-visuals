package dev.flowsy.visuals.mixin;

import dev.flowsy.visuals.Config;
import dev.flowsy.visuals.Effects;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Własny kolor nieba. */
@Mixin(ClientWorld.class)
public abstract class ClientWorldMixin {
    @Inject(method = "getSkyColor", at = @At("RETURN"), cancellable = true)
    private void flowsy$sky(Vec3d cameraPos, float tickDelta, CallbackInfoReturnable<Integer> cir) {
        Config c = Config.get();
        if (c.enabled && c.customSky) {
            cir.setReturnValue(0xFF000000 | Effects.color(Effects.cycled(c.skyHue, c.colorCycle), c.skySat, c.skyVal));
        }
    }
}
