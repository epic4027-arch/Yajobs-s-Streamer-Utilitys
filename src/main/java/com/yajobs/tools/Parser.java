package com.yajobs.tools;

import java.util.Locale;
import java.util.regex.*;

public final class Parser {
    public static final String NAME = "\\.?[A-Za-z0-9_]{1,16}";

    /** 1k, 1.5m, 2b, 1,000 -> sayı; geçersizse -1 */
    public static long amount(String s) {
        if (s == null) return -1;
        Matcher m = Pattern.compile("^\\$?(\\d+(?:\\.\\d+)?)([kmb]?)$")
                .matcher(s.trim().replace(",", "").toLowerCase(Locale.ROOT));
        if (!m.matches()) return -1;
        double mul = switch (m.group(2)) { case "k" -> 1e3; case "m" -> 1e6; case "b" -> 1e9; default -> 1; };
        return Math.round(Double.parseDouble(m.group(1)) * mul);
    }

    public record Payment(String name, long amount) {}

    /** Satırın TAMAMI formata uymalı; böylece sohbete yazılan sahte mesaj sayılmaz. */
    public static Payment payment(String line, String format) {
        if (!format.contains("{isim}") || !format.contains("{miktar}") || format.startsWith("{miktar}{")) return null;
        StringBuilder re = new StringBuilder();
        Matcher t = Pattern.compile("\\{isim}|\\{miktar}").matcher(format);
        int last = 0;
        while (t.find()) {
            re.append(Pattern.quote(format.substring(last, t.start())));
            re.append(t.group().equals("{isim}") ? "(?<n>" + NAME + ")" : "(?<a>[0-9][0-9.,]*[kKmMbB]?)");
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

    public record Chat(String name, String text) {}

    /** "[Rank] Ad: mesaj", "<Ad> mesaj", "Ad » mesaj" */
    public static Chat chat(String line) {
        Matcher m = Pattern.compile("^[^:»>]*?(" + NAME + ")\\]?\\s*[:»>]\\s*(.+)$").matcher(line.trim());
        return m.matches() ? new Chat(m.group(1), m.group(2)) : null;
    }
}
