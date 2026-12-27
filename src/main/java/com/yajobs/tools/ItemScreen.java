package com.yajobs.tools;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import java.util.*;
import java.util.function.Consumer;

public class ItemScreen extends Screen {
    private static final int COLS = 12, CELL = 22;
    private final Screen parent;
    private final Consumer<String> pick;
    private final List<Item> all = Registries.ITEM.stream().filter(i -> i != Items.AIR).toList();
    private List<Item> shown = all;
    private String query = "";
    private int row, rows, gx, gy;

    public ItemScreen(Screen parent, Consumer<String> pick) {
        super(Text.literal("Item seç"));
        this.parent = parent;
        this.pick = pick;
    }

    private static String name(Item i) { return new ItemStack(i).getName().getString().toLowerCase(Locale.ROOT); }
    private static String id(Item i) { return Registries.ITEM.getId(i).getPath().replace('_', ' '); }

    /** Tek harf: o harfle başlayanlar. Daha uzun: içinde geçenler, başlayanlar önde. */
    private void filter(String q) {
        query = q;
        String s = q.trim().toLowerCase(Locale.ROOT);
        row = 0;
        shown = all.stream()
                .filter(i -> s.length() == 1 ? name(i).startsWith(s) || id(i).startsWith(s)
                        : name(i).contains(s) || id(i).contains(s))
                .sorted(Comparator.comparing((Item i) -> !(name(i).startsWith(s) || id(i).startsWith(s))))
                .toList();
    }

    @Override
    protected void init() {
        rows = Math.max(3, Math.min(8, (height - 60) / CELL));
        gx = (width - COLS * CELL) / 2;
        gy = (height - rows * CELL) / 2 + 14;
        var search = new TextFieldWidget(textRenderer, gx, gy - 24, COLS * CELL, 18, Text.literal("Ara"));
        search.setText(query);
        search.setPlaceholder(Text.literal("Ara..."));
        search.setChangedListener(this::filter);
        addDrawableChild(search);
        setInitialFocus(search);
        for (int i = 0; i < rows * COLS; i++) {
            int n = i;
            addDrawableChild(new Ui.Button(gx + i % COLS * CELL, gy + i / COLS * CELL, CELL - 2, CELL - 2,
                    () -> n + row * COLS < shown.size() ? " " : "", () -> {
                int k = n + row * COLS;
                if (k >= shown.size()) return;
                pick.accept(Registries.ITEM.getId(shown.get(k)).toString());
                close();
            }));
        }
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double h, double v) {
        int max = Math.max(0, (shown.size() + COLS - 1) / COLS - rows);
        row = Math.max(0, Math.min(max, row - (int) Math.signum(v)));
        return true;
    }

    @Override
    public void renderBackground(DrawContext c, int mx, int my, float delta) {
        super.renderBackground(c, mx, my, delta);
        Ui.glass(c, gx - 8, gy - 40, COLS * CELL + 16, rows * CELL + 46);
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        super.render(c, mx, my, delta);
        c.drawTextWithShadow(textRenderer, "Item seç (" + shown.size() + ")", gx, gy - 35, 0xFF9FE3FF);
        ItemStack hover = null;
        for (int i = 0; i < rows * COLS && i + row * COLS < shown.size(); i++) {
            int x = gx + i % COLS * CELL, y = gy + i / COLS * CELL;
            var st = new ItemStack(shown.get(i + row * COLS));
            c.drawItem(st, x + 2, y + 2);
            if (mx >= x && mx < x + CELL - 2 && my >= y && my < y + CELL - 2) hover = st;
        }
        if (hover != null) c.drawTooltip(textRenderer, hover.getName(), mx, my);
    }

    @Override public void close() { client.setScreen(parent); }
    @Override public boolean shouldPause() { return false; }
}
