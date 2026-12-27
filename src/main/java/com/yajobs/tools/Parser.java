package com.yajobs.tools;

import java.util.Locale;
import java.util.regex.*;

public final class Parser {
    public static final String NAME = "\\.?[A-Za-z0-9_]{1,16}";

    /** 1k, 1.5m, 2b, 1,000, 1.000, 1.000,50 -> sayı; geçersizse -1 */
    public static long amount(String s) {
        if (s == null) return -1;
        Matcher m = Pattern.compile("^\\$?\\s?([0-9][0-9.,]*?)\\s?([kmbt]?)$")
                .matcher(s.trim().toLowerCase(Locale.ROOT));
        if (!m.matches()) return -1;
        String n = m.group(1), suffix = m.group(2);
        if (suffix.isEmpty() && n.matches("\\d{1,3}([.,]\\d{3})+([.,]\\d{1,2})?")) {
            // Binlik ayraçları sil; sondaki 1-2 hane varsa ondalıktır
            Matcher dec = Pattern.compile("[.,](\\d{1,2})$").matcher(n);
            String tail = "";
            if (dec.find()) { tail = "." + dec.group(1); n = n.substring(0, dec.start()); }
            n = n.replaceAll("[.,]", "") + tail;
        } else n = n.replace(',', '.');
        double mul = switch (suffix) { case "k" -> 1e3; case "m" -> 1e6; case "b" -> 1e9; case "t" -> 1e12; default -> 1; };
        try { return Math.round(Double.parseDouble(n) * mul); }
        catch (NumberFormatException e) { return -1; }
    }

    public record Payment(String name, long amount) {}

    private static final String AMT = "\\$\\s?(?<a>[0-9][0-9.,]*\\s?[KMBTkmbt]?)";
    private static final Pattern[] AUTO = {
        Pattern.compile("^(?<n>" + NAME + ") (?:has )?paid you " + AMT + "\\.?$"),
        // CubixoraPaycore (lang.yml "received")
        Pattern.compile("^Aldığın: " + AMT + " gönderen: (?<n>" + NAME + ")\\.?$"),
        Pattern.compile("^You were paid " + AMT + " by (?<n>" + NAME + ")\\.?$")
    };

    /** Önce DonutSMP kalıpları, olmazsa özel format. Satırın tamamı uymalı. */
    public static Payment detect(String line, String custom) {
        for (Pattern p : AUTO) {
            Matcher m = p.matcher(line.trim());
            if (!m.matches()) continue;
            String a = m.group("a").replace(" ", "");
            if (a.endsWith(".") || a.endsWith(",")) a = a.substring(0, a.length() - 1);
            long v = amount(a);
            if (v > 0) return new Payment(m.group("n"), v);
        }
        return custom.isBlank() ? null : payment(line, custom);
    }

    /** Satırın TAMAMI formata uymalı; böylece sohbete yazılan sahte mesaj sayılmaz. */
    public static Payment payment(String line, String format) {
        if (!format.contains("{isim}") || !format.contains("{miktar}") || format.startsWith("{miktar}{")) return null;
        StringBuilder re = new StringBuilder();
        Matcher t = Pattern.compile("\\{isim}|\\{miktar}").matcher(format);
        int last = 0;
        while (t.find()) {
            re.append(Pattern.quote(format.substring(last, t.start())));
            re.append(t.group().equals("{isim}") ? "(?<n>" + NAME + ")" : "(?<a>[0-9][0-9.,]*[kKmMbBtT]?)");
            last = t.end();
        }
        re.append(Pattern.quote(format.substring(last)));
        try {
            Matcher m = Pattern.compile(re.toString()).matcher(line.trim());
            if (!m.matches()) return null;
            String a = m.group("a");
            if (a.endsWith(".") || a.endsWith(",")) a = a.substring(0, a.length() - 1);
            long v = amount(a);
            return v > 0 ? new Payment(m.group("n"), v) : null;
        } catch (RuntimeException e) { return null; }
    }

    private static final Pattern SENT = Pattern.compile(
            "^(?:Ödediğin tutar: " + AMT + " alıcı: " + NAME + "|You paid " + NAME + " \\$\\s?(?<b>[0-9][0-9.,]*[KMBTkmbt]?))\\.?$");

    /** Senin gönderdiğin para; eşleşmezse -1 */
    public static long sent(String line) {
        Matcher m = SENT.matcher(line.trim());
        if (!m.matches()) return -1;
        String a = m.group("a") != null ? m.group("a") : m.group("b");
        return amount(a.replaceAll("[.,]$", ""));
    }

    public record Chat(String name, String text) {}

    /** "[Rank] Ad: mesaj", "<Ad> mesaj", "Ad » mesaj" */
    public static Chat chat(String line) {
        Matcher m = Pattern.compile("^[^:»>]*?(" + NAME + ")\\]?\\s*[:»>]\\s*(.+)$").matcher(line.trim());
        return m.matches() ? new Chat(m.group(1), m.group(2)) : null;
    }
}
