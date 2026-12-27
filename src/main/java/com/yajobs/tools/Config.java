package com.yajobs.tools;

import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import java.nio.file.*;
import java.util.*;

public class Config {
    public static final String DEFAULT_PAY = "";
    public boolean useTp, chatToGame;
    public int knife; // 0 = normal kılıç
    public boolean fanus = true; // false = ekran vitrini
    public String twitch = "", youtube = "", tiktok = "", kick = "";
    public String obsPort = "4455", obsPassword = "", micName = "Mic/Aux";
    public static class Txt {
        public String text = "Yeni yazı";
        public float x = 0.5f, y = 0.1f, scale = 1.5f;
        public int color;
    }
    public List<Txt> texts = new ArrayList<>();
    public Map<String, String> payFormats = new HashMap<>();
    public String joinWord = "!katil", bidWord = "!teklif";
    public String minPay = "1k", startPrice = "1k", minRaise = "100", seconds = "60";
    public boolean moneyRaffle, moneyAuction, autoTpa = true;
    public String raffleItem = "minecraft:elytra", auctionItem = "minecraft:elytra";

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("yajobs.json");
    public static Config INSTANCE = load();

    private static Config load() {
        try {
            if (Files.exists(FILE)) {
                Config c = new GsonBuilder().create().fromJson(Files.readString(FILE), Config.class);
                if (c != null) return c;
            }
        } catch (Exception e) { e.printStackTrace(); }
        return new Config();
    }

    public void save() {
        try { Files.writeString(FILE, new GsonBuilder().setPrettyPrinting().create().toJson(this)); }
        catch (Exception e) { e.printStackTrace(); }
    }

    private static String server() {
        var s = MinecraftClient.getInstance().getCurrentServerEntry();
        return s == null ? "local" : s.address.toLowerCase(Locale.ROOT);
    }
    public String payFormat() { return payFormats.getOrDefault(server(), DEFAULT_PAY); }
    public void setPayFormat(String f) { payFormats.put(server(), f); }
}
