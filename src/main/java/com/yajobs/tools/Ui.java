package com.yajobs.tools;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.text.Text;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

public final class Ui {
    public static void round(DrawContext c, int x, int y, int w, int h, int r, int color) {
        for (int i = 0; i < r; i++) {
            double d = r - i - 0.5;
            int in = r - (int) Math.round(Math.sqrt(r * r - d * d));
            c.fill(x + in, y + i, x + w - in, y + i + 1, color);
            c.fill(x + in, y + h - 1 - i, x + w - in, y + h - i, color);
        }
        c.fill(x, y + r, x + w, y + h - r, color);
    }

    /** Liquid glass: yarı saydam gövde, üstte ışık yansıması, ince parlak kenar. */
    public static void glass(DrawContext c, int x, int y, int w, int h) {
        int r = Math.min(8, h / 2);
        round(c, x, y, w, h, r, 0x40BFE6FF);
        round(c, x + 1, y + 1, w - 2, h - 2, r - 1, 0xA0101828);
        c.fillGradient(x + r, y + 1, x + w - r, y + h / 3, 0x30FFFFFF, 0x00FFFFFF);
        c.fill(x + r, y + 1, x + w - r, y + 2, 0x70FFFFFF);
    }

    public static class Button extends ClickableWidget {
        private final Supplier<String> label;
        private final Runnable action;
        public BooleanSupplier selected = () -> false;
        private float glow;

        public Button(int x, int y, int w, int h, Supplier<String> label, Runnable action) {
            super(x, y, w, h, Text.empty());
            this.label = label;
            this.action = action;
        }

        @Override
        protected void renderWidget(DrawContext c, int mx, int my, float delta) {
            String s = label.get();
            if (s.isEmpty()) return;
            glow += ((isHovered() || selected.getAsBoolean() ? 1 : 0) - glow) * 0.25f;
            int r = Math.min(6, height / 2);
            round(c, getX(), getY(), width, height, r, ((int) (0x28 + glow * 0x50) << 24) | 0x7FD4FF);
            c.fill(getX() + r, getY(), getX() + width - r, getY() + 1, 0x60FFFFFF);
            var tr = MinecraftClient.getInstance().textRenderer;
            c.drawCenteredTextWithShadow(tr, tr.trimToWidth(s, width - 6),
                    getX() + width / 2, getY() + (height - 8) / 2, 0xFFFFFFFF);
        }

        @Override
        public void onClick(Click click, boolean doubled) {
            if (!label.get().isEmpty()) action.run();
        }

        @Override
        protected void appendClickableNarrations(NarrationMessageBuilder builder) {}
    }
}
