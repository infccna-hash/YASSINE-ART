package com.yassine.art;

import android.Manifest;
import android.app.Activity;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.webkit.JavascriptInterface;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Lets the page read and change reminders. Exposed to JavaScript as window.ArtBridge. */
public class Bridge {
    private final Activity act;

    Bridge(Activity a) { act = a; }

    @JavascriptInterface
    public String getReminders() {
        try {
            JSONObject o = new JSONObject();
            o.put("on", Reminders.isOn(act));
            JSONArray arr = new JSONArray();
            for (String t : Reminders.times(act)) arr.put(t);
            o.put("times", arr);
            o.put("allowed", notificationsAllowed());
            o.put("exact", Reminders.canExact(act));
            o.put("battery", Reminders.batteryFree(act));
            o.put("next", Reminders.prefs(act).getLong("next", 0));
            o.put("maker", Build.MANUFACTURER);
            o.put("model", Build.MODEL);
            o.put("android", Build.VERSION.RELEASE);
            o.put("sdk", Build.VERSION.SDK_INT);
            return o.toString();
        } catch (Exception e) {
            return "{\"on\":false,\"times\":[],\"allowed\":false}";
        }
    }

    @JavascriptInterface
    public void setReminders(String json) {
        try {
            JSONObject o = new JSONObject(json);
            JSONArray arr = o.getJSONArray("times");
            List<String> ts = new ArrayList<>();
            for (int i = 0; i < arr.length(); i++) ts.add(arr.getString(i));
            boolean on = o.getBoolean("on");
            Reminders.save(act, on, ts);
            if (on && !notificationsAllowed()) askNotifications();
        } catch (Exception ignored) { }
    }

    @JavascriptInterface
    public void testReminder() {
        if (!notificationsAllowed()) { askNotifications(); return; }
        Reminders.notify(act, 0);
    }

    @JavascriptInterface
    public void testInOneMinute() {
        if (!notificationsAllowed()) { askNotifications(); return; }
        Reminders.scheduleTest(act);
    }

    @JavascriptInterface
    public boolean notificationsAllowed() {
        if (Build.VERSION.SDK_INT >= 33 && act.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return false;
        NotificationManager nm = (NotificationManager) act.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null && !nm.areNotificationsEnabled()) return false;
        return Reminders.channelOn(act);
    }

    @JavascriptInterface
    public void askNotifications() {
        act.runOnUiThread(() -> {
            if (Build.VERSION.SDK_INT >= 33 && act.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                    && !act.getSharedPreferences(Reminders.PREFS, Context.MODE_PRIVATE).getBoolean("asked", false)) {
                act.getSharedPreferences(Reminders.PREFS, Context.MODE_PRIVATE).edit().putBoolean("asked", true).apply();
                act.requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 41);
            } else {
                openNotificationSettings();
            }
        });
    }

    @JavascriptInterface
    public void openNotificationSettings() {
        act.runOnUiThread(() -> {
            try {
                Intent i = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, act.getPackageName());
                act.startActivity(i);
            } catch (Exception e) { openAppSettings(); }
        });
    }

    @JavascriptInterface
    public void openExactAlarmSettings() {
        act.runOnUiThread(() -> {
            try {
                if (Build.VERSION.SDK_INT >= 31) {
                    act.startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + act.getPackageName())));
                    return;
                }
            } catch (Exception ignored) { }
            openAppSettings();
        });
    }

    @JavascriptInterface
    public void openBatterySettings() {
        act.runOnUiThread(() -> {
            try {
                act.startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + act.getPackageName())));
            } catch (Exception e) {
                try { act.startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)); } catch (Exception e2) { openAppSettings(); }
            }
        });
    }

    @JavascriptInterface
    public void openAppSettings() {
        act.runOnUiThread(() -> {
            try {
                act.startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + act.getPackageName())));
            } catch (Exception ignored) { }
        });
    }
}
