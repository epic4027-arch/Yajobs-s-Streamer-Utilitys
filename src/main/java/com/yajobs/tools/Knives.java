package com.yajobs.tools;

import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.text.Text;
import net.minecraft.util.math.RotationAxis;

/** Özgün bıçak modelleri: küçük blok parçalarından çizilir, sadece sende görünür. */
public final class Knives {
    public static final String[] NAMES = {"Normal kılıç", "Karambit", "Kelebek", "İskelet", "Su Orağı"};
    private static final long INSPECT_MS = 2400;
    private static long inspectAt;

    private static final ItemStack BLACK = of(Blocks.BLACK_CONCRETE), GRAY = of(Blocks.GRAY_CONCRETE),
            STEEL = of(Blocks.IRON_BLOCK), EDGE = of(Blocks.WHITE_CONCRETE), GOLD = of(Blocks.GOLD_BLOCK),
            RED = of(Blocks.RED_CONCRETE), PURPLE = of(Blocks.PURPLE_CONCRETE), TEAL = of(Blocks.DIAMOND_BLOCK),
            WATER = of(Blocks.LIGHT_BLUE_STAINED_GLASS), GLOW = of(Blocks.SEA_LANTERN), ICE = of(Blocks.BLUE_ICE);

    private static ItemStack of(ItemConvertible i) { return new ItemStack(i); }

    public static void cycle() {
        Config c = Config.INSTANCE;
        c.knife = (c.knife + 1) % NAMES.length;
        c.save();
        inspectAt = 0;
        var player = MinecraftClient.getInstance().player;
        if (player != null) player.sendMessage(Text.literal("Bıçak: " + NAMES[c.knife]), true);
    }

    public static void inspect() { inspectAt = System.currentTimeMillis(); }

    /** Çizim bağlamı */
    private record Draw(HeldItemRenderer r, LivingEntity e, MatrixStack m, OrderedRenderCommandQueue q, int light) {
        /** Ölçüler 1/32 blok; açı derece */
        void box(ItemStack s, float x, float y, float z, float w, float h, float d, float angle) {
            m.push();
            m.translate(x / 32f, y / 32f, z / 32f);
            m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(angle));
            m.scale(w / 32f, h / 32f, d / 32f);
            r.renderItem(e, s, ItemDisplayContext.NONE, m, q, light);
            m.pop();
        }

        void ring(ItemStack s, float cx, float cy, float radius, float thick) {
            for (int i = 0; i < 12; i++) {
                double a = i * Math.PI / 6;
                box(s, cx + (float) Math.cos(a) * radius, cy + (float) Math.sin(a) * radius, 0,
                        thick, radius * 0.6f, thick, i * 30);
            }
        }

        /** Kıvrık ve uca doğru incelen ağız */
        void curve(ItemStack body, ItemStack edge, float x, float y, float angle, float bend, int n, float width) {
            for (int i = 0; i < n; i++) {
                float w = width * (1 - i / (n + 0.5f));
                double a = Math.toRadians(angle);
                float nx = x - (float) Math.sin(a) * 2.2f, ny = y + (float) Math.cos(a) * 2.2f;
                box(body, (x + nx) / 2, (y + ny) / 2, 0, w, 3f, 1f, angle);
                box(edge, (x + nx) / 2 - (float) Math.cos(a) * w / 2, (y + ny) / 2 - (float) Math.sin(a) * w / 2,
                        0, 0.6f, 3f, 0.6f, angle);
                x = nx;
                y = ny;
                angle += bend;
            }
        }

        /** Pürüzsüz ağız: satırlar {y, sol, sağ}; ince dilimlerle doldurulur */
        void blade(ItemStack body, ItemStack edge, ItemStack spine, float[][] o) {
            float step = 0.6f;
            for (float y = o[0][0] + step / 2; y < o[o.length - 1][0]; y += step) {
                int i = 0;
                while (i < o.length - 2 && y > o[i + 1][0]) i++;
                float k = (y - o[i][0]) / (o[i + 1][0] - o[i][0]);
                float l = o[i][1] + (o[i + 1][1] - o[i][1]) * k, rr = o[i][2] + (o[i + 1][2] - o[i][2]) * k;
                box(body, (l + rr) / 2, y, 0, rr - l, step, 0.8f, 0);
                box(edge, l - 0.2f, y, 0, 0.4f, step, 0.4f, 0);
                box(spine, rr + 0.2f, y, 0, 0.4f, step, 1f, 0);
            }
        }

