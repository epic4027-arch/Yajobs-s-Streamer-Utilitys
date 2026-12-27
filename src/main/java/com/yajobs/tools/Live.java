package com.yajobs.tools;

import com.google.gson.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import java.util.function.BiConsumer;
import java.util.regex.*;

/** Yayın sohbetlerini okur. Gelen yazılar sadece gösterilir, komut olarak çalıştırılmaz. */
public final class Live {
    static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL).build();
    public static volatile boolean running;
    private static volatile int session;
    private static final List<WebSocket> sockets = Collections.synchronizedList(new ArrayList<>());
    private static final ArrayDeque<String> feed = new ArrayDeque<>();

    public static void start() {
        Config c = Config.INSTANCE;
        running = true;
        int id = ++session;
        if (!c.twitch.isBlank()) twitch(id, c.twitch.trim().toLowerCase(Locale.ROOT));
        if (!c.youtube.isBlank()) thread(() -> youtube(id, c.youtube.trim().replace("@", "")));
        if (!c.tiktok.isBlank()) tiktok(id);
        if (!c.kick.isBlank()) thread(() -> kick(id, c.kick.trim()));
    }

    public static void stop() {
        running = false;
        session++;
        synchronized (sockets) {
            sockets.forEach(WebSocket::abort);
            sockets.clear();
        }
        feed.clear();
    }

    private static void thread(Runnable r) {
        var t = new Thread(r, "yajobs-live");
        t.setDaemon(true);
        t.start();
    }

    private static void show(int id, String platform, String user, String msg) {
        var mc = MinecraftClient.getInstance();
        mc.execute(() -> {
            if (id != session) return;
            String s = "[" + platform + "] " + user.replace("§", "") + ": " + msg.replace("§", "");
            if (Config.INSTANCE.chatToGame) {
                if (mc.player != null) mc.player.sendMessage(Text.literal(s), false); // sadece sende görünür
            } else {
                feed.add(s);
                if (feed.size() > 8) feed.poll();
            }
        });
    }

    private static void status(int id, String platform, String msg) { show(id, platform, "Sistem", msg); }

    public static void draw(DrawContext c) {
        var tr = MinecraftClient.getInstance().textRenderer;
        int y = 30;
        for (String s : feed) {
            c.drawTextWithShadow(tr, tr.trimToWidth(s, c.getScaledWindowWidth() / 2), 4, y, 0xFFFFFFFF);
            y += 10;
        }
    }

    private static void open(int id, String platform, String url, BiConsumer<WebSocket, String> onMessage, String... hello) {
        HTTP.newWebSocketBuilder().buildAsync(URI.create(url), new WebSocket.Listener() {
            private final StringBuilder buf = new StringBuilder();

            @Override
            public java.util.concurrent.CompletionStage<?> onText(WebSocket ws, CharSequence data, boolean last) {
                buf.append(data);
                if (last) {
                    try { onMessage.accept(ws, buf.toString()); } catch (Exception ignored) {}
                    buf.setLength(0);
                }
                ws.request(1);
                return null;
            }

            @Override
            public java.util.concurrent.CompletionStage<?> onClose(WebSocket ws, int code, String reason) {
                status(id, platform, "Bağlantı kapandı. Tekrar bağlan.");
                return null;
            }
        }).whenComplete((ws, err) -> {
            if (err != null) { status(id, platform, "Bağlanılamadı."); return; }
            if (id != session) { ws.abort(); return; }
            sockets.add(ws);
            var chain = java.util.concurrent.CompletableFuture.completedFuture(ws);
            for (String h : hello) chain = chain.thenCompose(w -> w.sendText(h, true));
            status(id, platform, "Bağlandı.");
        });
    }

    private static void twitch(int id, String channel) {
        open(id, "Twitch", "wss://irc-ws.chat.twitch.tv:443", (ws, data) -> {
            for (String line : data.split("\r\n")) {
                if (line.startsWith("PING")) ws.sendText("PONG :tmi.twitch.tv", true);
                Matcher m = Pattern.compile("^:(\\w+)!\\S+ PRIVMSG #\\S+ :(.*)$").matcher(line);
                if (m.matches()) show(id, "Twitch", m.group(1), m.group(2));
            }
        }, "NICK justinfan" + (10000 + new Random().nextInt(80000)), "JOIN #" + channel);
    }

    /** TikTok'un açık sohbet API'si yok; TikFinity programının yerel yayını okunur. */
    private static void tiktok(int id) {
        open(id, "TikTok", "ws://127.0.0.1:21213/", (ws, data) -> {
            JsonObject o = JsonParser.parseString(data).getAsJsonObject();
            if (!"chat".equals(o.get("event").getAsString())) return;
            JsonObject d = o.getAsJsonObject("data");
            show(id, "TikTok", d.get("nickname").getAsString(), d.get("comment").getAsString());
        });
    }

    private static String get(String url) throws Exception {
        return HTTP.send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(15))
                .header("User-Agent", "Mozilla/5.0").header("Accept-Language", "en")
                .header("Cookie", "CONSENT=YES+1; SOCS=CAI").build(), HttpResponse.BodyHandlers.ofString()).body();
    }

    private static String find(String text, String regex) {
        Matcher m = Pattern.compile(regex).matcher(text);
        return m.find() ? m.group(1) : null;
    }

    private static void kick(int id, String channel) {
        try {
            // Sayı yazılırsa doğrudan chatroom id kabul edilir
            String room = channel.matches("\\d+") ? channel : find(get("https://kick.com/api/v2/channels/"
                    + URLEncoder.encode(channel, StandardCharsets.UTF_8)), "\"chatroom\":\\{\"id\":(\\d+)");
            if (room == null) { status(id, "Kick", "Kanal alınamadı, kutuya chatroom id yaz."); return; }
            open(id, "Kick", "wss://ws-us2.pusher.com/app/32cbd69e4b950bf97679?protocol=7&client=js&version=8.4.0",
                    (ws, data) -> {
                        JsonObject o = JsonParser.parseString(data).getAsJsonObject();
                        String event = o.get("event").getAsString();
                        if (event.equals("pusher:ping")) ws.sendText("{\"event\":\"pusher:pong\",\"data\":{}}", true);
                        if (!event.endsWith("ChatMessageEvent")) return;
                        JsonObject d = JsonParser.parseString(o.get("data").getAsString()).getAsJsonObject();
                        show(id, "Kick", d.getAsJsonObject("sender").get("username").getAsString(),
                                d.get("content").getAsString());
                    }, "{\"event\":\"pusher:subscribe\",\"data\":{\"channel\":\"chatrooms." + room + ".v2\"}}");
        } catch (Exception e) { status(id, "Kick", "Bağlanılamadı."); }
    }

    private static void youtube(int id, String handle) {
        try {
            String page = get("https://www.youtube.com/@" + URLEncoder.encode(handle, StandardCharsets.UTF_8) + "/live");
            String video = find(page, "rel=\"canonical\" href=\"https://www.youtube.com/watch\\?v=([\\w-]{11})");
            if (video == null) { status(id, "YouTube", "Açık canlı yayın bulunamadı."); return; }
            String chat = get("https://www.youtube.com/live_chat?is_popout=1&v=" + video);
            String key = find(chat, "\"INNERTUBE_API_KEY\":\"([^\"]+)\"");
            String ver = find(chat, "\"INNERTUBE_CONTEXT_CLIENT_VERSION\":\"([^\"]+)\"");
            String next = find(chat, "\"continuation\":\"([^\"]+)\"");
            if (key == null || next == null) { status(id, "YouTube", "Sohbet okunamadı."); return; }
            status(id, "YouTube", "Bağlandı.");
            while (id == session && next != null) {
                String body = "{\"context\":{\"client\":{\"clientName\":\"WEB\",\"clientVersion\":\"" + ver
                        + "\"}},\"continuation\":\"" + next + "\"}";
                var res = HTTP.send(HttpRequest.newBuilder(URI.create(
                        "https://www.youtube.com/youtubei/v1/live_chat/get_live_chat?key=" + key))
                        .header("Content-Type", "application/json").timeout(Duration.ofSeconds(15))
                        .POST(HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.ofString());
                JsonObject live = JsonParser.parseString(res.body()).getAsJsonObject()
                        .getAsJsonObject("continuationContents").getAsJsonObject("liveChatContinuation");
                if (live.has("actions")) for (JsonElement a : live.getAsJsonArray("actions")) {
                    try {
                        JsonObject r = a.getAsJsonObject().getAsJsonObject("addChatItemAction")
                                .getAsJsonObject("item").getAsJsonObject("liveChatTextMessageRenderer");
                        StringBuilder msg = new StringBuilder();
                        for (JsonElement run : r.getAsJsonObject("message").getAsJsonArray("runs"))
                            if (run.getAsJsonObject().has("text")) msg.append(run.getAsJsonObject().get("text").getAsString());
                        show(id, "YouTube", r.getAsJsonObject("authorName").get("simpleText").getAsString(), msg.toString());
                    } catch (Exception ignored) {}
                }
                next = find(live.getAsJsonArray("continuations").toString(), "\"continuation\":\"([^\"]+)\"");
                Thread.sleep(3000);
            }
        } catch (Exception e) { status(id, "YouTube", "Sohbet bağlantısı koptu."); }
    }
}
