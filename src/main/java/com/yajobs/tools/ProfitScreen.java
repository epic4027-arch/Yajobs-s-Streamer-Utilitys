package com.yajobs.tools;

import net.minecraft.client.gui.screen.Screen;

public class ProfitScreen extends Panel {
    public ProfitScreen(Screen parent) { super("Kâr takibi", parent); }

    @Override
    protected void build() {
        int x = px + 10;
        label(() -> "Bugün gelen: " + Profit.money(Profit.today()[0]), x, py + 34);
        label(() -> "  Açık artırmadan: " + Profit.money(Profit.today()[1]), x, py + 48);
        label(() -> "Bugün giden: " + Profit.money(Profit.today()[2]), x, py + 62);
        label(() -> "Bugün NET: " + Profit.money(Profit.today()[0] - Profit.today()[2]), x, py + 82);
        label(() -> "Son 7 gün net: " + Profit.money(Profit.weekNet()), x, py + 98);
        label(() -> "Mod açıkken gelen para mesajları sayılır.", x, py + 122);
        button(x, py + 140, pw - 20, () -> "Bugünü sıfırla", () -> {
            long[] d = Profit.today();
            d[0] = d[1] = d[2] = 0;
        });
    }
}
