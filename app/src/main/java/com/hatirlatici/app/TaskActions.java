package com.hatirlatici.app;

import android.content.Context;

import java.util.ArrayList;
import java.util.List;

public class TaskActions {
    public static void done(Context c, int id) {
        Task t = Store.find(c, id);
        if (t == null) return;
        t.status = Task.DONE;
        t.doneAt = System.currentTimeMillis();
        Scheduler.cancel(c, t);
        Notifier.cancel(c, id);
        Store.put(c, t);
    }

    public static void undo(Context c, int id) {
        Task t = Store.find(c, id);
        if (t == null) return;
        t.status = Task.PENDING;
        t.doneAt = 0;
        Store.put(c, t);
        Scheduler.schedule(c, t);
    }

    public static void notDone(Context c, int id) {
        Task t = Store.find(c, id);
        if (t == null) return;
        Notifier.cancel(c, id);
        if (t.nextTime(System.currentTimeMillis()) < 0) {
            t.status = Task.MISSED;
            Store.put(c, t);
        }
    }

    public static void snooze(Context c, int id, long ms) {
        Task t = Store.find(c, id);
        if (t == null) return;
        long now = System.currentTimeMillis();
        List<Long> keep = new ArrayList<>();
        for (long x : t.times) if (x > now) keep.add(x);
        keep.add(now + ms);
        while (keep.size() > Scheduler.MAX) keep.remove(0);
        t.times = keep;
        t.status = Task.PENDING;
        Notifier.cancel(c, id);
        Store.put(c, t);
        Scheduler.schedule(c, t);
    }

    public static void toTomorrow(Context c, int id) {
        Task t = Store.find(c, id);
        if (t == null) return;
        long today = Util.startOfDay(System.currentTimeMillis());
        long tomorrow = Util.addDays(today, 1);
        List<Long> times = new ArrayList<>();
        for (long x : t.times) times.add(tomorrow + (x - Util.startOfDay(x)));
        if (times.isEmpty()) times.add(tomorrow + 13 * 3600000L);
        t.day = tomorrow;
        t.times = times;
        t.status = Task.PENDING;
        Notifier.cancel(c, id);
        Store.put(c, t);
        Scheduler.schedule(c, t);
    }

    public static void delete(Context c, int id) {
        Task t = Store.find(c, id);
        if (t != null) Scheduler.cancel(c, t);
        Notifier.cancel(c, id);
        Store.delete(c, id);
    }
}
