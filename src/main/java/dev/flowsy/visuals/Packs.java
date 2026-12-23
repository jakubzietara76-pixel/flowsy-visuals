package dev.flowsy.visuals;

import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.ResourcePackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.resource.ResourcePackManager;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.ArrayList;

/** Wbudowane paczki tekstur mieczy, złotego jabłka i perły endu. */
public final class Packs {
    private static final String[] KEYS = {"neon", "crimson", "frost"};
    public static final String[] NAMES = {"Vanilla / inna paczka", "Neon", "Crimson", "Frost"};

    static void register() {
        FabricLoader.getInstance().getModContainer("flowsyvisuals").ifPresent(mod -> {
            for (int i = 0; i < KEYS.length; i++) {
                ResourceManagerHelper.registerBuiltinResourcePack(
                        Identifier.of("flowsyvisuals", "flowsy_" + KEYS[i]), mod,
                        Text.literal("FLOWSY " + NAMES[i + 1]), ResourcePackActivationType.NORMAL);
            }
        });
    }

    public static int current() {
        for (String id : MinecraftClient.getInstance().getResourcePackManager().getEnabledIds()) {
            for (int i = 0; i < KEYS.length; i++) {
                if (id.contains("flowsy_" + KEYS[i])) return i + 1;
            }
        }
        return 0;
    }

    public static void select(int index) {
        MinecraftClient client = MinecraftClient.getInstance();
        ResourcePackManager manager = client.getResourcePackManager();
        for (String id : new ArrayList<>(manager.getEnabledIds())) {
            if (id.contains("flowsy_")) manager.disable(id);
        }
        if (index > 0) {
            for (String id : new ArrayList<>(manager.getIds())) {
                if (id.contains("flowsy_" + KEYS[index - 1])) manager.enable(id);
            }
        }
        client.options.refreshResourcePacks(manager); // zapisuje wybór i przeładowuje tekstury
    }
}
