package dev.larp.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Napisy czcionką Poppins. */
public final class Ui {
    private static final Style STYLE = Style.EMPTY.withFont(Identifier.of("larpvisuals", "ui"));

    public static Text text(String value) {
        return Text.literal(Lang.tr(value)).setStyle(STYLE);
    }

    public static int width(String value) {
        return MinecraftClient.getInstance().textRenderer.getWidth(text(value));
    }

    public static void draw(DrawContext ctx, String value, int x, int y, int color) {
        ctx.drawText(MinecraftClient.getInstance().textRenderer, text(value), x, y, color, true);
    }

    public static void centered(DrawContext ctx, String value, int x, int y, int color) {
        draw(ctx, value, x - width(value) / 2, y, color);
    }
}
