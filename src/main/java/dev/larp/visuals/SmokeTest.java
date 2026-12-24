package dev.larp.visuals;

import dev.larp.visuals.gui.LarpScreen;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.tutorial.TutorialStep;
import net.minecraft.client.util.ScreenshotRecorder;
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
            client.setScreen(new LarpScreen());
        }
        int step = ticks - 10;
        if (step >= 0 && step % 5 == 0 && step / 5 < LarpScreen.TABS.length
                && client.currentScreen instanceof LarpScreen screen) {
            screen.select(step / 5);
        }
        int end = LarpScreen.TABS.length * 5 + 10;
        if (step == end && client.currentScreen instanceof LarpScreen screen) {
            Config.get().language = 1;
            screen.select(2);
        }
        if (step == end + 20) shot(client, "menu");
        if (step >= end + 24 && step <= end + 28 && step % 2 == 0) {
            Config.get().hitSoundType = 1 + (step - end - 24) / 2;
            HitSounds.play(false);
        }
        if (step == end + 35) {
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
            client.setScreen(null);
            c.wings = c.hat = true;
            run(server, "gamerule sendCommandFeedback false", "gamerule announceAdvancements false",
                    "time set noon", "tp @a ~ 120 ~ 0 25",
                    "execute at @p run fill ~-8 119 ~-8 ~8 119 ~10 grass_block",
                    "execute at @p run fill ~-8 120 ~-8 ~8 128 ~10 air");
        }
        if (inWorld == 90) {
            client.options.tutorialStep = TutorialStep.NONE;
            client.getTutorialManager().setStep(TutorialStep.NONE);
            client.options.setPerspective(Perspective.THIRD_PERSON_BACK);
            look(client, 0f, 12f);
        }
        if (inWorld == 170) shot(client, "wings");
        if (inWorld == 180) {
            c.wingStyle = 1;
            c.wingHue = 0f;
            c.hatStyle = 2;
            c.bannerScale = 1.4f;
            client.options.setPerspective(Perspective.THIRD_PERSON_FRONT);
        }
        if (inWorld == 200) Hud.kill("Notch_PL");
        if (inWorld == 216) shot(client, "kill");
        if (inWorld == 250) {
            System.out.println("LARP_SMOKE_OK");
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
