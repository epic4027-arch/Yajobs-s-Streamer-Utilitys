package com.yajobs.tools;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.util.Util;

public class InfoScreen extends Panel {
    public InfoScreen(Screen parent) { super("Info", parent); }

    @Override
    protected void build() {
        int x = px + 10, w = pw - 20;
        label(() -> "All Rights Owned by Yajobs", x, py + 34);
        label(() -> "Contact if you want any Suggestions", x, py + 48);
        button(x, py + 70, w, () -> "Discord kanalım: discord.gg/xbnZ5mPqu",
                () -> Util.getOperatingSystem().open("https://discord.gg/xbnZ5mPqu"));
        button(x, py + 94, w, () -> "TikTok: @yajobs54",
                () -> Util.getOperatingSystem().open("https://www.tiktok.com/@yajobs54"));
        button(x, py + 118, w, () -> "Discord: yotis5411 (kopyala)",
                () -> client.keyboard.setClipboard("yotis5411"));
    }
}
