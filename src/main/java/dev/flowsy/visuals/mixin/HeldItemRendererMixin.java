package dev.flowsy.visuals.mixin;

import dev.flowsy.visuals.Config;
import dev.flowsy.visuals.GlowProvider;
import dev.flowsy.visuals.ItemAnim;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
public abstract class HeldItemRendererMixin {
    @ModifyVariable(method = "renderFirstPersonItem", at = @At("HEAD"), argsOnly = true)
    private VertexConsumerProvider flowsy$glow(VertexConsumerProvider original, AbstractClientPlayerEntity player,
                                               float tickDelta, float pitch, Hand hand, float swingProgress,
                                               ItemStack item) {
        Config c = Config.get();
        if (!c.enabled || !c.itemGlow || item.isEmpty()) return original;
        return new GlowProvider(original, c.itemOutlineOnly && item.isIn(ItemTags.SWORDS));
    }

    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"))
    private void flowsy$before(AbstractClientPlayerEntity player, float tickDelta, float pitch, Hand hand,
                               float swingProgress, ItemStack item, float equipProgress, MatrixStack matrices,
                               VertexConsumerProvider vertexConsumers, int light, CallbackInfo ci) {
        Arm arm = hand == Hand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        matrices.push();
        ItemAnim.apply(matrices, item, swingProgress, arm == Arm.RIGHT ? 1 : -1,
                hand == Hand.MAIN_HAND ? 0 : 1,
                player.isUsingItem() && player.getActiveHand() == hand);
    }

    @Inject(method = "renderFirstPersonItem", at = @At("RETURN"))
    private void flowsy$after(AbstractClientPlayerEntity player, float tickDelta, float pitch, Hand hand,
                              float swingProgress, ItemStack item, float equipProgress, MatrixStack matrices,
                              VertexConsumerProvider vertexConsumers, int light, CallbackInfo ci) {
        matrices.pop();
        if (vertexConsumers instanceof GlowProvider glow) glow.flush();
    }
}
