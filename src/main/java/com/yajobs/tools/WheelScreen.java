package com.yajobs.tools;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public class WheelScreen extends Screen {
    private static final int[] COLORS = {0xE04FC3F7, 0xE07E57C2, 0xE0EC407A, 0xE0FFA726, 0xE066BB6A};
    private final Screen parent;

    public WheelScreen(Screen parent) {
        super(Text.literal("Çark"));
        this.parent = parent;
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        super.render(c, mx, my, delta);
        int n = State.wheel.size();
        if (n == 0) return;
        int cx = width / 2, cy = height / 2, r = Math.min(100, height / 2 - 28);
        double seg = Math.PI * 2 / n;
        double t = Math.min(1, (System.currentTimeMillis() - State.spinStart) / (double) State.SPIN_MS);
        double target = Math.PI * 2 * 6 - Math.PI / 2 - (State.winnerIndex + 0.5) * seg;
        double rot = target * (1 - Math.pow(1 - t, 3));

        for (int y = -r; y < r; y++) {
            int half = (int) Math.sqrt(r * r - (y + 0.5) * (y + 0.5));
            int start = -half, last = -1;
            for (int x = -half; x <= half; x++) {
                int i = -1;
                if (x < half) {
                    double a = (Math.atan2(y + 0.5, x + 0.5) - rot) % (Math.PI * 2);
                    if (a < 0) a += Math.PI * 2;
                    i = Math.min(n - 1, (int) (a / seg));
                }
                if (i != last) {
                    if (last >= 0) {
                        int col = last == n - 1 && n % COLORS.length == 1 ? 1 : last % COLORS.length;
                        c.fill(cx + start, cy + y, cx + x, cy + y + 1, COLORS[col]);
                    }
                    start = x;
                    last = i;
                }
            }
        }
        if (n <= 40) for (int i = 0; i < n; i++) {
            var m = c.getMatrices();
            m.pushMatrix();
            m.translate(cx, cy);
            m.rotate((float) (rot + (i + 0.5) * seg));
            c.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(State.wheel.get(i), r - 30), 24, -4, 0xFFFFFFFF);
            m.popMatrix();
        }
        Ui.round(c, cx - 10, cy - 10, 20, 20, 10, 0xFFEAF8FF);
        for (int i = 0; i < 10; i++)
            c.fill(cx - 7 + i * 7 / 10, cy - r - 8 + i, cx + 7 - i * 7 / 10, cy - r - 7 + i, 0xFFFFFFFF);
        String s = t >= 1 ? "Kazanan: " + State.wheel.get(State.winnerIndex) : "Çark dönüyor...";
        int w = textRenderer.getWidth(s) + 20;
        Ui.glass(c, cx - w / 2, cy + r + 6, w, 18);
        c.drawCenteredTextWithShadow(textRenderer, s, cx, cy + r + 11, 0xFFFFE066);
    }

    @Override public void close() { client.setScreen(parent); }
    @Override public boolean shouldPause() { return false; }
}
