package com.hatirlatici.app;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;

import java.util.ArrayList;
import java.util.List;

public class Store {
    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("hatirlatici", Context.MODE_PRIVATE);
    }

    public static synchronized List<Task> load(Context c) {
        List<Task> list = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(prefs(c).getString("tasks", "[]"));
            for (int i = 0; i < a.length(); i++) list.add(Task.fromJson(a.getJSONObject(i)));
        } catch (Exception ignored) { }
        return list;
    }

    public static synchronized void save(Context c, List<Task> list) {
        try {
            JSONArray a = new JSONArray();
            for (Task t : list) a.put(t.toJson());
            prefs(c).edit().putString("tasks", a.toString()).apply();
        } catch (Exception ignored) { }
    }

    public static synchronized int newId(Context c) {
        int id = prefs(c).getInt("nextId", 1);
        prefs(c).edit().putInt("nextId", id + 1).apply();
        return id;
    }

    public static synchronized Task find(Context c, int id) {
        for (Task t : load(c)) if (t.id == id) return t;
        return null;
    }

    public static synchronized void put(Context c, Task task) {
        List<Task> list = load(c);
        boolean found = false;
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).id == task.id) { list.set(i, task); found = true; break; }
        }
        if (!found) list.add(task);
        save(c, list);
    }

    public static synchronized void delete(Context c, int id) {
        List<Task> list = load(c);
        for (int i = list.size() - 1; i >= 0; i--) if (list.get(i).id == id) list.remove(i);
        save(c, list);
    }
}
