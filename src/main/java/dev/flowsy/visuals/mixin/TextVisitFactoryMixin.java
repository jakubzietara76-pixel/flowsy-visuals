package dev.flowsy.visuals.mixin;

import dev.flowsy.visuals.Config;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.TextVisitFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Name protect: podmienia twój nick w każdym rysowanym napisie (tylko na twoim ekranie). */
@Mixin(TextVisitFactory.class)
public abstract class TextVisitFactoryMixin {
    @ModifyVariable(method = "visitFormatted(Ljava/lang/String;ILnet/minecraft/text/Style;Lnet/minecraft/text/Style;Lnet/minecraft/text/CharacterVisitor;)Z",
            at = @At("HEAD"), argsOnly = true, index = 0)
    private static String flowsy$protect(String text) {
        Config c = Config.get();
        MinecraftClient client = MinecraftClient.getInstance();
        if (!c.enabled || !c.nameProtect || client == null || client.getSession() == null) return text;
        String real = client.getSession().getUsername();
        return real.isEmpty() || !text.contains(real) ? text : text.replace(real, c.fakeName);
    }
}
