package com.yajobs.tools;

import net.minecraft.client.gui.screen.Screen;
import java.util.function.Consumer;

public class LiveScreen extends Panel {
    public LiveScreen(Screen parent) { super("Canlı yayın", parent); }

    private void row(int y, String name, String value, Consumer<String> save) {
        label(() -> name, px + 10, y + 5);
        field(px + 60, y, pw - 70, value, save);
    }

    @Override
    protected void build() {
        Config c = Config.INSTANCE;
        int x = px + 10, half = (pw - 22) / 2;
        row(py + 26, "Twitch", c.twitch, s -> c.twitch = s);
        row(py + 46, "YouTube", c.youtube, s -> c.youtube = s);
        row(py + 66, "TikTok", c.tiktok, s -> c.tiktok = s);
        row(py + 86, "Kick", c.kick, s -> c.kick = s);
        button(x, py + 108, half, () -> Live.running ? "Bağlantıyı kes" : "Bağlan",
                () -> { if (Live.running) Live.stop(); else Live.start(); });
        button(x + half + 2, py + 108, half, () -> "Sohbet: " + (c.chatToGame ? "Oyun chati" : "Ekran"),
                () -> c.chatToGame = !c.chatToGame);
        label(() -> "TikTok için TikFinity açık olmalı.", x, py + 130);
        label(() -> "OBS mikrofon: port, şifre, kaynak adı", x, py + 148);
        field(x, py + 160, 45, c.obsPort, s -> c.obsPort = s);
        field(x + 49, py + 160, 100, c.obsPassword, s -> c.obsPassword = s);
        field(x + 153, py + 160, pw - 173, c.micName, s -> c.micName = s);
        button(x, py + 184, pw - 20, () -> "Mikrofon: " + Obs.status, Obs::toggleMic);
    }
}
