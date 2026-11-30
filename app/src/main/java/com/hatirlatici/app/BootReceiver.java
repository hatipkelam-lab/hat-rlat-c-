package com.hatirlatici.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent intent) {
        for (Task t : Store.load(c)) if (t.status != Task.DONE) Scheduler.schedule(c, t);
    }
}
