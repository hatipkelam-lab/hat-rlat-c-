package com.hatirlatici.app;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class Task {
    public static final int PENDING = 0, DONE = 1, MISSED = 2;
    /** Hazır saat kodları: ayarlardan çözülür. 0 ve üstü = gün içindeki dakika. */
    public static final int SABAH = -1, OGLE = -2, AKSAM = -3;

    public int id;
    public String text;
    public long day;              // tek seferlik işin günü
    public boolean daily;         // her gün tekrar
    public List<Integer> slots = new ArrayList<>();
    public List<Long> snoozes = new ArrayList<>();
    public int status = PENDING;
    public long doneAt;
    public long doneDay;          // her gün işlerde: en son yapıldığı gün

    JSONObject toJson() throws JSONException {
        JSONObject o = new JSONObject();
        o.put("id", id);
        o.put("text", text);
        o.put("day", day);
        o.put("daily", daily);
        o.put("status", status);
        o.put("doneAt", doneAt);
        o.put("doneDay", doneDay);
        JSONArray s = new JSONArray();
        for (int x : slots) s.put(x);
        o.put("slots", s);
        JSONArray z = new JSONArray();
        for (long x : snoozes) z.put(x);
        o.put("snoozes", z);
        return o;
    }

    static Task fromJson(JSONObject o) throws JSONException {
        Task t = new Task();
        t.id = o.getInt("id");
        t.text = o.getString("text");
        t.day = o.getLong("day");
        t.daily = o.optBoolean("daily", false);
        t.status = o.optInt("status", PENDING);
        t.doneAt = o.optLong("doneAt", 0);
        t.doneDay = o.optLong("doneDay", 0);
        JSONArray s = o.optJSONArray("slots");
        if (s != null) {
            for (int i = 0; i < s.length(); i++) t.slots.add(s.getInt(i));
        } else {
            // Eski sürümden gelen kayıt: saatleri dakikaya çevir
            JSONArray a = o.optJSONArray("times");
            if (a != null) for (int i = 0; i < a.length(); i++) {
                Calendar c = Calendar.getInstance();
                c.setTimeInMillis(a.getLong(i));
                int m = c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE);
                if (!t.slots.contains(m)) t.slots.add(m);
            }
        }
        JSONArray z = o.optJSONArray("snoozes");
        if (z != null) for (int i = 0; i < z.length(); i++) t.snoozes.add(z.getLong(i));
        return t;
    }
}