        /** Yumuşak halka */
        void loop(ItemStack s, float cx, float cy, float radius, float thick) {
            for (int i = 0; i < 24; i++) {
                double a = i * Math.PI / 12;
                box(s, cx + (float) Math.cos(a) * radius, cy + (float) Math.sin(a) * radius, 0,
                        thick, radius * 0.3f, thick, i * 15);
            }
        }

        /** Karambit tipi kanca ağız */
        void hook(ItemStack body, ItemStack edge, float x, float y, float angle, float bend, int n, float width) {
            for (int i = 0; i < n; i++) {
                float w = width * (1 - i / (n + 0.3f));
                double a = Math.toRadians(angle);
                float nx = x - (float) Math.sin(a) * 1.1f, ny = y + (float) Math.cos(a) * 1.1f;
                float mx = (x + nx) / 2, my = (y + ny) / 2;
                float cos = (float) Math.cos(a), sin = (float) Math.sin(a);
                box(body, mx, my, 0, w, 1.3f, 0.8f, angle);
                box(edge, mx - cos * (w / 2 + 0.15f), my - sin * (w / 2 + 0.15f), 0, 0.4f, 1.3f, 0.4f, angle);
                x = nx;
                y = ny;
                angle += bend;
            }
        }

        void turn(float px, float py, float degrees) {
            m.translate(px / 32f, py / 32f, 0);
            m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(degrees));
            m.translate(-px / 32f, -py / 32f, 0);
        }
    }

    private static float ease(float t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    public static boolean render(HeldItemRenderer renderer, LivingEntity entity, ItemStack stack,
                                 ItemDisplayContext mode, MatrixStack m, OrderedRenderCommandQueue q, int light) {
        int knife = Config.INSTANCE.knife;
        boolean right = mode == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND;
        if (knife <= 0 || knife >= NAMES.length || entity != MinecraftClient.getInstance().player
                || (!right && mode != ItemDisplayContext.FIRST_PERSON_LEFT_HAND) || !stack.isIn(ItemTags.SWORDS))
            return false;

        long now = System.currentTimeMillis();
        float t = (now - inspectAt) / (float) INSPECT_MS;
        boolean inspecting = t >= 0 && t < 1;
        float pose = inspecting ? ease(t * 5) * ease((1 - t) * 5) : 0; // içeri gir, bekle, geri dön
        float side = right ? 1 : -1;
        Draw d = new Draw(renderer, entity, m, q, light);

        m.push();
        m.translate(-0.12f * side * pose, 0.08f + 0.14f * pose, -0.05f * pose);
        m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * (-15 + 40 * pose)));
        m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * (18 - 30 * pose)));
        m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-12));
        if (inspecting && knife != 2) // ağzın iki yüzünü göster
            m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(360 * ease((t - 0.55f) / 0.35f)));

        switch (knife) {
            case 1 -> { // Karambit: halkadan parmakta döner
                if (inspecting) d.turn(0, -8, -720 * side * ease((t - 0.08f) / 0.45f));
                d.loop(STEEL, 0, -9, 3, 1.2f);
                for (int i = 0; i < 10; i++) // hafif kavisli sap
                    d.box(BLACK, (float) Math.sin(i / 9.0 * Math.PI) * 0.8f, -5.6f + i, 0, 3.2f, 1, 2f, 0);
                for (int i = 0; i < 3; i++) d.box(STEEL, 0.6f, -3.5f + i * 3, 0, 1, 1, 2.3f, 45);
                d.box(GOLD, 0, 4.2f, 0, 4.4f, 1, 2.4f, 0);
                d.hook(PURPLE, EDGE, 0, 4.7f, 0, 7.5f, 14, 4.2f);
            }
            case 2 -> { // Kelebek: kanallı saplar açılıp kapanır, takla atar
                float a = inspecting ? 360 * 3 * ease((t - 0.08f) / 0.75f) : 0;
                float b = inspecting ? 360 * 3 * ease((t - 0.16f) / 0.75f) : 0;
                m.push();
                if (inspecting) d.turn(0, 0, -360 * side * ease((t - 0.1f) / 0.7f));
                d.blade(STEEL, EDGE, GRAY, new float[][]{{0.8f, -1.3f, 1.3f}, {2.5f, -1.2f, 1.2f},
                        {3.5f, -1.9f, 1.6f}, {11, -1.9f, 1.6f}, {13.5f, -2.1f, 0.9f}, {16, -1.3f, 0.3f},
                        {18, -0.1f, 0.1f}});
                d.box(TEAL, 0.2f, 7.5f, 0, 0.6f, 8, 1, 0);
                for (int s = -1; s <= 1; s += 2) {
                    m.push();
                    d.turn(s * 1.3f, 0, s * (s < 0 ? a : b));
                    d.box(BLACK, s * 0.65f, -7, s * 0.4f, 0.6f, 14, 1.3f, 0);
                    d.box(BLACK, s * 1.95f, -7, s * 0.4f, 0.6f, 14, 1.3f, 0);
                    for (int i = 0; i < 5; i++) d.box(TEAL, s * 1.3f, -2 - i * 2.6f, s * 0.4f, 0.8f, 0.8f, 1.1f, 0);
                    d.box(STEEL, s * 1.3f, 0, s * 0.4f, 0.8f, 0.8f, 1.8f, 45);
                    d.box(STEEL, s * 1.3f, -14.4f, s * 0.4f, 2, 1, 1.5f, 0);
                    if (s > 0) d.box(GOLD, 1.3f, -15.5f, 0.4f, 0.8f, 1.4f, 0.8f, 0);
                    m.pop();
                }
                m.pop();
            }
            case 3 -> { // İskelet: delikli tang, parmak halkası, ip sargı
                if (inspecting) d.turn(0, -12, 360 * side * ease((t - 0.1f) / 0.4f));
                d.loop(GRAY, 0, -12.5f, 2.6f, 1.2f);
                d.box(GRAY, -1.5f, -4.5f, 0, 0.9f, 11.5f, 1.2f, 0);
                d.box(GRAY, 1.5f, -4.5f, 0, 0.9f, 11.5f, 1.2f, 0);
                for (float y : new float[]{-10, -5.5f, -1, 1}) d.box(GRAY, 0, y, 0, 2.2f, 1, 1.2f, 0);
                for (int i = 0; i < 5; i++) d.box(RED, 0, -9 + i * 0.7f, 0, 4.2f, 0.6f, 1.6f, i % 2 == 0 ? 8 : -8);
                d.box(BLACK, 0, 2, 0, 5.2f, 1, 1.6f, 0);
                d.blade(STEEL, EDGE, GRAY, new float[][]{{2.5f, -1.6f, 1.6f}, {9, -2, 1.6f}, {13, -2.1f, 1.6f},
                        {16, -1.5f, 1.1f}, {18.5f, 0.1f, 0.6f}});
                for (int i = 0; i < 4; i++) d.box(STEEL, 2, 3.5f + i * 1.2f, 0, 0.8f, 0.8f, 0.8f, 45);
                d.box(BLACK, 0.2f, 8.8f, 0, 0.7f, 5, 1, 0);
            }
            default -> { // Su Orağı: zincir savrulur, su damlaları döner
                d.box(BLACK, 0, -4, 0, 2.6f, 13, 2.2f, 0);
                for (int i = 0; i < 4; i++) d.box(ICE, 0, -8.5f + i * 3, 0, 2.9f, 0.8f, 2.5f, 25);
                d.box(GOLD, 0, 3, 0, 4, 2, 2.8f, 0);
                d.hook(ICE, GLOW, 0, 4, -10, 8.5f, 16, 5);
                float swing = inspecting ? 360 * 3 * ease((t - 0.05f) / 0.8f) : (float) Math.sin(now / 450.0) * 12;
                m.push();
                d.turn(0, -11, swing * side);
                for (int i = 0; i < 6; i++)
                    d.box(STEEL, side * i * 0.5f, -12.5f - i * 2.1f, 0, i % 2 == 0 ? 1.6f : 0.6f, 2.6f,
                            i % 2 == 0 ? 0.6f : 1.6f, side * 13);
                d.box(GLOW, side * 3.2f, -26, 0, 2.6f, 2.6f, 2.6f, 45);
                d.box(WATER, side * 3.2f, -26, 0, 4.2f, 4.2f, 4.2f, 45);
                m.pop();
                for (int i = 0; i < 6; i++) {
                    double a = now / (inspecting ? 180.0 : 500.0) + i * Math.PI / 3;
                    float size = 1.2f + (i % 3) * 0.4f;
                    d.box(WATER, (float) Math.cos(a) * 6, 6 + i * 2 + (float) Math.sin(a * 2), (float) Math.sin(a) * 6,
                            size, size, size, 45);
                }
            }
        }
        m.pop();
        return true;
    }
}
