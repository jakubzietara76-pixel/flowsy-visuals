package dev.larp.visuals;

import dev.larp.visuals.gui.Glass;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;

/** Przesuwane okienka na ekranie. Pozycja to ułamek wolnego miejsca, więc nie wypadają poza ekran. */
public final class Widgets {
    private static final Identifier LOGO = Identifier.of("larpvisuals", "icon.png");
    private static final Deque<Long> LEFT = new ArrayDeque<>(), RIGHT = new ArrayDeque<>();
    private static boolean leftDown, rightDown;

    public interface Painter {
        /** Rysuje w punkcie (0,0) i zwraca {szerokość, wysokość}; przy ctx == null tylko mierzy. */
        int[] paint(DrawContext ctx, MinecraftClient client);
    }

    public static final class Widget {
        public final String id;
        private final float defaultX, defaultY;
        private final BooleanSupplier enabled;
        private final Painter painter;
        public int x, y, w, h;

        public float scale() {
            Config c = Config.get();
            return Math.max(0.4f, Math.min(3f, c.widgetScale * c.scales.getOrDefault(id, 1f)));
        }

        public void resize(double step) {
            Config c = Config.get();
            float next = c.scales.getOrDefault(id, 1f) + (float) step * 0.1f;
            c.scales.put(id, Math.max(0.5f, Math.min(2.5f, next)));
        }

        private Widget(String id, float x, float y, BooleanSupplier enabled, Painter painter) {
            this.id = id;
            this.defaultX = x;
            this.defaultY = y;
            this.enabled = enabled;
            this.painter = painter;
        }

        public boolean enabled() {
            return enabled.getAsBoolean();
        }

        public void moveTo(int newX, int newY, int screenW, int screenH) {
            Config.get().positions.put(id, new float[]{
                    clamp(newX / (float) Math.max(1, screenW - w)),
                    clamp(newY / (float) Math.max(1, screenH - h))});
        }
    }

    public static final List<Widget> ALL = List.of(
            new Widget("bar", 0.5f, 0.01f, () -> Config.get().wBar, Widgets::bar),
            new Widget("keys", 0.01f, 0.36f, () -> Config.get().wHotkeys, Widgets::hotkeys),
            new Widget("potions", 0.01f, 0.13f, () -> Config.get().wPotions, Widgets::potions),
            new Widget("inventory", 0.99f, 0.36f, () -> Config.get().wInventory, Widgets::inventory),
            new Widget("armor", 0.99f, 0.68f, () -> Config.get().wArmor, Widgets::armor),
            new Widget("info", 0.01f, 0.95f, () -> Config.get().wInfo, Widgets::info),
            new Widget("keystrokes", 0.2f, 0.62f, () -> Config.get().wKeystrokes, Widgets::keystrokes),
            new Widget("target", 0.72f, 0.84f, () -> Config.get().wTarget, Widgets::target));

