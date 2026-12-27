package com.yajobs.tools;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;

public class TextScreen extends Panel {
    private static final int[] COLORS = {0xFFFFFFFF, 0xFFFFE066, 0xFF4FC3F7, 0xFFFF6B8B, 0xFF66DD77, 0xFFB085F5};
    private static int sel;
    private boolean moving;

    public TextScreen(Screen parent) {
        super("Ekran yazıları", parent);
        ph = 122;
    }

    public static void drawTexts(DrawContext c) {
        var tr = MinecraftClient.getInstance().textRenderer;
        for (var t : Config.INSTANCE.texts) {
            var m = c.getMatrices();
            m.pushMatrix();
            m.translate(t.x * c.getScaledWindowWidth(), t.y * c.getScaledWindowHeight());
            m.scale(t.scale, t.scale);
            c.drawTextWithShadow(tr, t.text, -tr.getWidth(t.text) / 2, -4, COLORS[Math.floorMod(t.color, COLORS.length)]);
            m.popMatrix();
        }
    }

    private static Config.Txt current() {
        var list = Config.INSTANCE.texts;
        if (list.isEmpty()) return null;
        sel = Math.floorMod(sel, list.size());
        return list.get(sel);
    }

    // Taşıma modunda panel gizlenir, sadece "Bitti" butonu kalır (yazının ters tarafında)
    @Override
    protected void init() {
        var t = current();
        if (moving && t != null) {
            button(width / 2 - 30, t.y > 0.5f ? 4 : height - 22, 60, () -> "Bitti", () -> { moving = false; clearAndInit(); });
        } else {
            moving = false;
            super.init();
        }
    }

    private void place(Click click) {
        var t = current();
        if (t == null) return;
        t.x = (float) Math.max(0, Math.min(1, click.x() / width));
        t.y = (float) Math.max(0, Math.min(1, click.y() / height));
    }

    @Override
    protected void build() {
        var list = Config.INSTANCE.texts;
        var t = current();
        int x = px + 10, q = (pw - 20) / 4;
        py = 8;
        button(x, py + 24, q - 2, () -> "Yeni ekle", () -> { list.add(new Config.Txt()); sel = list.size() - 1; clearAndInit(); });
        button(x + q, py + 24, q - 2, () -> "Sil", () -> { if (current() != null) list.remove(sel); clearAndInit(); });
        button(x + 2 * q, py + 24, q - 2, () -> "Önceki", () -> { sel--; clearAndInit(); });
        button(x + 3 * q, py + 24, q - 2, () -> "Sonraki", () -> { sel++; clearAndInit(); });
        if (t == null) return;
        field(x, py + 48, pw - 20, t.text, s -> t.text = s);
        button(x, py + 72, q - 2, () -> "Küçült", () -> t.scale = Math.max(0.5f, t.scale - 0.25f));
        button(x + q, py + 72, q - 2, () -> "Büyüt", () -> t.scale = Math.min(6f, t.scale + 0.25f));
        button(x + 2 * q, py + 72, q - 2, () -> "Renk", () -> t.color++);
        button(x + 3 * q, py + 72, q - 2, () -> "Taşı", () -> { moving = true; clearAndInit(); });
        label(() -> "Yazı " + (sel + 1) + "/" + list.size() + " - yerleştirmek için Taşı'ya bas", x, py + 100);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (super.mouseClicked(click, doubled)) return true;
        if (!moving) return false;
        place(click);
        return true;
    }

    @Override
    public boolean mouseDragged(Click click, double dx, double dy) {
        if (!moving) return super.mouseDragged(click, dx, dy);
        place(click);
        return true;
    }

    @Override
    public void close() {
        if (moving) { moving = false; clearAndInit(); } else super.close();
    }

    // Bulanıklık yok: yazının oyundaki hali net görünsün
    @Override
    public void renderBackground(DrawContext c, int mx, int my, float delta) {
        if (!moving) Ui.glass(c, px, py, pw, ph);
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        drawTexts(c);
        if (!moving) super.render(c, mx, my, delta);
        else for (var e : children())
            if (e instanceof net.minecraft.client.gui.Drawable d) d.render(c, mx, my, delta);
    }
}
