package com.yajobs.tools;

import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public final class State {
    public enum Mode { NONE, RAFFLE, AUCTION }

    public static Mode mode = Mode.NONE;
    public static boolean paused;
    private static long endAt, left;

    public static final List<String> players = new ArrayList<>();
    public static final Map<String, Long> paid = new LinkedHashMap<>();
    public static final Map<String, Long> refunds = new LinkedHashMap<>();
    public static String leader, lastWinner;
    public static long highest;

    public static List<String> wheel = List.of();
    public static int winnerIndex;
    public static long spinStart;
    public static boolean spinning;
    public static final long SPIN_MS = 6000;

    /** Satış animasyonu bitince tp/tpa atılacak kazanan */
    private static String pending;
    private static long pendingAt;

    public static void cancelPending() { pending = null; }

    public static long secondsLeft() {
        if (mode == Mode.NONE) return 0;
        long ms = paused ? left : endAt - System.currentTimeMillis();
        return Math.max(0, (ms + 999) / 1000);
    }

    public static void start(Mode m) {
        Config c = Config.INSTANCE;
        long sec = Parser.amount(c.seconds);
        if (pending != null) { info("Satış animasyonunun bitmesini bekle."); return; }
        if (sec <= 0 || sec > 86400) { info("Geçerli bir süre yaz (saniye)."); return; }
        if (mode != Mode.NONE || spinning) { info("Önce mevcut turu bitir veya sıfırla."); return; }
        if (m == Mode.RAFFLE && c.moneyRaffle && Parser.amount(c.minPay) <= 0) { info("Geçerli bir katılım ücreti yaz."); return; }
        if (m == Mode.AUCTION && (Parser.amount(c.startPrice) <= 0 || Parser.amount(c.minRaise) <= 0)) { info("Fiyatları kontrol et."); return; }
        if (m == Mode.AUCTION) { paid.clear(); leader = null; highest = 0; }
        mode = m;
        paused = false;
        endAt = System.currentTimeMillis() + sec * 1000;
    }

    public static void togglePause() {
        if (mode == Mode.NONE) return;
        if (paused) endAt = System.currentTimeMillis() + left;
        else left = Math.max(0, endAt - System.currentTimeMillis());
        paused = !paused;
    }

    public static void resetRaffle() {
        if (mode == Mode.RAFFLE) mode = Mode.NONE;
        players.clear();
        spinning = false;
    }

    /** İptal edilen artırmada ödenen paralar iade listesine geçer. */
    public static void resetAuction() {
        if (mode == Mode.AUCTION) {
            mode = Mode.NONE;
            paid.forEach((n, v) -> refunds.merge(n, v, Long::sum));
        }
        paid.clear();
        leader = null;
        highest = 0;
        pending = null;
        Showcase.clear();
    }

    private static boolean open(Mode m) { return mode == m && !paused && secondsLeft() > 0; }

    public static void onChat(String name, String text) {
        var me = MinecraftClient.getInstance().player;
        if (me == null || name.equalsIgnoreCase(me.getGameProfile().name())) return;
        Config c = Config.INSTANCE;
        String[] w = text.trim().split("\\s+");
        if (open(Mode.RAFFLE) && !c.moneyRaffle && w[0].equalsIgnoreCase(c.joinWord)) addPlayer(name);
        if (open(Mode.AUCTION) && !c.moneyAuction && w.length > 1 && w[0].equalsIgnoreCase(c.bidWord))
            bid(name, Parser.amount(w[1]));
    }

    public static void onPayment(String name, long amount) {
        Config c = Config.INSTANCE;
        if (open(Mode.RAFFLE) && c.moneyRaffle) {
            if (amount >= Parser.amount(c.minPay) && !has(name)) addPlayer(name);
            else refunds.merge(name, amount, Long::sum);
        } else if (open(Mode.AUCTION) && c.moneyAuction) {
            long total = paid.merge(name, amount, Long::sum);
            bid(name, total);
        }
    }

    private static boolean has(String n) { return players.stream().anyMatch(n::equalsIgnoreCase); }
    private static void addPlayer(String n) { if (!has(n)) players.add(n); }

    private static void bid(String name, long v) {
        Config c = Config.INSTANCE;
        long need = leader == null ? Parser.amount(c.startPrice) : highest + Parser.amount(c.minRaise);
        if (v >= need) { leader = name; highest = v; }
    }

    public static void spin() {
        if (spinning || players.isEmpty()) return;
        if (mode == Mode.RAFFLE) mode = Mode.NONE;
        wheel = List.copyOf(players);
        winnerIndex = ThreadLocalRandom.current().nextInt(wheel.size());
        spinStart = System.currentTimeMillis();
        spinning = true;
        MinecraftClient.getInstance().setScreen(new WheelScreen(null));
    }

    public static void tick() {
        if (mode != Mode.NONE && !paused && secondsLeft() == 0) {
            Mode ended = mode;
            mode = Mode.NONE;
            if (ended == Mode.RAFFLE) {
                if (players.isEmpty()) info("Süre bitti, katılan yok.");
                else spin();
            } else {
                if (leader == null) info("Artırma bitti, geçerli teklif yok.");
                paid.forEach((n, v) -> { if (!n.equals(leader)) refunds.merge(n, v, Long::sum); });
                paid.clear();
                if (leader != null) {
                    lastWinner = leader;
                    pending = leader;
                    pendingAt = System.currentTimeMillis() + Showcase.sell();
                }
            }
        }
        if (spinning && System.currentTimeMillis() - spinStart >= SPIN_MS) {
            spinning = false;
            win(wheel.get(winnerIndex));
        }
        if (pending != null && System.currentTimeMillis() >= pendingAt) {
            String n = pending;
            pending = null;
            win(n);
        }
        Showcase.tick();
    }

    private static void win(String name) {
        lastWinner = name;
        info("Kazanan: " + name);
        var p = MinecraftClient.getInstance().player;
        if (p != null && Config.INSTANCE.autoTpa && name.matches(Parser.NAME))
            p.networkHandler.sendChatCommand((Config.INSTANCE.useTp ? "tp " : "tpa ") + name);
    }

    public static void info(String s) {
        var p = MinecraftClient.getInstance().player;
        if (p != null) p.sendMessage(Text.literal("§b[Yajobs] §f" + s), false);
    }
}
