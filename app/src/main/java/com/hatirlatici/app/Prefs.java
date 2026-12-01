package com.hatirlatici.app;

import android.content.Context;
import android.content.SharedPreferences;

public class Prefs {
    static final int DEF_SABAH = 9 * 60 + 30, DEF_OGLE = 13 * 60, DEF_AKSAM = 19 * 60 + 30;

    private static SharedPreferences p(Context c) {
        return c.getSharedPreferences("ayarlar", Context.MODE_PRIVATE);
    }

    static String key(int code) {
        return code == Task.SABAH ? "sabah" : code == Task.OGLE ? "ogle" : "aksam";
    }

    static int def(int code) {
        return code == Task.SABAH ? DEF_SABAH : code == Task.OGLE ? DEF_OGLE : DEF_AKSAM;
    }

    /** Bir saat kodunu gün içindeki dakikaya çevirir. */
    public static int resolve(Context c, int slot) {
        if (slot >= 0) return slot;
        return p(c).getInt(key(slot), def(slot));
    }

    public static void set(Context c, int code, int minutes) {
        p(c).edit().putInt(key(code), minutes).apply();
    }

    public static String name(int code) {
        return code == Task.SABAH ? "Sabah" : code == Task.OGLE ? "Öğlen" : "Akşam";
    }
}
