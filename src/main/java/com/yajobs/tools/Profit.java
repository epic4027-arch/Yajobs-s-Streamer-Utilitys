package com.yajobs.tools;

import java.time.LocalDate;

/** Günlük para takibi: değerler {gelen, artırmadan gelen, giden}. */
public final class Profit {
    public static long[] today() {
        return Config.INSTANCE.profit.computeIfAbsent(LocalDate.now().toString(), k -> new long[3]);
    }

    public static void in(long v, boolean auction) {
        long[] d = today();
        d[0] += v;
        if (auction) d[1] += v;
        Config.INSTANCE.save();
    }

    public static void out(long v) {
        today()[2] += v;
        Config.INSTANCE.save();
    }

    public static long weekNet() {
        long sum = 0;
        for (int i = 0; i < 7; i++) {
            long[] d = Config.INSTANCE.profit.get(LocalDate.now().minusDays(i).toString());
            if (d != null) sum += d[0] - d[2];
        }
        return sum;
    }

    public static String money(long v) { return (v < 0 ? "-$" : "$") + String.format("%,d", Math.abs(v)); }
}
