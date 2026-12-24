package dev.flowsy.visuals.gui;

import dev.flowsy.visuals.Config;
import dev.flowsy.visuals.Ui;
import dev.flowsy.visuals.Widgets;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/** Przeciąganie widgetów myszką. PPM przywraca domyślne pozycje. */
public final class HudEditScreen extends Screen {
    private Widgets.Widget held;
    private int offsetX, offsetY;

    public HudEditScreen() {
        super(Text.literal("FLOWSY HUD"));
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0x50000000);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        renderBackground(ctx, mouseX, mouseY, delta);
        Widgets.render(ctx, true);
        for (Widgets.Widget w : Widgets.ALL) {
            if (w.enabled()) Glass.rim(ctx, w.x - 2, w.y - 2, w.w + 4, w.h + 4, 8, 0xFFFFFFFF, 0x80FFFFFF);
        }
        Ui.centered(ctx, "Przeciągnij  •  Kółko: rozmiar  •  PPM: reset  •  ESC: zapisz", width / 2, height / 2, 0xFFFFFFFF);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 1) {
            Config.get().positions.clear();
            Config.get().scales.clear();
            return true;
        }
        for (int i = Widgets.ALL.size() - 1; i >= 0; i--) {
            Widgets.Widget w = Widgets.ALL.get(i);
            if (w.enabled() && mx >= w.x && mx < w.x + w.w && my >= w.y && my < w.y + w.h) {
                held = w;
                offsetX = (int) mx - w.x;
                offsetY = (int) my - w.y;
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        for (int i = Widgets.ALL.size() - 1; i >= 0; i--) {
            Widgets.Widget w = Widgets.ALL.get(i);
            if (w.enabled() && mx >= w.x && mx < w.x + w.w && my >= w.y && my < w.y + w.h) {
                w.resize(Math.signum(vertical));
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (held == null) return false;
        held.moveTo((int) mx - offsetX, (int) my - offsetY, width, height);
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        held = null;
        return true;
    }

    @Override
    public void removed() {
        Config.save();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