    public static void render(DrawContext ctx, boolean editing) {
        Config c = Config.get();
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || (!editing && (!c.enabled || client.options.hudHidden
                || client.getDebugHud().shouldShowDebugHud()))) return;
        clicks(client);
        int sw = ctx.getScaledWindowWidth(), sh = ctx.getScaledWindowHeight();
        for (Widget widget : ALL) {
            if (!widget.enabled()) continue;
            int[] size = widget.painter.paint(null, client);
            float scale = widget.scale();
            widget.w = Math.round(size[0] * scale);
            widget.h = Math.round(size[1] * scale);
            float[] p = c.positions.get(widget.id);
            widget.x = Math.round((p == null ? widget.defaultX : p[0]) * Math.max(0, sw - widget.w));
            widget.y = Math.round((p == null ? widget.defaultY : p[1]) * Math.max(0, sh - widget.h));
            ctx.getMatrices().push();
            ctx.getMatrices().translate(widget.x, widget.y, 0);
            ctx.getMatrices().scale(scale, scale, 1f);
            widget.painter.paint(ctx, client);
            ctx.getMatrices().pop();
        }
    }

    // ---------- poszczególne widgety ----------

    private static void box(DrawContext ctx, int w, int h) {
        Config c = Config.get();
        Glass.panel(ctx, 0, 0, w, h, 7, Hud.argb(c.widgetAlpha, 0x11131F), 0f);
    }

    private static void title(DrawContext ctx, String text, int w) {
        Ui.centered(ctx, text, w / 2, 4, 0xFFFFFFFF);
        int accent = 0xFF000000 | Effects.rgb(Config.get().uiHue);
        Glass.fill(ctx, w / 2f - 14, 15, 28, 1.5f, 0.7f, accent, accent);
    }

    private static int[] bar(DrawContext ctx, MinecraftClient client) {
        String name = client.player.getGameProfile().getName();
        String fps = client.getCurrentFps() + " FPS";
        int brand = Ui.width("LARP VISUALS"), nameW = Ui.width(name), fpsW = Ui.width(fps);
        int w = 22 + brand + 12 + 18 + nameW + 12 + fpsW + 8;
        if (ctx != null) {
            box(ctx, w, 20);
            int accent = 0xFF000000 | Effects.rgb(Config.get().uiHue);
            ctx.drawTexture(RenderLayer::getGuiTextured, LOGO, 5, 4, 0, 0, 12, 12, 12, 12);
            Ui.draw(ctx, "LARP VISUALS", 21, 6, accent);
            int x = 21 + brand + 6;
            ctx.fill(x, 5, x + 1, 15, 0x60FFFFFF);
            PlayerSkinDrawer.draw(ctx, client.player.getSkinTextures(), x + 6, 4, 12);
            Ui.draw(ctx, name, x + 22, 6, 0xFFFFFFFF);
            x += 22 + nameW + 6;
            ctx.fill(x, 5, x + 1, 15, 0x60FFFFFF);
            Ui.draw(ctx, fps, x + 6, 6, 0xFFDDE2F5);
        }
        return new int[]{w, 20};
    }

    private static int[] hotkeys(DrawContext ctx, MinecraftClient client) {
        String[][] lines = {
                {"Menu", LarpClient.menuKey.getBoundKeyLocalizedText().getString()},
                {"Perspektywa", client.options.togglePerspectiveKey.getBoundKeyLocalizedText().getString()},
                {"Ekwipunek", client.options.inventoryKey.getBoundKeyLocalizedText().getString()}};
        int w = 110;
        for (String[] l : lines) w = Math.max(w, Ui.width(l[0]) + Ui.width(l[1]) + 30);
        int h = 22 + lines.length * 11;
        if (ctx != null) {
            box(ctx, w, h);
            title(ctx, "Skróty", w);
            int y = 20;
            for (String[] l : lines) {
                Ui.draw(ctx, l[0], 8, y, 0xFFE4E7F5);
                Ui.draw(ctx, l[1], w - 8 - Ui.width(l[1]), y, 0xFF9FB4FF);
                y += 11;
            }
        }
        return new int[]{w, h};
    }

    private static int[] potions(DrawContext ctx, MinecraftClient client) {
        List<StatusEffectInstance> effects = new ArrayList<>(client.player.getStatusEffects());
        int w = 100;
        List<String[]> lines = new ArrayList<>();
        for (StatusEffectInstance e : effects) {
            String name = I18n.translate(e.getEffectType().value().getTranslationKey());
            if (e.getAmplifier() > 0) name += " " + (e.getAmplifier() + 1);
            int s = e.getDuration() / 20;
            String time = e.isInfinite() ? "∞" : String.format(Locale.ROOT, "%d:%02d", s / 60, s % 60);
            lines.add(new String[]{name, time});
            w = Math.max(w, Ui.width(name) + Ui.width(time) + 36);
        }
        int h = 22 + Math.max(1, lines.size()) * 12;
        if (ctx != null) {
            box(ctx, w, h);
            title(ctx, "Mikstury", w);
            if (lines.isEmpty()) Ui.centered(ctx, "brak", w / 2, 20, 0xFF9AA0B8);
            for (int i = 0; i < lines.size(); i++) {
                int y = 20 + i * 12;
                ctx.drawSpriteStretched(RenderLayer::getGuiTextured,
                        client.getStatusEffectSpriteManager().getSprite(effects.get(i).getEffectType()), 6, y - 1, 10, 10);
                Ui.draw(ctx, lines.get(i)[0], 20, y, 0xFFE4E7F5);
                Ui.draw(ctx, lines.get(i)[1], w - 8 - Ui.width(lines.get(i)[1]), y, 0xFF9FB4FF);
            }
        }
        return new int[]{w, h};
    }

    private static int[] inventory(DrawContext ctx, MinecraftClient client) {
        int w = 9 * 18 + 8, h = 3 * 18 + 22;
        if (ctx != null) {
            box(ctx, w, h);
            title(ctx, "Ekwipunek", w);
            for (int i = 0; i < 27; i++) {
                ItemStack stack = client.player.getInventory().getStack(9 + i);
                int x = 5 + (i % 9) * 18, y = 19 + (i / 9) * 18;
                ctx.fill(x, y, x + 16, y + 16, 0x18FFFFFF);
                ctx.drawItem(stack, x, y);
                ctx.drawStackOverlay(client.textRenderer, stack, x, y);
            }
        }
        return new int[]{w, h};
    }

    private static int[] armor(DrawContext ctx, MinecraftClient client) {
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
                EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND};
        int w = slots.length * 22 + 6, h = 30;
        if (ctx != null) {
            box(ctx, w, h);
            for (int i = 0; i < slots.length; i++) {
                ItemStack stack = client.player.getEquippedStack(slots[i]);
                int x = 6 + i * 22;
                ctx.drawItem(stack, x, 4);
                ctx.drawStackOverlay(client.textRenderer, stack, x, 4);
                if (stack.isDamageable()) {
                    int left = Math.round(100f * (stack.getMaxDamage() - stack.getDamage()) / stack.getMaxDamage());
                    ctx.getMatrices().push();
                    ctx.getMatrices().translate(x + 8, 21, 0);
                    ctx.getMatrices().scale(0.75f, 0.75f, 1f);
                    Ui.centered(ctx, left + "%", 0, 0, 0xFFC3C8DC);
                    ctx.getMatrices().pop();
                }
            }
        }
        return new int[]{w, h};
    }

    private static int[] info(DrawContext ctx, MinecraftClient client) {
        PlayerEntity p = client.player;
        PlayerListEntry entry = client.getNetworkHandler() == null ? null
                : client.getNetworkHandler().getPlayerListEntry(p.getUuid());
        double speed = Math.hypot(p.getX() - p.prevX, p.getZ() - p.prevZ) * 20;
        String[] lines = {
                String.format(Locale.ROOT, "XYZ: %d, %d, %d", p.getBlockX(), p.getBlockY(), p.getBlockZ()),
                String.format(Locale.ROOT, Lang.tr("Prędkość: %.1f b/s"), speed),
                "Ping: " + (entry == null ? 0 : entry.getLatency()) + " ms"};
        int w = 90;
        for (String l : lines) w = Math.max(w, Ui.width(l) + 14);
        int h = 8 + lines.length * 11;
        if (ctx != null) {
            box(ctx, w, h);
            for (int i = 0; i < lines.length; i++) Ui.draw(ctx, lines[i], 7, 5 + i * 11, 0xFFE4E7F5);
        }
        return new int[]{w, h};
    }

    private static void clicks(MinecraftClient client) {
        long now = System.currentTimeMillis();
        boolean l = client.options.attackKey.isPressed(), r = client.options.useKey.isPressed();
        if (l && !leftDown) LEFT.add(now);
        if (r && !rightDown) RIGHT.add(now);
        leftDown = l;
        rightDown = r;
        while (!LEFT.isEmpty() && now - LEFT.peek() > 1000) LEFT.poll();
        while (!RIGHT.isEmpty() && now - RIGHT.peek() > 1000) RIGHT.poll();
    }

    private static int[] keystrokes(DrawContext ctx, MinecraftClient client) {
        int w = 64, h = 84;
        if (ctx != null) {
            var o = client.options;
            key(ctx, "W", 22, 0, 20, o.forwardKey.isPressed());
            key(ctx, "A", 0, 22, 20, o.leftKey.isPressed());
            key(ctx, "S", 22, 22, 20, o.backKey.isPressed());
            key(ctx, "D", 44, 22, 20, o.rightKey.isPressed());
            key(ctx, Lang.tr("LPM") + " " + LEFT.size(), 0, 44, 31, o.attackKey.isPressed());
            key(ctx, Lang.tr("PPM") + " " + RIGHT.size(), 33, 44, 31, o.useKey.isPressed());
            key(ctx, "SPACJA", 0, 66, 64, o.jumpKey.isPressed());
        }
        return new int[]{w, h};
    }

    private static void key(DrawContext ctx, String text, int x, int y, int w, boolean down) {
        Config c = Config.get();
        int tint = down ? 0xD0000000 | Effects.rgb(c.uiHue) : Hud.argb(c.widgetAlpha, 0x11131F);
        Glass.panel(ctx, x, y, w, 20, 6, tint, down ? 1f : 0f);
        Ui.centered(ctx, text, x + w / 2, y + 6, 0xFFFFFFFF);
    }

    private static int[] target(DrawContext ctx, MinecraftClient client) {
        int w = 130, h = 36;
        if (ctx != null) {
            // w edytorze bez celu pokazujemy samego siebie jako podgląd
            LivingEntity e = client.targetedEntity instanceof LivingEntity l ? l
                    : client.currentScreen != null ? client.player : null;
            if (e != null) {
                box(ctx, w, h);
                int x = 8;
                if (e instanceof AbstractClientPlayerEntity player) {
                    PlayerSkinDrawer.draw(ctx, player.getSkinTextures(), 6, 6, 24);
                    x = 36;
                }
                Ui.draw(ctx, e.getName().getString(), x, 7, 0xFFFFFFFF);
                float hp = Math.max(0, Math.min(1, e.getHealth() / e.getMaxHealth()));
                Glass.fill(ctx, x, 22, w - x - 8, 6, 3, 0x90404662, 0x90404662);
                int accent = 0xFF000000 | Effects.rgb(Config.get().uiHue);
                Glass.fill(ctx, x, 22, Math.max(6, (w - x - 8) * hp), 6, 3, accent, accent);
            }
        }
        return new int[]{w, h};
    }

    private static float clamp(float v) {
        return Math.max(0f, Math.min(1f, v));
    }
}
