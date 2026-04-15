package com.example.goodnightreminder;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;
import android.os.Vibrator;

import androidx.core.app.NotificationCompat;

public class AlarmService extends Service {

    private static final String CHANNEL_ID = "AlarmServiceChannel";
    private static final int SERVICE_NOTIFICATION_ID = 2001;
    private static final String PREFS_NAME = "GoodNightPrefs";

    private Vibrator vibrator;
    private PowerManager.WakeLock wakeLock;

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        wakeUpDevice();
        startContinuousVibration();
        showNotification();

        return START_STICKY;
    }

    private void wakeUpDevice() {
        PowerManager powerManager = (PowerManager) getSystemService(Context.POWER_SERVICE);
        if (powerManager != null) {
            wakeLock = powerManager.newWakeLock(
                    PowerManager.FULL_WAKE_LOCK | PowerManager.ACQUIRE_CAUSES_WAKEUP | PowerManager.ON_AFTER_RELEASE,
                    "GoodNightReminder:ServiceWakeLock");
            wakeLock.acquire(60000);
        }
    }

    private void startContinuousVibration() {
        vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
        if (vibrator != null && vibrator.hasVibrator()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(android.os.VibrationEffect.createWaveform(
                        new long[]{0, 500, 200, 500, 200, 500, 200, 500, 200, 500},
                        0));
            } else {
                long[] pattern = {0, 500, 200, 500, 200, 500, 200, 500, 200, 500};
                vibrator.vibrate(pattern, 0);
            }
        }
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            CharSequence name = "Alarm Service";
            String description = "Foreground service for alarm vibration";
            int importance = NotificationManager.IMPORTANCE_HIGH;
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, name, importance);
            channel.setDescription(description);

            NotificationManager notificationManager = getSystemService(NotificationManager.class);
            if (notificationManager != null) {
                notificationManager.createNotificationChannel(channel);
            }
        }
    }

    private void showNotification() {
        Intent intent = new Intent(this, MainActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(this, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        int snoozeCount = prefs.getInt("snooze_count", 0);

        String title, content;
        if (snoozeCount >= 2) {
            title = getString(R.string.final_reminder_title);
            content = getString(R.string.final_reminder_content);
        } else {
            title = getString(R.string.main_reminder_title);
            content = getString(R.string.main_reminder_content);
        }

        Uri alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle(title)
                .setContentText(content)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentIntent(pendingIntent)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setSound(alarmSound)
                .setVibrate(new long[]{0, 1000, 300, 1000})
                .setFullScreenIntent(pendingIntent, true);

        if (snoozeCount < 2) {
            Intent snooze10Intent = new Intent(this, SnoozeReceiver.class);
            snooze10Intent.putExtra("snooze_minutes", 10);
            PendingIntent snooze10PendingIntent = PendingIntent.getBroadcast(this, 10, snooze10Intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

            Intent snooze5Intent = new Intent(this, SnoozeReceiver.class);
            snooze5Intent.putExtra("snooze_minutes", 5);
            PendingIntent snooze5PendingIntent = PendingIntent.getBroadcast(this, 5, snooze5Intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

            builder.addAction(android.R.drawable.ic_lock_idle_alarm,
                    getString(R.string.snooze_10), snooze10PendingIntent);
            builder.addAction(android.R.drawable.ic_lock_idle_alarm,
                    getString(R.string.snooze_5), snooze5PendingIntent);
        }

        Intent goToSleepIntent = new Intent(this, SleepReceiver.class);
        PendingIntent goToSleepPendingIntent = PendingIntent.getBroadcast(this, 1, goToSleepIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        builder.addAction(android.R.drawable.ic_lock_power_off,
                getString(R.string.go_to_sleep_action), goToSleepPendingIntent);

        Notification notification = builder.build();
        startForeground(SERVICE_NOTIFICATION_ID, notification);
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        stopVibration();
        if (wakeLock != null && wakeLock.isHeld()) {
            wakeLock.release();
        }
    }

    private void stopVibration() {
        if (vibrator != null) {
            vibrator.cancel();
        }
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
