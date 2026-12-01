package com.hatirlatici.app;

import android.content.Context;

import java.util.ArrayList;
import java.util.List;

public class TaskActions {
    static long today() { return Util.startOfDay(System.currentTimeMillis()); }

    public static void done(Context c, int id) {
        Task t = Store.find(c, id);
        if (t == null) return;
        if (t.daily) {
            t.doneDay = today();
            t.doneAt = System.currentTimeMillis();
            t.snoozes.clear();
        } else {
            t.status = Task.DONE;
            t.doneAt = System.currentTimeMillis();
        }
        Notifier.cancel(c, id);
        Store.put(c, t);
        Scheduler.schedule(c, t);
    }

    public static void undo(Context c, int id) {
        Task t = Store.find(c, id);
        if (t == null) return;
        if (t.daily) t.doneDay = 0;
        else { t.status = Task.PENDING; t.doneAt = 0; }
        Store.put(c, t);
        Scheduler.schedule(c, t);
    }

    public static void notDone(Context c, int id) {
        Task t = Store.find(c, id);
        if (t == null) return;
        Notifier.cancel(c, id);
        if (!t.daily && Scheduler.nextTime(c, t, System.currentTimeMillis()) < 0) {
            t.status = Task.MISSED;
            Store.put(c, t);
        }
    }

    public static void snooze(Context c, int id, long ms) {
        Task t = Store.find(c, id);
        if (t == null) return;
        long now = System.currentTimeMillis();
        List<Long> keep = new ArrayList<>();
        for (long x : t.snoozes) if (x > now) keep.add(x);
        keep.add(now + ms);
        while (keep.size() > Scheduler.MAX - Scheduler.SLOT_MAX) keep.remove(0);
        t.snoozes = keep;
        if (t.status == Task.MISSED) t.status = Task.PENDING;
        Notifier.cancel(c, id);
        Store.put(c, t);
        Scheduler.schedule(c, t);
    }

    public static void toTomorrow(Context c, int id) {
        Task t = Store.find(c, id);
        if (t == null || t.daily) return;
        t.day = Util.addDays(today(), 1);
        t.snoozes.clear();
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
