package com.hatirlatici.app;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

public class Scheduler {
    static final int MAX = 16;

    static PendingIntent alarmIntent(Context c, int id, int slot) {
        Intent i = new Intent(c, AlarmReceiver.class);
        i.setAction("com.hatirlatici.ALARM." + id + "." + slot);
        i.putExtra("id", id);
        return PendingIntent.getBroadcast(c, id * MAX + slot, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    public static void schedule(Context c, Task t) {
        cancel(c, t);
        if (t.status == Task.DONE) return;
        AlarmManager am = c.getSystemService(AlarmManager.class);
        long now = System.currentTimeMillis();
        for (int i = 0; i < t.times.size() && i < MAX; i++) {
            long at = t.times.get(i);
            if (at <= now) continue;
            PendingIntent pi = alarmIntent(c, t.id, i);
            boolean exact = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms();
            try {
                if (exact) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
                else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
            } catch (SecurityException e) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
            }
        }
    }

    public static void cancel(Context c, Task t) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        for (int i = 0; i < MAX; i++) am.cancel(alarmIntent(c, t.id, i));
    }
}
