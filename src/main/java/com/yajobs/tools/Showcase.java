package com.yajobs.tools;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

/** Açık artırma vitrini. Sadece görüntüdür, envanterdeki eşyaya dokunmaz. */
public final class Showcase {
    private static ItemStack stack = ItemStack.EMPTY;
    private static boolean active;
    private static long startAt, endAt;

    public static void draw(DrawContext c) {
        var mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        long now = System.currentTimeMillis();
        boolean running = State.mode == State.Mode.AUCTION;
        if (running && !active) {
            var item = Registries.ITEM.get(Identifier.of(Config.INSTANCE.auctionItem));
            var hand = mc.player.getMainHandStack();
            // Elindeki aynı eşyaysa büyüsüyle birlikte göster
            stack = hand.isOf(item) ? hand.copy() : new ItemStack(item);
            startAt = now;
        }
        if (!running && active) endAt = now;
        active = running;
        boolean sold = !running && State.leader != null && now - endAt < 8000;
        if (!running && !sold) return;

        var tr = mc.textRenderer;
        int w = 110, h = 150;
        int x = c.getScaledWindowWidth() - w - 6, y = Math.max(4, (c.getScaledWindowHeight() - h) / 2);
        int cx = x + w / 2;
        Ui.glass(c, x, y, w, h);

        // Üst yazı: en yüksek teklif
        c.drawCenteredTextWithShadow(tr, sold ? "SATILDI!" : "En yüksek", cx, y + 6, sold ? 0xFF66FF88 : 0xFF9FE3FF);
        c.drawCenteredTextWithShadow(tr, State.leader == null ? "Teklif yok"
                : tr.trimToWidth(State.leader, w - 8), cx, y + 18, 0xFFFFFFFF);
        if (State.leader != null)
            c.drawCenteredTextWithShadow(tr, "$" + String.format("%,d", State.highest), cx, y + 29, 0xFFFFE066);

        // Cam kutu
        int bx = cx - 34, by = y + 42, size = 68;
        c.fill(bx, by, bx + size, by + size, 0x2290DFFF);
        c.fill(bx, by, bx + size, by + 1, 0xCCE8FAFF);
        c.fill(bx, by + size - 1, bx + size, by + size, 0xCCE8FAFF);
        c.fill(bx, by, bx + 1, by + size, 0xCCE8FAFF);
        c.fill(bx + size - 1, by, bx + size, by + size, 0xCCE8FAFF);

        // Stant
        c.fill(bx - 4, by + size, bx + size + 4, by + size + 5, 0xFFD9B44A);
        c.fill(cx - 12, by + size + 5, cx + 12, by + size + 17, 0xFF3A4256);
        c.fill(cx - 24, by + size + 17, cx + 24, by + size + 21, 0xFFD9B44A);

        // Item: ilk 1,2 saniyede envanter çubuğundan kutuya uçar, sonra süzülür
        float t = Math.min(1f, (now - startAt) / 1200f);
        float e = 1 - (1 - t) * (1 - t) * (1 - t);
        float sx = c.getScaledWindowWidth() / 2f, sy = c.getScaledWindowHeight() - 14;
        float tx = cx, ty = by + size / 2f + (float) Math.sin(now / 400.0) * 3 * t;
        var m = c.getMatrices();
        m.pushMatrix();
        m.translate(sx + (tx - sx) * e, sy + (ty - sy) * e - (float) Math.sin(t * Math.PI) * 50);
        m.scale(1 + 2.2f * e, 1 + 2.2f * e);
        c.drawItem(stack, -8, -8);
        m.popMatrix();

        // Kutunun yansıması
        c.fill(bx + 6, by + 5, bx + 9, by + 30, 0x55FFFFFF);
        c.drawCenteredTextWithShadow(tr, tr.trimToWidth(stack.getName().getString(), w - 8), cx, y + h - 11, 0xFFFFFFFF);
    }
}
