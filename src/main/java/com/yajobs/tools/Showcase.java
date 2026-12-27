package com.yajobs.tools;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;

/** Açık artırma vitrini. Sadece görüntüdür, envanterdeki eşyaya dokunmaz. */
public final class Showcase {
    private static ItemStack stack = ItemStack.EMPTY;
    private static boolean active;
    private static long startAt, soldAt;
    private static Object world;
    private static Vec3d base, from;
    private static float yaw;
    private static boolean broken;

    private static final long HIT_MS = 1400, SOLD_MS = 4500;
    private static final int FULL_LIGHT = 0xF000F0;
    private static final ItemStack LOG = new ItemStack(Blocks.SPRUCE_LOG), CAP = new ItemStack(Blocks.STRIPPED_SPRUCE_LOG),
            GLASS = new ItemStack(Blocks.GLASS), WOOD = new ItemStack(Blocks.STRIPPED_DARK_OAK_LOG),
            GOLD = new ItemStack(Blocks.GOLD_BLOCK);

    public static void clear() {
        active = false;
        soldAt = 0;
        base = null;
    }

    /** Artırma satışla bitti; tp için beklenecek süreyi döndürür */
    public static long sell() {
        soldAt = System.currentTimeMillis();
        active = false;
        broken = false;
        return SOLD_MS;
    }

    public static void tick() {
        var mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null) return;
        if (world != mc.world) { clear(); world = mc.world; }
        long now = System.currentTimeMillis();
        boolean running = State.mode == State.Mode.AUCTION;

        if (running && !active) {
            var item = Registries.ITEM.get(Identifier.of(Config.INSTANCE.auctionItem));
            var hand = mc.player.getMainHandStack();
            // Elindeki aynı eşyaysa büyüsüyle birlikte göster
            stack = hand.isOf(item) ? hand.copy() : new ItemStack(item);
            startAt = now;
            soldAt = 0;
            active = true;
            // Fanus oyuncunun 2,5 blok önüne kurulur ve orada kalır
            yaw = mc.player.getYaw();
            double r = Math.toRadians(yaw);
            base = new Vec3d(mc.player.getX() - Math.sin(r) * 2.5, mc.player.getY(), mc.player.getZ() + Math.cos(r) * 2.5);
            from = new Vec3d(mc.player.getX(), mc.player.getY() + 1.1, mc.player.getZ());
        }
        if (!running && active) clear(); // teklif gelmeden bitti veya iptal edildi

