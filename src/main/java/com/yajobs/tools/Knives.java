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
        State.info("Bıçak: " + NAMES[c.knife]);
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
                d.ring(STEEL, 0, -8, 3, 1.4f);
                d.box(BLACK, 0, -1, 0, 3.6f, 9, 2.2f, 0);
                d.box(PURPLE, 0, -2.5f, 0, 3.8f, 1, 2.4f, 0);
                d.box(PURPLE, 0, 1.5f, 0, 3.8f, 1, 2.4f, 0);
                d.box(GOLD, 0, 4, 0, 4.4f, 1.4f, 2.4f, 0);
                d.curve(PURPLE, EDGE, 0, 4.5f, 5, 15, 8, 4.5f);
            }
            case 2 -> { // Kelebek: sapları açılıp kapanır, takla atar
                float a = inspecting ? 360 * 3 * ease((t - 0.08f) / 0.75f) : 0;
                float b = inspecting ? 360 * 3 * ease((t - 0.16f) / 0.75f) : 0;
                m.push();
                if (inspecting) d.turn(0, 0, -360 * side * ease((t - 0.1f) / 0.7f));
                d.box(STEEL, 0, 7, 0, 3, 13, 0.8f, 0);
                d.box(EDGE, -1.6f, 7, 0, 0.6f, 13, 0.6f, 0);
                d.box(STEEL, 0.7f, 14, 0, 1.5f, 2.5f, 0.8f, 25);
                d.box(TEAL, 0, 7, 0, 0.8f, 9, 1, 0);
                d.box(GOLD, 0, 0, 0, 4, 1.6f, 2, 0);
                for (int s = -1; s <= 1; s += 2) {
                    m.push();
                    d.turn(s * 1.2f, 0, s * (s < 0 ? a : b));
                    d.box(BLACK, s * 1.2f, -7, s * 0.6f, 1.8f, 13, 1.2f, 0);
                    for (int i = 0; i < 4; i++) d.box(TEAL, s * 1.2f, -3 - i * 3, s * 1.3f, 1, 1.4f, 0.4f, 0);
                    d.box(GOLD, s * 1.2f, -13.8f, s * 0.6f, 2, 1.2f, 1.4f, 0);
                    m.pop();
                }
                m.pop();
            }
            case 3 -> { // İskelet: içi boş sap
                if (inspecting) d.turn(0, -4, 360 * side * ease((t - 0.1f) / 0.4f));
                d.ring(GRAY, 0, -13, 2.6f, 1.2f);
                d.box(GRAY, -1.8f, -4.5f, 0, 1, 12, 1.6f, 0);
                d.box(GRAY, 1.8f, -4.5f, 0, 1, 12, 1.6f, 0);
                for (int i = 0; i < 4; i++) d.box(RED, 0, -9 + i * 3.4f, 0, 3.6f, 0.9f, 1.4f, i % 2 == 0 ? 20 : -20);
                d.box(BLACK, 0, 2, 0, 6, 1.6f, 2, 0);
                d.box(STEEL, 0, 9, 0, 3.8f, 12.5f, 0.9f, 0);
                d.box(BLACK, 0.5f, 8.5f, 0, 0.9f, 9, 1.1f, 0);
                d.box(EDGE, -2, 9, 0, 0.6f, 12.5f, 0.6f, 0);
                d.curve(STEEL, EDGE, 0, 15, 4, 8, 3, 3.6f);
            }
            default -> { // Su Orağı: zincir savrulur, su damlaları döner
                d.box(BLACK, 0, -4, 0, 2.6f, 13, 2.2f, 0);
                for (int i = 0; i < 4; i++) d.box(ICE, 0, -8.5f + i * 3, 0, 2.9f, 0.8f, 2.5f, 25);
                d.box(GOLD, 0, 3, 0, 4, 2, 2.8f, 0);
                d.curve(ICE, GLOW, 0, 4, -10, 17, 8, 5);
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
