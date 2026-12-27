package com.yajobs.tools;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class YajobsMod implements ClientModInitializer {
    public static final java.util.ArrayDeque<String> recent = new java.util.ArrayDeque<>();
    private static String lastPay = "";
    private static long lastPayAt;
    private static boolean lastOverlay;

    @Override
    public void onInitializeClient() {
        var category = KeyBinding.Category.create(Identifier.of("yajobs", "main"));
        KeyBinding key = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.yajobs.open", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, category));

        KeyBinding mic = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "Mikrofon aç/kapat (OBS)", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, category));

        KeyBinding knifeNext = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "Bıçak değiştir", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_K, category));
        KeyBinding knifeInspect = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "Bıçağı incele", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_J, category));

        KeyBinding showType = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "Vitrin türü (fanus/ekran)", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_H, category));
        WorldRenderEvents.BEFORE_ENTITIES.register(Showcase::world);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (key.wasPressed())
                if (client.currentScreen == null) client.setScreen(new MainScreen());
            while (mic.wasPressed()) Obs.toggleMic();
            while (knifeNext.wasPressed()) Knives.cycle();
            while (knifeInspect.wasPressed()) Knives.inspect();
            while (showType.wasPressed()) {
                Config.INSTANCE.fanus = !Config.INSTANCE.fanus;
                Config.INSTANCE.save();
                State.info("Vitrin: " + (Config.INSTANCE.fanus ? "müze fanusu" : "ekran"));
            }
            State.tick();
        });

        // Sistem mesajları (action bar dahil): ödeme + eklentili sunucu sohbeti
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            String line = message.getString().replaceAll("§.", "").replace('\u00a0', ' ').trim();
            if (line.contains("$") || line.contains("paid")) {
                recent.add((overlay ? "[bar] " : "") + line);
                if (recent.size() > 20) recent.poll();
            }
            var pay = Parser.detect(line, Config.INSTANCE.payFormat());
            if (pay != null) {
                // Aynı ödeme hem sohbette hem action bar'da görünürse bir kez say
                String k = pay.name() + pay.amount();
                long now = System.currentTimeMillis();
                if (k.equals(lastPay) && overlay != lastOverlay && now - lastPayAt < 1500) return;
                lastPay = k; lastPayAt = now; lastOverlay = overlay;
                State.onPayment(pay.name(), pay.amount());
                return;
            }
            if (overlay) return;
            var chat = Parser.chat(line);
            if (chat != null) State.onChat(chat.name(), chat.text());
        });
        // Oyuncu sohbeti: asla ödeme sayılmaz
        ClientReceiveMessageEvents.CHAT.register((message, signed, sender, params, time) -> {
            if (sender != null && signed != null) State.onChat(sender.name(), signed.getSignedContent());
        });

        // Sunucudan çıkınca tur durur, başka sunucuda /tpa gitmesin
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            if (!State.paused) State.togglePause();
            State.spinning = false;
            State.cancelPending();
            Showcase.clear();
        });

        HudElementRegistry.addLast(Identifier.of("yajobs", "hud"), (ctx, counter) -> {
            var mc = MinecraftClient.getInstance();
            if (mc.currentScreen != null) return;
            TextScreen.drawTexts(ctx);
            Live.draw(ctx);
            Showcase.draw(ctx);
            if (State.mode == State.Mode.NONE) return;
            String s = (State.mode == State.Mode.RAFFLE
                    ? "Çekiliş: " + State.players.size() + " kişi"
                    : "Artırma: " + (State.leader == null ? "teklif yok" : State.leader + " $" + State.highest))
                    + "  |  " + State.secondsLeft() + " sn" + (State.paused ? " (durdu)" : "");
            int w = mc.textRenderer.getWidth(s) + 16;
            int x = (ctx.getScaledWindowWidth() - w) / 2;
            Ui.glass(ctx, x, 6, w, 18);
            ctx.drawTextWithShadow(mc.textRenderer, s, x + 8, 11, 0xFFFFFFFF);
        });
    }
}
