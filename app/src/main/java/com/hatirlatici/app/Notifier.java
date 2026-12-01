package com.hatirlatici.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.Icon;

public class Notifier {
    static final String CHANNEL = "hatirlatmalar";
    static final int BORDO = 0xFF7D1D2F;
    static final int FLAGS = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;

    public static void ensureChannel(Context c) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        NotificationChannel ch = new NotificationChannel(CHANNEL, "Hatırlatmalar",
                NotificationManager.IMPORTANCE_HIGH);
        ch.setDescription("Gün içindeki işlerin için hatırlatmalar");
        ch.enableVibration(true);
        ch.enableLights(true);
        ch.setLightColor(BORDO);
        nm.createNotificationChannel(ch);
    }

    public static void show(Context c, Task t) {
        ensureChannel(c);
        Intent open = new Intent(c, MainActivity.class)
                .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent po = PendingIntent.getActivity(c, t.id, open, FLAGS);

        String body = t.daily ? "Bugün bunu yaptın mı?" : "Bunu yapacaktın. Yaptın mı?";
        Notification n = new Notification.Builder(c, CHANNEL)
                .setSmallIcon(R.drawable.ic_notif)
                .setColor(BORDO)
                .setContentTitle(t.text)
                .setContentText(body)
                .setStyle(new Notification.BigTextStyle().bigText(body))
                .setContentIntent(po)
                .setAutoCancel(true)
                .setShowWhen(true)
                .setCategory(Notification.CATEGORY_REMINDER)
                .addAction(action(c, t.id, ActionReceiver.DONE, 1, "Yaptım"))
                .addAction(action(c, t.id, ActionReceiver.NOT, 2, "Yapmadım"))
                .addAction(action(c, t.id, ActionReceiver.SNOOZE, 3, "1 saat sonra"))
                .build();
        c.getSystemService(NotificationManager.class).notify(t.id, n);
    }

    private static Notification.Action action(Context c, int id, String act, int code, String label) {
        Intent i = new Intent(c, ActionReceiver.class).setAction(act).putExtra("id", id);
        PendingIntent pi = PendingIntent.getBroadcast(c, id * 10 + code, i, FLAGS);
        return new Notification.Action.Builder(
                Icon.createWithResource(c, R.drawable.ic_notif), label, pi).build();
    }

    public static void cancel(Context c, int id) {
        c.getSystemService(NotificationManager.class).cancel(id);
    }
}
