package com.yajobs.tools;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

/** Açık artırma sahneleri. Sadece görüntüdür, envanterdeki eşyaya dokunmaz. */
public final class Showcase {
    public static final String[] THEMES = {"Cam Fanus", "Yılbaşı", "Karadelik", "Hazine Sandığı"};
    private static final int W = 130, H = 180;
    private static ItemStack stack = ItemStack.EMPTY;
    private static boolean active;
    private static long startAt, endAt, previewUntil;

    public static void preview() { previewUntil = System.currentTimeMillis() + 12000; }

    private static float ease(float t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    private static void item(DrawContext c, ItemStack s, float x, float y, float scale, float angle) {
        if (scale <= 0.05f) return;
        var m = c.getMatrices();
        m.pushMatrix();
        m.translate(x, y);
        m.rotate(angle);
        m.scale(scale, scale);
        c.drawItem(s, -8, -8);
        m.popMatrix();
    }

    private static void dot(DrawContext c, float x, float y, int size, int color) {
        c.fill((int) x, (int) y, (int) x + size, (int) y + size, color);
    }

    private static void tree(DrawContext c, int tx, int base, long now) {
        c.fill(tx - 4, base - 12, tx + 4, base, 0xFF6B4226);
        for (int tier = 0; tier < 3; tier++)
            for (int row = 0; row < 22; row++) {
                int half = 3 + row * (tier + 3) / 5;
                int yy = base - 70 + tier * 17 + row;
                c.fill(tx - half, yy, tx + half, yy + 1, 0xFF1F7A45);
            }
        dot(c, tx - 3, base - 76, 7, 0xFFFFE066);
        for (int i = 0; i < 8; i++)
            dot(c, tx - 11 + (i * 9) % 23, base - 56 + i * 5, 3, (now / 400 + i) % 2 == 0 ? 0xFFFF4D5E : 0xFFFFD54A);
    }

    /** Geyikli kızak, sola doğru uçar. */
    private static void santa(DrawContext c, float x, float y, long now) {
        var m = c.getMatrices();
        m.pushMatrix();
        m.translate(x, y);
        for (int d = 0; d < 2; d++) { // geyikler
            int rx = -38 - d * 34, ry = (int) (Math.sin(now / 150.0 + d * 2) * 3);
            c.fill(rx - 9, ry - 4, rx + 9, ry + 5, 0xFF8B5A2B);
            c.fill(rx - 15, ry - 12, rx - 6, ry - 3, 0xFF9C6A38);
            c.fill(rx - 17, ry - 8, rx - 14, ry - 5, d == 1 ? 0xFFFF2D2D : 0xFF222222);
            c.fill(rx - 10, ry - 19, rx - 8, ry - 12, 0xFFD9B98A);
            c.fill(rx - 14, ry - 18, rx - 8, ry - 16, 0xFFD9B98A);
            for (int leg = -7; leg <= 5; leg += 4) c.fill(rx + leg, ry + 5, rx + leg + 2, ry + 12, 0xFF6B4226);
        }
        c.fill(-70, 0, -12, 1, 0xFFFFD54A); // dizgin
        Ui.round(c, -14, -2, 46, 20, 8, 0xFFB3121F); // kızak
        c.fill(-18, 20, 36, 22, 0xFFFFC83D);
        c.fill(-8, 16, -5, 21, 0xFFFFC83D);
        c.fill(22, 16, 25, 21, 0xFFFFC83D);
        Ui.round(c, 14, -18, 18, 20, 8, 0xFF7A4A24); // çuval
        Ui.round(c, -6, -16, 18, 20, 7, 0xFFD81E2C); // gövde
        c.fill(-3, -23, 8, -14, 0xFFF2C29B);
        Ui.round(c, -5, -18, 14, 10, 5, 0xFFFFFFFF); // sakal
        c.fill(-1, -21, 1, -19, 0xFF222222);
        c.fill(-4, -26, 9, -23, 0xFFFFFFFF);
        c.fill(-2, -31, 8, -26, 0xFFD81E2C);
        c.fill(7, -30, 12, -25, 0xFFFFFFFF);
        m.popMatrix();
        for (int i = 0; i < 14; i++) // yıldız tozu
            dot(c, x + 36 + i * 7, y + 8 + (float) Math.sin(now / 90.0 + i) * 6, i % 3 == 0 ? 3 : 2, 0xFFFFF2A8);
    }

    public static void draw(DrawContext c) {
        var mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        long now = System.currentTimeMillis();
        boolean preview = now < previewUntil;
        boolean running = State.mode == State.Mode.AUCTION || (preview && previewUntil - now > 6000);
        if (running && !active) {
            var it = Registries.ITEM.get(Identifier.of(Config.INSTANCE.auctionItem));
            var hand = mc.player.getMainHandStack();
            stack = hand.isOf(it) ? hand.copy() : new ItemStack(it);
            startAt = now;
        }
        if (!running && active) endAt = now;
        active = running;
        boolean sold = !running && now - endAt < 6000 && (preview || State.leader != null);
        if (!running && !sold) return;

        var tr = mc.textRenderer;
        int sw = c.getScaledWindowWidth();
        int x = (sw - W) / 2, y = Math.max(4, c.getScaledWindowHeight() - 56 - (H - 26));
        int cx = x + W / 2, floor = y + H - 26;
        int theme = Math.floorMod(Config.INSTANCE.theme, THEMES.length);
        float in = ease((now - startAt) / 1400f);       // eşyanın sahneye gelişi
        float out = sold ? ease((now - endAt) / 1600f) : 0; // satış anı
        float bob = (float) Math.sin(now / 380.0) * 3;
        float hotX = c.getScaledWindowWidth() / 2f, hotY = c.getScaledWindowHeight() - 14;

        if (theme == 1) { // Yılbaşı: tüm ekranda kar, süsler, ağaçlar; ortada kuvars blok
            int sh = c.getScaledWindowHeight();
            for (int side = -1; side <= 1; side += 2) {
                tree(c, cx + side * (int) (sw * 0.40f), sh - 8, now);
                tree(c, cx + side * (int) (sw * 0.28f), sh - 2, now + 700);
            }
            int[] lights = {0xFFFF4D5E, 0xFF5CE07A, 0xFF4FC3F7, 0xFFFFD54A};
            for (int i = 0; i * 12 < sw; i++) {
                float ly = 3 + Math.abs((float) Math.sin(i * Math.PI / 7)) * 10;
                dot(c, i * 12, ly - 2, 2, 0xFF2E5E3A);
                dot(c, i * 12, ly, 4, lights[(int) ((i + now / 300) % 4)]);
            }
            for (int i = -1; i * 18 < sw + 18; i++) // kar yığınları
                Ui.round(c, i * 18, sh - 14 - Math.floorMod(i * 7, 11), 34, 34, 16, 0xF0F4FAFF);
            item(c, new ItemStack(Items.QUARTZ_BLOCK), cx, floor - 14, 3f, 0);
            for (int i = -3; i <= 3; i++)
                Ui.round(c, cx + i * 14 - 12, floor - 2 + (i * i) % 5, 24, 16, 8, 0xFFFFFFFF);
            for (int i = 0; i < 140; i++) {
                float fy = (now / (20f + i % 5 * 7) + i * 37) % sh;
                float fx = (i * 97 % sw) + (float) Math.sin(now / 600.0 + i) * 4;
                dot(c, fx, fy, 1 + i % 2, 0xD0FFFFFF);
            }
            float ty = floor - 42 + bob;
            if (!sold) item(c, stack, hotX + (cx - hotX) * in, hotY + (ty - hotY) * in - (float) Math.sin(in * Math.PI) * 40, 1 + 1.6f * in, 0);
            else {
                // Noel Baba: iner (0-1,8 sn), eşyayı alır, uçup gider (2,4-4,6 sn)
                float t = (now - endAt) / 1000f;
                float down = ease(t / 1.8f), away = ease((t - 2.4f) / 2.2f);
                float sx = sw + 60 + (cx + 22 - sw - 60) * down - away * (cx + 190);
                float sy = -30 + (ty + 30) * down - away * (ty + 60);
                if (t < 2f) item(c, stack, cx, ty, 2.6f, 0);
                santa(c, sx, sy + (float) Math.sin(now / 120.0) * 2, now);
                if (t >= 2f) item(c, stack, sx + 18, sy - 16, 1.4f, 0);
            }
        } else if (theme == 2) { // Karadelik: eşya yutulur, içinden çıkan el tutar, satışta geri verir
            float cy = y + 100;
            float open = ease((now - startAt) / 800f) * (sold ? 1 - ease((now - endAt - 1800) / 900f) : 1);
            int r = Math.max(2, (int) (38 * open));
            Ui.round(c, cx - r - 6, (int) cy - r - 6, 2 * r + 12, 2 * r + 12, r + 6, 0x507C3AED);
            Ui.round(c, cx - r, (int) cy - r, 2 * r, 2 * r, r, 0xFF05010D);
            for (int i = 0; i < 70; i++) {
                float life = ((now / 1400f) + i * 0.137f) % 1f;
                double a = i * 2.4 + life * 7 + now / 900.0;
                float rad = (r + 22) * (1 - life) * open + 4;
                dot(c, cx + (float) Math.cos(a) * rad, cy + (float) Math.sin(a) * rad * 0.6f, 1 + i % 2,
                        i % 3 == 0 ? 0xFFFF8AD8 : 0xFFB794FF);
            }
            float hand = sold ? 1 : ease((now - startAt - 900) / 900f);
            float ix, iy, scale, angle = 0;
            if (sold) {
                ix = cx + (hotX - cx) * out;
                iy = cy - 6 + (hotY - cy + 6) * out;
                scale = 1.8f + out * 0.4f;
            } else if (in < 1) { // sarmal çizerek deliğe düşer
                double a = in * Math.PI * 3;
                float rad = 55 * (1 - in);
                ix = cx + (float) Math.cos(a) * rad;
                iy = cy - 6 - (float) Math.sin(a) * rad * 0.6f;
                scale = 2.8f - in;
                angle = in * 12;
            } else {
                ix = cx + bob * 0.5f;
                iy = cy - 6 + bob;
                scale = 1.8f;
            }
            item(c, stack, ix, iy, scale, angle);
            if (hand > 0) { // kol delikten uzanır, parmaklar eşyayı kavrar
                float bx = sold ? ix : cx, by = sold ? iy + 16 : cy + 36 - 26 * hand + bob;
                var m = c.getMatrices();
                m.pushMatrix();
                m.translate(bx, by);
                if (!sold) c.fill(-6, 8, 6, Math.max(9, (int) (cy + 34 - by)), 0xFF3B1F63);
                else c.fill(-6, 8, 6, 34, 0xFF3B1F63);
                Ui.round(c, -10, -2, 20, 13, 5, 0xFF5B2E91);
                for (int i = 0; i < 4; i++) Ui.round(c, -10 + i * 5, -10 + (i == 0 || i == 3 ? 3 : 0), 4, 11, 2, 0xFF7C45C2);
                Ui.round(c, 9, -1, 9, 4, 2, 0xFF7C45C2);
                m.popMatrix();
            }
        } else if (theme == 3) { // Hazine sandığı: eşya sandıktan yükselir, altınlar fışkırır
            item(c, new ItemStack(Items.CHEST), cx, floor - 10, 4f, (float) Math.sin(now / 60.0) * 0.06f * (1 - in));
            for (int i = 0; i < 24; i++) {
                float life = ((now / 1100f) + i * 0.173f) % 1f;
                float gx = cx + (i % 2 == 0 ? 1 : -1) * (6 + i * 7 % 42) * life;
                float gy = floor - 30 - (float) Math.sin(life * Math.PI) * (30 + i % 4 * 9);
                dot(c, gx, gy, 3, i % 3 == 0 ? 0xFFFFF2A8 : 0xFFFFC83D);
            }
            float ty = floor - 58 + bob;
            if (sold) item(c, stack, cx + (hotX - cx) * out, ty + (hotY - ty) * out, 2.8f - out, 0);
            else item(c, stack, cx, floor - 14 + (ty - floor + 14) * in, 0.8f + 2f * in, 0);
        } else { // Cam fanus
            int by = y + 58;
            Ui.round(c, cx - 36, by, 72, 84, 30, 0x3090DFFF);
            c.fill(cx - 38, by + 82, cx + 38, by + 90, 0xFFD9B44A);
            c.fill(cx - 14, by + 90, cx + 14, floor, 0xFF3A4256);
            c.fill(cx - 28, floor, cx + 28, floor + 5, 0xFFD9B44A);
            float ty = by + 48 + bob;
            if (sold) item(c, stack, cx + (hotX - cx) * out, ty + (hotY - ty) * out, 3f - out, 0);
            else item(c, stack, hotX + (cx - hotX) * in, hotY + (ty - hotY) * in - (float) Math.sin(in * Math.PI) * 50, 1 + 2f * in, 0);
            c.fill(cx - 27, by + 16, cx - 24, by + 56, 0x60FFFFFF);
        }

        if (sold) { // konfeti
            int[] col = {0xFFFF4D5E, 0xFF5CE07A, 0xFF4FC3F7, 0xFFFFD54A, 0xFFB794FF};
            float time = (now - endAt) / 1000f;
            for (int i = 0; i < 60; i++) {
                double a = i * 2.39996;
                float speed = 25 + i * 13 % 50;
                float px = cx + (float) Math.cos(a) * speed * time;
                float py = y + 90 + (float) Math.sin(a) * speed * time + 30 * time * time;
                if (py < y + H && px > x && px < x + W - 3) dot(c, px, py, 3, col[i % col.length]);
            }
        }

        // Üst bilgi: süre ve en yüksek teklif
        long sec = preview ? Math.max(0, (previewUntil - 6000 - now) / 1000) : State.secondsLeft();
        String time = sold ? "SATILDI!" : String.format("%02d:%02d", sec / 60, sec % 60);
        int color = sold ? 0xFF66FF88 : sec <= 10 && now / 300 % 2 == 0 ? 0xFFFF5A5A : 0xFFFFFFFF;
        Ui.glass(c, x, y, W, 52);
        c.drawCenteredTextWithShadow(tr, time, cx, y + 6, color);
        String who = preview ? "Void" : State.leader;
        long bid = preview ? 2_500_000 : State.highest;
        c.drawCenteredTextWithShadow(tr, who == null ? "Teklif yok" : tr.trimToWidth(who, W - 8), cx, y + 18, 0xFF9FE3FF);
        if (who != null) c.drawCenteredTextWithShadow(tr, Profit.money(bid), cx, y + 29, 0xFFFFE066);
        c.drawCenteredTextWithShadow(tr, tr.trimToWidth(stack.getName().getString(), W - 8), cx, y + 40, 0xFFD8EEFF);
    }
}
