package com.hatirlatici.app;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class Task {
    public static final int PENDING = 0, DONE = 1, MISSED = 2;

    public int id;
    public String text;
    public long day;
    public List<Long> times = new ArrayList<>();
    public int status = PENDING;
    public long doneAt;

    public long nextTime(long now) {
        long best = -1;
        for (long t : times) if (t > now && (best < 0 || t < best)) best = t;
        return best;
    }

    JSONObject toJson() throws JSONException {
        JSONObject o = new JSONObject();
        o.put("id", id);
        o.put("text", text);
        o.put("day", day);
        o.put("status", status);
        o.put("doneAt", doneAt);
        JSONArray a = new JSONArray();
        for (long t : times) a.put(t);
        o.put("times", a);
        return o;
    }

    static Task fromJson(JSONObject o) throws JSONException {
        Task t = new Task();
        t.id = o.getInt("id");
        t.text = o.getString("text");
        t.day = o.getLong("day");
        t.status = o.optInt("status", PENDING);
        t.doneAt = o.optLong("doneAt", 0);
        JSONArray a = o.optJSONArray("times");
        if (a != null) for (int i = 0; i < a.length(); i++) t.times.add(a.getLong(i));
        return t;
    }
}
