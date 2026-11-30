package com.hatirlatici.app;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class Util {
    public static final Locale TR = new Locale("tr", "TR");

    public static long startOfDay(long ms) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(ms);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    public static long addDays(long day, int n) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(day);
        c.add(Calendar.DAY_OF_MONTH, n);
        return startOfDay(c.getTimeInMillis());
    }

    public static long at(long day, int minutes) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(day);
        c.set(Calendar.HOUR_OF_DAY, minutes / 60);
        c.set(Calendar.MINUTE, minutes % 60);
        return c.getTimeInMillis();
    }

    public static String fmt(String pattern, long ms) {
        return new SimpleDateFormat(pattern, TR).format(new Date(ms));
    }

    public static String hm(long ms) { return fmt("HH:mm", ms); }

    public static String hm(int minutes) {
        return String.format(Locale.US, "%02d:%02d", minutes / 60, minutes % 60);
    }

    public static String dayLabel(long day) {
        long today = startOfDay(System.currentTimeMillis());
        if (day == today) return "Bugün";
        if (day == addDays(today, 1)) return "Yarın";
        return fmt("d MMMM EEEE", day);
    }
}
