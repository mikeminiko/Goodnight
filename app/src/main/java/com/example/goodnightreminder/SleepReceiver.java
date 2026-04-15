package com.example.goodnightreminder;

import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Vibrator;

public class SleepReceiver extends BroadcastReceiver {

    private static final String PREFS_NAME = "GoodNightPrefs";
    private static final String PREF_SNOOZE_COUNT = "snooze_count";
    private static final int MAIN_NOTIFICATION_ID = 1002;

    @Override
    public void onReceive(Context context, Intent intent) {
        stopAlarmService(context);
        stopVibration(context);
        cancelNotification(context);
        resetSnoozeCount(context);
        lockScreen(context);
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

    private void cancelNotification(Context context) {
        NotificationManager notificationManager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (notificationManager != null) {
            notificationManager.cancel(MAIN_NOTIFICATION_ID);
        }
    }

    private void resetSnoozeCount(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        editor.putInt(PREF_SNOOZE_COUNT, 0);
        editor.apply();
    }

    private void lockScreen(Context context) {
        try {
            Intent homeIntent = new Intent(Intent.ACTION_MAIN);
            homeIntent.addCategory(Intent.CATEGORY_HOME);
            homeIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(homeIntent);

            Class<?> serviceManagerClass = Class.forName("android.os.ServiceManager");
            java.lang.reflect.Method getServiceMethod = serviceManagerClass.getMethod("getService", String.class);
            Object windowManagerService = getServiceMethod.invoke(null, "window");

            Class<?> iWindowManagerClass = Class.forName("android.view.IWindowManager$Stub");
            java.lang.reflect.Method asInterfaceMethod = iWindowManagerClass.getMethod("asInterface", android.os.IBinder.class);
            Object iWindowManager = asInterfaceMethod.invoke(null, windowManagerService);

            java.lang.reflect.Method lockNowMethod = iWindowManager.getClass().getMethod("lockNow");
            lockNowMethod.invoke(iWindowManager);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
