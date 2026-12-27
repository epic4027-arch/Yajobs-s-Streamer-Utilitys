package com.yajobs.tools;

import com.google.gson.*;
import java.net.URI;
import java.net.http.WebSocket;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.concurrent.CompletionStage;

/** OBS WebSocket 5 ile mikrofonu aç/kapat. */
public final class Obs {
    public static volatile String status = "aç/kapat (OBS)";

    private static String hash(String s) throws Exception {
        return Base64.getEncoder().encodeToString(
                MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8)));
    }

    public static void toggleMic() {
        Config c = Config.INSTANCE;
        URI uri;
        try { uri = URI.create("ws://127.0.0.1:" + Integer.parseInt(c.obsPort.trim())); }
        catch (Exception e) { status = "port hatalı"; return; }
        Live.HTTP.newWebSocketBuilder().buildAsync(uri, new WebSocket.Listener() {
            private final StringBuilder buf = new StringBuilder();

            @Override
            public CompletionStage<?> onText(WebSocket ws, CharSequence data, boolean last) {
                buf.append(data);
                if (last) {
                    try { handle(ws, JsonParser.parseString(buf.toString()).getAsJsonObject()); }
                    catch (Exception e) { status = "OBS hatası"; ws.abort(); }
                    buf.setLength(0);
                }
                ws.request(1);
                return null;
            }

            @Override
            public CompletionStage<?> onClose(WebSocket ws, int code, String reason) {
                if (code == 4009) status = "OBS şifresi yanlış";
                return null;
            }
        }).whenComplete((ws, err) -> { if (err != null) status = "OBS kapalı"; });
    }

    private static void send(WebSocket ws, int op, JsonObject d) {
        JsonObject o = new JsonObject();
        o.addProperty("op", op);
        o.add("d", d);
        ws.sendText(o.toString(), true);
    }

    private static JsonObject request(String type) {
        JsonObject d = new JsonObject(), data = new JsonObject();
        data.addProperty("inputName", Config.INSTANCE.micName);
        d.addProperty("requestType", type);
        d.addProperty("requestId", type);
        d.add("requestData", data);
        return d;
    }

    private static void handle(WebSocket ws, JsonObject msg) throws Exception {
        int op = msg.get("op").getAsInt();
        JsonObject d = msg.getAsJsonObject("d");
        if (op == 0) {
            JsonObject id = new JsonObject();
            id.addProperty("rpcVersion", 1);
            if (d.has("authentication")) {
                JsonObject a = d.getAsJsonObject("authentication");
                String secret = hash(Config.INSTANCE.obsPassword + a.get("salt").getAsString());
                id.addProperty("authentication", hash(secret + a.get("challenge").getAsString()));
            }
            send(ws, 1, id);
        } else if (op == 2) {
            send(ws, 6, request("ToggleInputMute"));
        } else if (op == 7) {
            if (!d.getAsJsonObject("requestStatus").get("result").getAsBoolean()) status = "kaynak adı bulunamadı";
            else status = d.getAsJsonObject("responseData").get("inputMuted").getAsBoolean() ? "KAPALI" : "AÇIK";
            var p = net.minecraft.client.MinecraftClient.getInstance();
            p.execute(() -> State.info("Mikrofon: " + status));
            ws.sendClose(WebSocket.NORMAL_CLOSURE, "");
        }
    }
}
