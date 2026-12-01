package com.hatirlatici.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class AlarmReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent intent) {
        Task t = Store.find(c, intent.getIntExtra("id", -1));
        if (t == null || t.status == Task.DONE) return;
        boolean doneToday = t.daily && t.doneDay == Util.startOfDay(System.currentTimeMillis());
        if (!doneToday) Notifier.show(c, t);
        // Her gün işlerde bir sonraki günün alarmını kur
        if (t.daily) Scheduler.schedule(c, t);
    }
}
