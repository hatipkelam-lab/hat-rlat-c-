package com.hatirlatici.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class AlarmReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent intent) {
        Task t = Store.find(c, intent.getIntExtra("id", -1));
        if (t == null || t.status == Task.DONE) return;
        Notifier.show(c, t);
    }
}
