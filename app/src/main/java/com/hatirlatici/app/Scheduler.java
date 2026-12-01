package com.hatirlatici.app;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Scheduler {
    static final int MAX = 16, SLOT_MAX = 8;

    /** Bir saatin bir sonraki çalma zamanı (tek seferlikte geçmişte olabilir). */
    public static long slotTime(Context c, Task t, int slot, long now) {
        int m = Prefs.resolve(c, slot);
        if (!t.daily) return Util.at(t.day, m);
        long today = Util.startOfDay(now);
        long at = Util.at(today, m);
        if (at <= now || t.doneDay == today) at = Util.at(Util.addDays(today, 1), m);
        return at;
    }

    /** Görev için tüm hatırlatma zamanları, sıralı. */
    public static List<Long> allTimes(Context c, Task t, long now) {
        List<Long> out = new ArrayList<>();
        for (int s : t.slots) out.add(slotTime(c, t, s, now));
        for (long z : t.snoozes) if (z > now) out.add(z);
        Collections.sort(out);
        return out;
    }

    public static long nextTime(Context c, Task t, long now) {
        for (long x : allTimes(c, t, now)) if (x > now) return x;
        return -1;
    }

    static PendingIntent alarmIntent(Context c, int id, int idx) {
        Intent i = new Intent(c, AlarmReceiver.class);
        i.setAction("com.hatirlatici.ALARM." + id + "." + idx);
        i.putExtra("id", id);
        return PendingIntent.getBroadcast(c, id * MAX + idx, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    public static void schedule(Context c, Task t) {
        cancel(c, t);
        if (t.status == Task.DONE) return;
        long now = System.currentTimeMillis();
        for (int i = 0; i < t.slots.size() && i < SLOT_MAX; i++) {
            long at = slotTime(c, t, t.slots.get(i), now);
            if (at > now) set(c, at, alarmIntent(c, t.id, i));
        }
        int j = 0;
        for (long z : t.snoozes) {
            if (z <= now || j >= MAX - SLOT_MAX) continue;
            set(c, z, alarmIntent(c, t.id, SLOT_MAX + j));
            j++;
        }
    }

    private static void set(Context c, long at, PendingIntent pi) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        boolean exact = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms();
        try {
            if (exact) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
        } catch (SecurityException e) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
        }
    }

    public static void cancel(Context c, Task t) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        for (int i = 0; i < MAX; i++) am.cancel(alarmIntent(c, t.id, i));
    }

    public static void rescheduleAll(Context c) {
        for (Task t : Store.load(c)) schedule(c, t);
    }
}
