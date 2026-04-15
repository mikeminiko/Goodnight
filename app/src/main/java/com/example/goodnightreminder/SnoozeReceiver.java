package com.example.goodnightreminder;

import android.app.AlarmManager;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Vibrator;

import java.util.Calendar;

public class SnoozeReceiver extends BroadcastReceiver {

    private static final String PREFS_NAME = "GoodNightPrefs";
    private static final String PREF_HOUR = "sleep_hour";
    private static final String PREF_MINUTE = "sleep_minute";
    private static final String PREF_SNOOZE_COUNT = "snooze_count";
    private static final int MAX_SNOOZE_COUNT = 2;
    private static final int MAIN_NOTIFICATION_ID = 1002;
    private static final int ALARM_REQUEST_CODE = 1002;

    @Override
    public void onReceive(Context context, Intent intent) {
        stopAlarmService(context);
        stopVibration(context);

        int snoozeMinutes = intent.getIntExtra("snooze_minutes", 5);

        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        int currentHour = prefs.getInt(PREF_HOUR, 23);
        int currentMinute = prefs.getInt(PREF_MINUTE, 0);
        int currentSnoozeCount = prefs.getInt(PREF_SNOOZE_COUNT, 0);

        currentMinute += snoozeMinutes;
        if (currentMinute >= 60) {
            currentHour += currentMinute / 60;
            currentMinute = currentMinute % 60;
        }
        if (currentHour >= 24) {
            currentHour = currentHour % 24;
        }

        SharedPreferences.Editor editor = prefs.edit();
        editor.putInt(PREF_HOUR, currentHour);
        editor.putInt(PREF_MINUTE, currentMinute);
        editor.putInt(PREF_SNOOZE_COUNT, currentSnoozeCount + 1);
        editor.apply();

        cancelPreviousNotification(context);
        cancelPreviousAlarm(context);

        scheduleNextReminder(context, currentHour, currentMinute);
    }

    private void stopAlarmService(Context context) {
        Intent serviceIntent = new Intent(context, AlarmService.class);
        context.stopService(serviceIntent);
    }

    private void stopVibration(Context context) {
        Vibrator vibrator = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
        if (vibrator != null) {
            vibrator.cancel();
        }
    }

    private void cancelPreviousNotification(Context context) {
        NotificationManager notificationManager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (notificationManager != null) {
            notificationManager.cancel(MAIN_NOTIFICATION_ID);
        }
    }

    private void cancelPreviousAlarm(Context context) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(context, AlarmReceiver.class);
        intent.setAction("ALARM_TRIGGER");
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context, ALARM_REQUEST_CODE, intent,
                PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent);
        }
    }

    private void scheduleNextReminder(Context context, int hour, int minute) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);

        Intent intent = new Intent(context, AlarmReceiver.class);
        intent.setAction("ALARM_TRIGGER");
        intent.putExtra("type", "main_reminder");

        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }
        PendingIntent pendingIntent = PendingIntent.getBroadcast(context, ALARM_REQUEST_CODE, intent, flags);

        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, hour);
        calendar.set(Calendar.MINUTE, minute);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);

        long triggerTime = calendar.getTimeInMillis();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent);
            }
        } else {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent);
        }
    }
}
