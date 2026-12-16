package com.example.studenthubapp;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * Android runs this when an exam alarm (set by ReminderScheduler) goes off,
 * even if the app is closed. It only shows the notification. Registered in AndroidManifest.xml.
 */
public class ReminderReceiver extends BroadcastReceiver {

    // The names of the extras ReminderScheduler puts in the Intent.
    public static final String EXTRA_ID = "id";
    public static final String EXTRA_TITLE = "title";
    public static final String EXTRA_TEXT = "text";

    @Override
    public void onReceive(Context context, Intent intent) {
        String title = intent.getStringExtra(EXTRA_TITLE);
        String text = intent.getStringExtra(EXTRA_TEXT);
        if (title == null) {
            title = context.getString(R.string.exam_reminder_fallback_title);
        }
        if (text == null) {
            text = "";
        }
        // Each alarm has its own number, so two reminders do not replace each other.
        int id = intent.getIntExtra(EXTRA_ID, text.hashCode());
        NotificationHelper.show(context, NotificationHelper.CHANNEL_REMINDERS, id, title, text,
                ExamsActivity.class);
    }
}