        if (soldAt != 0) {
            if (!broken && now - soldAt >= HIT_MS) {
                broken = true;
                if (Config.INSTANCE.fanus) {
                    mc.player.playSound(SoundEvents.BLOCK_WOOD_PLACE, 1f, 0.6f);
                    mc.player.playSound(SoundEvents.BLOCK_GLASS_BREAK, 1f, 0.9f);
                }
                mc.inGameHud.setTitleTicks(5, 50, 10);
                mc.inGameHud.setSubtitle(Text.literal("§f" + State.leader + "  §e$" + String.format("%,d", State.highest)));
                mc.inGameHud.setTitle(Text.literal("§a§lSATILDI!"));
            }
            if (now - soldAt >= SOLD_MS) clear();
        }
    }

    /** Dünyadaki kütük kaide, cam fanus ve tokmak */
    public static void world(WorldRenderContext ctx) {
        var mc = MinecraftClient.getInstance();
        if (!Config.INSTANCE.fanus || base == null || mc.world == null || (!active && soldAt == 0)) return;
        long now = System.currentTimeMillis();
        long sold = soldAt == 0 ? -1 : now - soldAt;
        var cam = ctx.worldState().cameraRenderState.pos;
        var q = ctx.commandQueue();
        var m = new MatrixStack();
        m.push();
        m.translate(base.x - cam.x, base.y - cam.y, base.z - cam.z);

        // Ladin kaide
        cube(m, q, LOG, 0, 0.5, 0, 0.7f, 1f, 0.7f);
        cube(m, q, CAP, 0, 1.06, 0, 0.95f, 0.12f, 0.95f);

        double mid = 1.555; // fanusun merkezi

        // Eşya uçup fanusa girer ve döner
        float t = Math.min(1f, (now - startAt) / 1400f);
        float e = 1 - (1 - t) * (1 - t) * (1 - t);
        double ix = (from.x - base.x) * (1 - e), iz = (from.z - base.z) * (1 - e);
        double iy = (from.y - base.y) * (1 - e) + mid * e + Math.sin(t * Math.PI) * 0.9
                + Math.sin(now / 500.0) * 0.03 * t;
        m.push();
        m.translate(ix, iy, iz);
        m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((now % 4000) * 0.09f));
        m.translate(0, -0.12, 0);
        m.scale(1.1f, 1.1f, 1.1f);
        item(m, q, stack, ItemDisplayContext.GROUND);
        m.pop();

        if (sold < HIT_MS) cube(m, q, GLASS, 0, mid, 0, 0.86f, 0.86f, 0.86f);
        else shards(m, q, (sold - HIT_MS) / 1000f, mid);

        // Hakim tokmağı: kalkar, hızla iner, camı kırar
        if (sold >= 0 && sold < HIT_MS + 800) {
            float angle;
            if (sold < HIT_MS - 200) angle = -75 * Math.min(1f, sold / 700f);
            else if (sold < HIT_MS) angle = -75 * (1 - (sold - (HIT_MS - 200)) / 200f);
            else angle = -25 * Math.min(1f, (sold - HIT_MS) / 300f);
            m.push();
            m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-yaw));
            m.translate(0.85, mid + 0.43 + 0.22, 0); // sapın ucu (dönme noktası)
            m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(angle));
            cube(m, q, WOOD, -0.42, 0, 0, 0.85f, 0.08f, 0.08f);
            cube(m, q, WOOD, -0.85, 0, 0, 0.26f, 0.42f, 0.26f);
            cube(m, q, GOLD, -0.85, 0.15, 0, 0.29f, 0.06f, 0.29f);
            cube(m, q, GOLD, -0.85, -0.15, 0, 0.29f, 0.06f, 0.29f);
            m.pop();
        }
        m.pop();
    }

    private static void shards(MatrixStack m, OrderedRenderCommandQueue q, float s, double mid) {
        for (int i = 0; i < 36; i++) {
            double a = i * 2.39996, speed = 0.6 + (i % 5) * 0.25;
            double x = Math.cos(a) * (0.25 + speed * s);
            double z = Math.sin(a) * (0.25 + speed * s);
            double y = mid - 0.3 + (i % 7) * 0.1 + (1 + i % 3) * s - 4.9 * s * s;
            float size = 0.07f + (i % 4) * 0.025f;
            m.push();
            m.translate(x, Math.max(0.03, y), z);
            if (y > 0.03) m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(s * 400 + i * 37));
            cube(m, q, GLASS, 0, 0, 0, size, size, 0.02f);
            m.pop();
        }
    }

    private static void cube(MatrixStack m, OrderedRenderCommandQueue q, ItemStack s,
                             double x, double y, double z, float w, float h, float d) {
        m.push();
        m.translate(x, y, z);
        m.scale(w, h, d);
        item(m, q, s, ItemDisplayContext.NONE);
        m.pop();
    }

    private static void item(MatrixStack m, OrderedRenderCommandQueue q, ItemStack s, ItemDisplayContext mode) {
        var mc = MinecraftClient.getInstance();
        var state = new ItemRenderState();
        mc.getItemModelManager().clearAndUpdate(state, s, mode, mc.world, null, 0);
        state.render(m, q, FULL_LIGHT, OverlayTexture.DEFAULT_UV, 0);
    }

    /** Ekran vitrini (fanus kapalıyken) */
    public static void draw(DrawContext c) {
        var mc = MinecraftClient.getInstance();
        if (mc.player == null || Config.INSTANCE.fanus) return;
        long now = System.currentTimeMillis();
        boolean sold = soldAt != 0;
        if (!active && !sold) return;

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
