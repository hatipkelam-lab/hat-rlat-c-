package com.hatirlatici.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class ActionReceiver extends BroadcastReceiver {
    static final String DONE = "com.hatirlatici.DONE";
    static final String NOT = "com.hatirlatici.NOT";
    static final String SNOOZE = "com.hatirlatici.SNOOZE";

    @Override
    public void onReceive(Context c, Intent intent) {
        int id = intent.getIntExtra("id", -1);
        String a = intent.getAction();
        if (a == null || id < 0) return;
        if (a.equals(DONE)) TaskActions.done(c, id);
        else if (a.equals(NOT)) TaskActions.notDone(c, id);
        else if (a.equals(SNOOZE)) TaskActions.snooze(c, id, 3600000L);
    }
}
