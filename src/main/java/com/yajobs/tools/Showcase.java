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

    public static void preview() { previewUntil = System.currentTimeMillis() + 10000; }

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

    public static void draw(DrawContext c) {
        var mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        long now = System.currentTimeMillis();
        boolean preview = now < previewUntil;
        boolean running = State.mode == State.Mode.AUCTION || (preview && previewUntil - now > 3500);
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
        int x = c.getScaledWindowWidth() - W - 6, y = Math.max(4, (c.getScaledWindowHeight() - H) / 2);
        int cx = x + W / 2, floor = y + H - 26;
        int theme = Math.floorMod(Config.INSTANCE.theme, THEMES.length);
        float in = ease((now - startAt) / 1400f);       // eşyanın sahneye gelişi
        float out = sold ? ease((now - endAt) / 1600f) : 0; // satış anı
        float bob = (float) Math.sin(now / 380.0) * 3;
        float hotX = c.getScaledWindowWidth() / 2f, hotY = c.getScaledWindowHeight() - 14;
        Ui.glass(c, x, y, W, H);

        if (theme == 1) { // Yılbaşı: çam ağaçları, ışıklar, kar ve kuvars blok
            for (int side = -1; side <= 1; side += 2) {
                int tx = cx + side * 45;
                for (int tier = 0; tier < 3; tier++)
                    for (int row = 0; row < 16; row++) {
                        int half = 3 + row * (tier + 2) / 5;
                        c.fill(tx - half, floor - 52 + tier * 13 + row, tx + half, floor - 51 + tier * 13 + row, 0xFF1F7A45);
                    }
                dot(c, tx - 2, floor - 57, 5, 0xFFFFE066);
                for (int i = 0; i < 6; i++)
                    dot(c, tx - 8 + (i * 7) % 17, floor - 40 + i * 6, 3,
                            (now / 400 + i) % 2 == 0 ? 0xFFFF4D5E : 0xFFFFD54A);
            }
            int[] lights = {0xFFFF4D5E, 0xFF5CE07A, 0xFF4FC3F7, 0xFFFFD54A};
            for (int i = 0; i <= 14; i++) {
                float lx = x + 6 + i * (W - 16) / 14f, ly = y + 42 + (float) Math.sin(i * Math.PI / 3.5) * 4;
                dot(c, lx, ly, 4, lights[(int) ((i + now / 300) % 4)]);
            }
            item(c, new ItemStack(Items.QUARTZ_BLOCK), cx, floor - 14, 3f, 0);
            for (int i = -4; i <= 4; i++)
                Ui.round(c, cx + i * 14 - 12, floor - 4 + (i * i) % 5, 24, 16, 8, 0xFFF4FAFF);
            for (int i = 0; i < 40; i++) {
                float sy = y + 4 + ((now / (22f + i % 5 * 7) + i * 37) % (H - 10));
                float sx = x + 4 + (i * 53 % (W - 8)) + (float) Math.sin(now / 600.0 + i) * 3;
                dot(c, sx, sy, 1 + i % 2, 0xE0FFFFFF);
            }
            float ty = floor - 42 + bob;
            if (sold) item(c, stack, cx + (hotX - cx) * out, ty + (hotY - ty) * out, 2.6f - out, 0);
            else item(c, stack, hotX + (cx - hotX) * in, hotY + (ty - hotY) * in - (float) Math.sin(in * Math.PI) * 40, 1 + 1.6f * in, 0);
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
            int by = y + 48;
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
        long sec = preview ? Math.max(0, (previewUntil - 3500 - now) / 1000) : State.secondsLeft();
        String time = sold ? "SATILDI!" : String.format("%02d:%02d", sec / 60, sec % 60);
        int color = sold ? 0xFF66FF88 : sec <= 10 && now / 300 % 2 == 0 ? 0xFFFF5A5A : 0xFFFFFFFF;
        c.drawCenteredTextWithShadow(tr, time, cx, y + 6, color);
        String who = preview ? "Void" : State.leader;
        long bid = preview ? 2_500_000 : State.highest;
        c.drawCenteredTextWithShadow(tr, who == null ? "Teklif yok" : tr.trimToWidth(who, W - 8), cx, y + 18, 0xFF9FE3FF);
        if (who != null) c.drawCenteredTextWithShadow(tr, Profit.money(bid), cx, y + 29, 0xFFFFE066);
        c.drawCenteredTextWithShadow(tr, tr.trimToWidth(stack.getName().getString(), W - 8), cx, y + H - 11, 0xFFFFFFFF);
    }
}
