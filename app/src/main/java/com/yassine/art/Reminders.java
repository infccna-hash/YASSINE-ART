package com.yassine.art;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/** Daily gentle reminders, stored in SharedPreferences and scheduled with AlarmManager. */
public final class Reminders {
    static final String PREFS = "reminders";
    static final String CHANNEL = "galaxy_reminders";
    static final int MAX = 8;
    private static final String[] TEXTS = {
        "Your galaxy is listening. What do you feel right now?",
        "A small moment for you: give a feeling life.",
        "How is your inner sky at this moment?",
        "Every feeling is welcome in your galaxy.",
        "Pause for a breath. What is moving in you?"
    };

    private Reminders() {}

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    static boolean isOn(Context c) { return prefs(c).getBoolean("on", false); }

    static List<String> times(Context c) {
        String raw = prefs(c).getString("times", "10:00,15:00,21:00");
        List<String> out = new ArrayList<>();
        for (String t : raw.split(",")) {
            t = t.trim();
            if (t.matches("\\d{1,2}:\\d{2}") && out.size() < MAX) out.add(t);
        }
        return out;
    }

    static void save(Context c, boolean on, List<String> times) {
        StringBuilder sb = new StringBuilder();
        for (String t : times) { if (sb.length() > 0) sb.append(','); sb.append(t); }
        prefs(c).edit().putBoolean("on", on).putString("times", sb.toString()).apply();
        schedule(c);
    }

    private static PendingIntent pending(Context c, int i) {
        Intent it = new Intent(c, ReminderReceiver.class).setAction("com.yassine.art.REMIND").putExtra("i", i);
        return PendingIntent.getBroadcast(c, 100 + i, it, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static void schedule(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        for (int i = 0; i < MAX; i++) am.cancel(pending(c, i));
        if (!isOn(c)) return;
        List<String> ts = times(c);
        long now = System.currentTimeMillis();
        for (int i = 0; i < ts.size(); i++) {
            String[] hm = ts.get(i).split(":");
            Calendar cal = Calendar.getInstance();
            cal.set(Calendar.HOUR_OF_DAY, Integer.parseInt(hm[0]));
            cal.set(Calendar.MINUTE, Integer.parseInt(hm[1]));
            cal.set(Calendar.SECOND, 0);
            cal.set(Calendar.MILLISECOND, 0);
            if (cal.getTimeInMillis() <= now + 30000) cal.add(Calendar.DAY_OF_YEAR, 1);
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.getTimeInMillis(), pending(c, i));
        }
    }

    static void ensureChannel(Context c) {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = c.getSystemService(NotificationManager.class);
            if (nm != null && nm.getNotificationChannel(CHANNEL) == null) {
                NotificationChannel ch = new NotificationChannel(CHANNEL, "Galaxy reminders", NotificationManager.IMPORTANCE_DEFAULT);
                ch.setDescription("Gentle invitations to place a feeling");
                nm.createNotificationChannel(ch);
            }
        }
    }

    static void notify(Context c, int i) {
        ensureChannel(c);
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        Intent open = new Intent(c, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pi = PendingIntent.getActivity(c, 7, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        String text = TEXTS[(int) ((System.currentTimeMillis() / 3600000L + i) % TEXTS.length)];
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(c, CHANNEL) : new Notification.Builder(c);
        b.setSmallIcon(R.drawable.ic_stat)
            .setContentTitle("ART YASSINE")
            .setContentText(text)
            .setStyle(new Notification.BigTextStyle().bigText(text))
            .setColor(0xFFC3A6FF)
            .setContentIntent(pi)
            .setAutoCancel(true);
        try { nm.notify(1, b.build()); } catch (SecurityException ignored) { }
    }
}
