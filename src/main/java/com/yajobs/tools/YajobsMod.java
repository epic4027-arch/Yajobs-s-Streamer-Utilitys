package com.yajobs.tools;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class YajobsMod implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        var category = KeyBinding.Category.create(Identifier.of("yajobs", "main"));
        KeyBinding key = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.yajobs.open", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, category));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (key.wasPressed())
                if (client.currentScreen == null) client.setScreen(new MainScreen());
            State.tick();
        });

        // Sistem mesajları: ödeme + eklentili sunucu sohbeti
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay) return;
            String line = message.getString().replaceAll("§.", "");
            var pay = Parser.payment(line, Config.INSTANCE.payFormat());
            if (pay != null) { State.onPayment(pay.name(), pay.amount()); return; }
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
        });

        HudElementRegistry.addLast(Identifier.of("yajobs", "hud"), (ctx, counter) -> {
            var mc = MinecraftClient.getInstance();
            if (State.mode == State.Mode.NONE || mc.currentScreen != null) return;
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
