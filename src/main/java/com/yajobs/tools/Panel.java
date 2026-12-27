package com.yajobs.tools;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import java.util.*;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Canlı, Yazılar ve Bilgi ekranlarının ortak cam paneli. */
public abstract class Panel extends Screen {
    protected final Screen parent;
    protected int px, py, pw = 300, ph = 220;
    private record Label(Supplier<String> text, int x, int y) {}
    private final List<Label> labels = new ArrayList<>();

    protected Panel(String title, Screen parent) {
        super(Text.literal(title));
        this.parent = parent;
    }

    @Override
    protected void init() {
        labels.clear();
        pw = Math.min(300, width - 12);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        build();
        button(px + pw - 52, py + 4, 44, () -> "Geri", this::close);
    }

    protected abstract void build();

    protected void button(int x, int y, int w, Supplier<String> s, Runnable r) {
        addDrawableChild(new Ui.Button(x, y, w, 18, s, r));
    }

    protected void label(Supplier<String> s, int x, int y) { labels.add(new Label(s, x, y)); }

    protected void field(int x, int y, int w, String value, Consumer<String> save) {
        var f = new TextFieldWidget(textRenderer, x, y, w, 18, Text.empty());
        f.setMaxLength(100);
        f.setText(value);
        f.setChangedListener(save);
        addDrawableChild(f);
    }

    @Override
    public void renderBackground(DrawContext c, int mx, int my, float delta) {
        super.renderBackground(c, mx, my, delta);
        Ui.glass(c, px, py, pw, ph);
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        super.render(c, mx, my, delta);
        c.drawTextWithShadow(textRenderer, title, px + 10, py + 9, 0xFF9FE3FF);
        for (var l : labels) c.drawTextWithShadow(textRenderer, l.text.get(), l.x, l.y, 0xFFD8EEFF);
    }

    @Override public void close() { Config.INSTANCE.save(); client.setScreen(parent); }
    @Override public boolean shouldPause() { return false; }
}
