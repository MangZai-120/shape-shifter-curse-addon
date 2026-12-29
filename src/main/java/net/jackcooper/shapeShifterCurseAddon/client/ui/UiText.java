package net.jackcooper.shapeShifterCurseAddon.client.ui;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;

/** Layout for short labels and longer, wrapped tooltips. */
public final class UiText {
    private UiText() {}

    public static void draw(DrawContext context, TextRenderer font, Text text, int x, int y,
                            int maxWidth, int color, boolean shadow) {
        drawLabel(context, font, text, x, y, maxWidth, color, shadow, false);
    }

    public static void drawCentered(DrawContext context, TextRenderer font, Text text, int centerX, int y,
                                    int maxWidth, int color, boolean shadow) {
        drawLabel(context, font, text, centerX, y, maxWidth, color, shadow, true);
    }

    public static void tooltip(DrawContext context, TextRenderer font, Text text, int mouseX, int mouseY) {
        tooltip(context, font, List.of(text), mouseX, mouseY);
    }

    public static void tooltip(DrawContext context, TextRenderer font, List<Text> lines, int mouseX, int mouseY) {
        int width = Math.max(1, Math.min(260, context.getScaledWindowWidth() - 24));
        List<OrderedText> wrapped = new ArrayList<>();
        for (Text line : lines) wrapped.addAll(font.wrapLines(line, width));
        context.drawOrderedTooltip(font, wrapped, mouseX, mouseY);
    }

    private static void drawLabel(DrawContext context, TextRenderer font, Text text, int x, int y,
                                  int maxWidth, int color, boolean shadow, boolean centered) {
        if (maxWidth <= 0) return;
        int width = font.getWidth(text) + (shadow ? 1 : 0);
        if (width <= maxWidth) {
            context.drawText(font, text, centered ? x - width / 2 : x, y, color, shadow);
            return;
        }
        float scale = (float) maxWidth / width;
        var matrices = context.getMatrices();
        matrices.push();
        matrices.translate(centered ? x - maxWidth / 2 : x, y + font.fontHeight * (1 - scale) / 2, 0);
        matrices.scale(scale, scale, 1);
        context.drawText(font, text, 0, 0, color, shadow);
        matrices.pop();
    }
}
