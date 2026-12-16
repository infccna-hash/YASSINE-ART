package com.yassine.art;

import android.Manifest;
import android.app.Activity;
import android.app.NotificationManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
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
            if (on && !notificationsAllowed()) askPermission();
        } catch (Exception ignored) { }
    }

    @JavascriptInterface
    public void testReminder() { Reminders.notify(act, 0); }

    @JavascriptInterface
    public boolean notificationsAllowed() {
        if (Build.VERSION.SDK_INT >= 33 && act.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return false;
        NotificationManager nm = (NotificationManager) act.getSystemService(Context.NOTIFICATION_SERVICE);
        return nm == null || nm.areNotificationsEnabled();
    }

    private void askPermission() {
        if (Build.VERSION.SDK_INT >= 33) {
            act.runOnUiThread(() -> act.requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 41));
        }
    }
}
