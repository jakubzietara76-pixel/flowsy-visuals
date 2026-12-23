package dev.flowsy.visuals;

import dev.flowsy.visuals.gui.FlowsyScreen;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import org.spongepowered.asm.mixin.MixinEnvironment;

/** Test uruchamiany tylko na GitHubie: sprawdza mixiny i otwiera każdą zakładkę menu. */
final class SmokeTest {
    private static int ticks;

    static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.getOverlay() != null) return; // czekamy na załadowanie zasobów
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
            if (step == FlowsyScreen.TABS.length * 5 + 5) {
                if (client.currentScreen instanceof FlowsyScreen) System.out.println("FLOWSY_SMOKE_OK");
                client.scheduleStop();
            }
        });
    }
}
