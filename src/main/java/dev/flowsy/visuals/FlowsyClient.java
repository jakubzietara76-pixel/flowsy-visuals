package dev.flowsy.visuals;

import dev.flowsy.visuals.gui.FlowsyScreen;
import dev.flowsy.visuals.gui.HudEditScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.ActionResult;
import org.lwjgl.glfw.GLFW;

public final class FlowsyClient implements ClientModInitializer {
    static KeyBinding menuKey;

    @Override
    public void onInitializeClient() {
        Config.load();
        Packs.register();

        KeyBinding menu = menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.flowsyvisuals.menu", InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT, "category.flowsyvisuals"));

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient) Effects.onAttack(player, entity);
            return ActionResult.PASS; // nigdy nie zmieniamy samego ataku
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (menu.wasPressed()) {
                if (client.currentScreen == null) client.setScreen(new FlowsyScreen());
            }
            Effects.tick(client);
            WorldFx.tick(client);
        });

        HudRenderCallback.EVENT.register((ctx, counter) -> {
            if (!(MinecraftClient.getInstance().currentScreen instanceof HudEditScreen)) Widgets.render(ctx, false);
            Hud.render(ctx, counter);
        });
        // nasza nakładka zastępuje czarną ramkę bloku
        WorldRenderEvents.BLOCK_OUTLINE.register((context, outline) -> {
            Config c = Config.get();
            return !(c.enabled && c.blockOverlay);
        });
        WorldRenderEvents.AFTER_TRANSLUCENT.register(WorldFx::render);

        if (System.getenv("FLOWSY_SMOKE") != null) SmokeTest.register();
    }
}
