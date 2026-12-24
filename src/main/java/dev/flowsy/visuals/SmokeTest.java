package dev.flowsy.visuals;

import dev.flowsy.visuals.gui.FlowsyScreen;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.tutorial.TutorialStep;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.entity.passive.PigEntity;
import net.minecraft.resource.DataConfiguration;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.GameMode;
import net.minecraft.world.GameRules;
import net.minecraft.world.gen.GeneratorOptions;
import net.minecraft.world.gen.WorldPresets;
import net.minecraft.world.level.LevelInfo;
import org.spongepowered.asm.mixin.MixinEnvironment;

/** Test tylko na GitHubie: sprawdza mixiny, menu, tworzy świat i robi zrzuty ekranu. */
final class SmokeTest {
    private static int ticks, inWorld;

    static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.getOverlay() != null) return; // czekamy na załadowanie zasobów
            client.options.pauseOnLostFocus = false;
            if (client.world == null) menu(client);
            else world(client);
        });
    }

    private static void menu(MinecraftClient client) {
        ticks++;
        if (ticks == 5) {
            MixinEnvironment.getCurrentEnvironment().audit(); // ładuje wszystkie klasy z mixinami
            client.setScreen(new FlowsyScreen());
        }
        int step = ticks - 10;
        if (step >= 0 && step % 5 == 0 && step / 5 < FlowsyScreen.TABS.length
                && client.currentScreen instanceof FlowsyScreen screen) {
            screen.select(step / 5);
        }
        int end = FlowsyScreen.TABS.length * 5 + 10;
        if (step == end && client.currentScreen instanceof FlowsyScreen screen) screen.select(0);
        if (step == end + 20) shot(client, "menu");
        if (step == end + 30) {
            client.options.getViewDistance().setValue(4);
            client.createIntegratedServerLoader().createAndStart("smoke",
                    new LevelInfo("smoke", GameMode.SURVIVAL, false, Difficulty.EASY, true,
                            new GameRules(DataConfiguration.SAFE_MODE.enabledFeatures()), DataConfiguration.SAFE_MODE),
                    new GeneratorOptions(1L, false, false), WorldPresets::createDemoOptions, null);
        }
    }

    private static void world(MinecraftClient client) {
        IntegratedServer server = client.getServer();
        if (client.player == null || server == null) return;
        inWorld++;
        Config c = Config.get();
        if (inWorld == 60) {
            c.itemGlow = true;
            client.setScreen(null);
            run(server, "gamerule sendCommandFeedback false", "gamerule announceAdvancements false",
                    "time set noon", "gamemode survival @a", "tp @a ~ 120 ~ 0 25",
                    "execute at @p run fill ~-8 119 ~-8 ~8 119 ~10 grass_block",
                    "execute at @p run fill ~-8 120 ~-8 ~8 128 ~10 air",
                    "execute at @p run setblock ~1 120 ~2 gold_block",
                    "execute at @p run summon pig ~-1 120 ~3 {NoAI:1b}",
                    "item replace entity @a weapon.mainhand with diamond_sword",
                    "item replace entity @a armor.head with diamond_helmet",
                    "give @a golden_apple 8", "effect give @a speed 100 1");
        }
        if (inWorld == 90) {
            client.options.tutorialStep = TutorialStep.NONE;
            client.getTutorialManager().setStep(TutorialStep.NONE);
        }
        if (inWorld == 100) look(client, -31f, 22f);
        if (inWorld == 170) shot(client, "hud");
        if (inWorld == 180) look(client, 18f, 19f);
        if (inWorld == 200) {
            for (var e : client.world.getEntities()) {
                if (e instanceof PigEntity pig) WorldFx.crit(pig);
            }
        }
        if (inWorld == 205) shot(client, "fx");
        if (inWorld == 215) {
            c.storm = c.chinaHat = true;
            client.options.setPerspective(Perspective.THIRD_PERSON_BACK);
            run(server, "time set 13000");
            look(client, 0f, -8f);
        }
        if (inWorld == 260) client.player.jump();
        if (inWorld == 266) shot(client, "sky");
        if (inWorld == 270) {
            c.chinaHat = c.storm = false;
            c.mistFx = c.lightning = c.itemOutlineOnly = c.itemGlow = true;
            c.scales.put("bar", 1.3f);
            client.options.setPerspective(Perspective.FIRST_PERSON);
            run(server, "time set 18000", "effect give @a night_vision 100 0 true");
            look(client, 5f, 4f);
        }
        if (inWorld == 320) WorldFx.testLightning();
        if (inWorld == 321) shot(client, "mist");
        if (inWorld == 330) {
            System.out.println("FLOWSY_SMOKE_OK");
            client.scheduleStop();
        }
    }

    private static void look(MinecraftClient client, float yaw, float pitch) {
        client.player.setYaw(yaw);
        client.player.setPitch(pitch);
    }

    private static void run(IntegratedServer server, String... commands) {
        server.execute(() -> {
            for (String command : commands) {
                server.getCommandManager().executeWithPrefix(server.getCommandSource(), command);
            }
        });
    }

    private static void shot(MinecraftClient client, String name) {
        client.inGameHud.getChatHud().clear(false);
        client.getToastManager().clear();
        ScreenshotRecorder.saveScreenshot(client.runDirectory, name + ".png", client.getFramebuffer(), text -> {
        });
    }
}
