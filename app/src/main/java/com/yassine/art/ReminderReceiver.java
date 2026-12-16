package com.yassine.art;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class ReminderReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent intent) {
        String a = intent.getAction();
        if ("com.yassine.art.REMIND".equals(a)) {
            boolean test = intent.getBooleanExtra("test", false);
            if (test || Reminders.isOn(c)) Reminders.notify(c, intent.getIntExtra("i", 0));
            if (test) return;
        }
        // after a reminder, a reboot, an update or a clock change: plan the next ones
        Reminders.schedule(c);
    }
}
