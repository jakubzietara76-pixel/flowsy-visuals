package dev.flowsy.visuals.mixin;

import dev.flowsy.visuals.Config;
import dev.flowsy.visuals.Effects;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Świecący obrys trafionej postaci (tylko po stronie klienta). */
@Mixin(Entity.class)
public abstract class EntityMixin {
    @Inject(method = "isGlowing", at = @At("RETURN"), cancellable = true)
    private void flowsy$glow(CallbackInfoReturnable<Boolean> cir) {
        if (flowsy$active()) cir.setReturnValue(true);
    }

    @Inject(method = "getTeamColorValue", at = @At("RETURN"), cancellable = true)
    private void flowsy$glowColor(CallbackInfoReturnable<Integer> cir) {
        if (flowsy$active()) cir.setReturnValue(Effects.rgb(Effects.hueFor((Entity) (Object) this, Config.get().hitHue)));
    }

    private boolean flowsy$active() {
        Entity self = (Entity) (Object) this;
        if (!self.getWorld().isClient || !Config.get().highlightOutline || Effects.highlight(self) <= 0f) return false;
        // bez podświetlania przez ściany
        var player = MinecraftClient.getInstance().player;
        return player != null && player.canSee(self);
    }
}
