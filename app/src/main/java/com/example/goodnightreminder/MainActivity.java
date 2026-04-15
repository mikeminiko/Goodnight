package com.example.goodnightreminder;

import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import android.Manifest;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Calendar;

public class MainActivity extends AppCompatActivity {

    private static final String PREFS_NAME = "GoodNightPrefs";
    private static final String PREF_HOUR = "sleep_hour";
    private static final String PREF_MINUTE = "sleep_minute";
    private static final String PREF_SNOOZE_COUNT = "snooze_count";
    private static final int REQUEST_NOTIFICATION_PERMISSION = 101;
    private static final int REQUEST_ALARM_PERMISSION = 102;
    private static final int PRE_REMINDER_MINUTES = 10;
    private static final int PRE_ALARM_REQUEST_CODE = 1001;
    private static final int MAIN_ALARM_REQUEST_CODE = 1002;

    private TextView tvSleepTime;
    private TextView tvCountdown;
    private CardView btnSetTime;
    private CardView btnSleepNow;
    private CardView btnQuick10;
    private CardView btnQuick30;
    private CardView btnQuick60;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvSleepTime = findViewById(R.id.tvSleepTime);
        tvCountdown = findViewById(R.id.tvCountdown);
        btnSetTime = findViewById(R.id.btnSetTime);
        btnSleepNow = findViewById(R.id.btnSleepNow);
        btnQuick10 = findViewById(R.id.btnQuick10);
        btnQuick30 = findViewById(R.id.btnQuick30);
        btnQuick60 = findViewById(R.id.btnQuick60);

        updateSleepTimeDisplay();
        updateCountdown();
        requestNotificationPermission();
        checkAlarmPermission();
        resetSnoozeCount();

        btnSetTime.setOnClickListener(v -> {
            if (checkNotificationPermission()) {
                showTimePicker();
            } else {
                requestNotificationPermission();
            }
        });

        btnSleepNow.setOnClickListener(v -> lockScreen());

        btnQuick10.setOnClickListener(v -> setQuickTime(10));
        btnQuick30.setOnClickListener(v -> setQuickTime(30));
        btnQuick60.setOnClickListener(v -> setQuickTime(60));
    }

    private void setQuickTime(int minutesLater) {
        Calendar now = Calendar.getInstance();
        now.add(Calendar.MINUTE, minutesLater);
        int hour = now.get(Calendar.HOUR_OF_DAY);
        int minute = now.get(Calendar.MINUTE);

        saveSleepTime(hour, minute);
        resetSnoozeCount();
        scheduleReminders(hour, minute);
        updateSleepTimeDisplay();
        updateCountdown();

        Toast.makeText(this, String.format("将在 %d 分钟后提醒", minutesLater), Toast.LENGTH_SHORT).show();
    }

    private void resetSnoozeCount() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        editor.putInt(PREF_SNOOZE_COUNT, 0);
        editor.apply();
    }

    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.POST_NOTIFICATIONS},
                        REQUEST_NOTIFICATION_PERMISSION);
            }
        }
    }

    private boolean checkNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    == PackageManager.PERMISSION_GRANTED;
        }
        return true;
    }

    private void checkAlarmPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
            if (!alarmManager.canScheduleExactAlarms()) {
                Toast.makeText(this, R.string.alarm_permission_message, Toast.LENGTH_LONG).show();
                Intent intent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                startActivityForResult(intent, REQUEST_ALARM_PERMISSION);
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_NOTIFICATION_PERMISSION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "通知权限已开启", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "请在设置中开启通知权限，否则无法接收提醒", Toast.LENGTH_LONG).show();
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_ALARM_PERMISSION) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
                if (!alarmManager.canScheduleExactAlarms()) {
                    Toast.makeText(this, R.string.alarm_permission_message, Toast.LENGTH_LONG).show();
                }
            }
        }
    }

    private void showTimePicker() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        int hour = prefs.getInt(PREF_HOUR, 23);
        int minute = prefs.getInt(PREF_MINUTE, 0);

        int theme = android.R.style.Theme_Holo_Light_Dialog_NoActionBar;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            theme = android.R.style.Theme_DeviceDefault_Light_Dialog_NoActionBar;
        }

        new android.app.TimePickerDialog(this, theme, (view, hourOfDay, minute1) -> {
            if (hourOfDay < 0 || hourOfDay > 23) {
                Toast.makeText(MainActivity.this, "请设置有效的时间（0-23点）", Toast.LENGTH_SHORT).show();
                return;
            }
            saveSleepTime(hourOfDay, minute1);
            resetSnoozeCount();
            scheduleReminders(hourOfDay, minute1);
            updateSleepTimeDisplay();
            updateCountdown();

            Calendar now = Calendar.getInstance();
            Calendar alarmTime = Calendar.getInstance();
            alarmTime.set(Calendar.HOUR_OF_DAY, hourOfDay);
            alarmTime.set(Calendar.MINUTE, minute1);
            alarmTime.set(Calendar.SECOND, 0);
            alarmTime.set(Calendar.MILLISECOND, 0);

            if (alarmTime.before(now) || alarmTime.equals(now)) {
                alarmTime.add(Calendar.DAY_OF_MONTH, 1);
            }

            long diff = alarmTime.getTimeInMillis() - now.getTimeInMillis();
            long hours = diff / (1000 * 60 * 60);
            long minutesLeft = (diff % (1000 * 60 * 60)) / (1000 * 60);

            Toast.makeText(MainActivity.this,
                    String.format("提醒已设置，将在 %d小时%d分钟后提醒", hours, minutesLeft),
                    Toast.LENGTH_LONG).show();
        }, hour, minute, true).show();
    }

    private void saveSleepTime(int hour, int minute) {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        editor.putInt(PREF_HOUR, hour);
        editor.putInt(PREF_MINUTE, minute);
        editor.apply();
    }

    private void updateSleepTimeDisplay() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        int hour = prefs.getInt(PREF_HOUR, -1);
        int minute = prefs.getInt(PREF_MINUTE, -1);

        if (hour == -1 || minute == -1) {
            tvSleepTime.setText(getString(R.string.not_set));
            tvCountdown.setText("");
        } else {
            String time = String.format("%02d:%02d", hour, minute);
            tvSleepTime.setText(time);
        }
    }

    private void updateCountdown() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        int hour = prefs.getInt(PREF_HOUR, -1);
        int minute = prefs.getInt(PREF_MINUTE, -1);

        if (hour == -1 || minute == -1) {
            tvCountdown.setText("");
            return;
        }

        Calendar now = Calendar.getInstance();
        Calendar alarmTime = Calendar.getInstance();
        alarmTime.set(Calendar.HOUR_OF_DAY, hour);
        alarmTime.set(Calendar.MINUTE, minute);
        alarmTime.set(Calendar.SECOND, 0);
        alarmTime.set(Calendar.MILLISECOND, 0);

        if (alarmTime.before(now) || alarmTime.equals(now)) {
            alarmTime.add(Calendar.DAY_OF_MONTH, 1);
        }

        long diff = alarmTime.getTimeInMillis() - now.getTimeInMillis();
        long hours = diff / (1000 * 60 * 60);
        long minutesLeft = (diff % (1000 * 60 * 60)) / (1000 * 60);

        if (hours > 0) {
            tvCountdown.setText(String.format("还有 %d 小时 %d 分钟", hours, minutesLeft));
        } else if (minutesLeft > 0) {
            tvCountdown.setText(String.format("还有 %d 分钟", minutesLeft));
        } else {
            tvCountdown.setText("");
        }
    }

    private void scheduleReminders(int hour, int minute) {
        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        
        cancelAlarms(alarmManager);

        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, hour);
        calendar.set(Calendar.MINUTE, minute);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);

        Calendar now = Calendar.getInstance();
        if (calendar.before(now) || calendar.equals(now)) {
            calendar.add(Calendar.DAY_OF_MONTH, 1);
        }

        long mainTime = calendar.getTimeInMillis();

        Intent mainIntent = new Intent(this, AlarmReceiver.class);
        mainIntent.putExtra("type", "main_reminder");
        PendingIntent mainPendingIntent = PendingIntent.getBroadcast(
                this, MAIN_ALARM_REQUEST_CODE, mainIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP, mainTime, mainPendingIntent);
            } else {
                Toast.makeText(this, R.string.alarm_permission_message, Toast.LENGTH_LONG).show();
            }
        } else {
            alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP, mainTime, mainPendingIntent);
        }

        long diffMinutes = (mainTime - now.getTimeInMillis()) / (1000 * 60);
        if (diffMinutes >= PRE_REMINDER_MINUTES) {
            long preTime = mainTime - (PRE_REMINDER_MINUTES * 60 * 1000);

            Intent preIntent = new Intent(this, AlarmReceiver.class);
            preIntent.putExtra("type", "pre_reminder");
            PendingIntent prePendingIntent = PendingIntent.getBroadcast(
                    this, PRE_ALARM_REQUEST_CODE, preIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP, preTime, prePendingIntent);
                }
            } else {
                alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP, preTime, prePendingIntent);
            }
        }

        Toast.makeText(this, "提醒已设置", Toast.LENGTH_SHORT).show();
    }

    private void cancelAlarms(AlarmManager alarmManager) {
        Intent preIntent = new Intent(this, AlarmReceiver.class);
        PendingIntent prePendingIntent = PendingIntent.getBroadcast(
                this, PRE_ALARM_REQUEST_CODE, preIntent,
                PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
        if (prePendingIntent != null) {
            alarmManager.cancel(prePendingIntent);
        }

        Intent mainIntent = new Intent(this, AlarmReceiver.class);
        PendingIntent mainPendingIntent = PendingIntent.getBroadcast(
                this, MAIN_ALARM_REQUEST_CODE, mainIntent,
                PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
        if (mainPendingIntent != null) {
            alarmManager.cancel(mainPendingIntent);
        }
    }

    private void lockScreen() {
        try {
            Intent intent = new Intent(Intent.ACTION_MAIN);
            intent.addCategory(Intent.CATEGORY_HOME);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);

            android.os.PowerManager pm = (android.os.PowerManager) getSystemService(Context.POWER_SERVICE);
            if (pm != null) {
                android.os.PowerManager.WakeLock wakeLock = pm.newWakeLock(
                        android.os.PowerManager.PARTIAL_WAKE_LOCK,
                        "GoodNightReminder:LockScreen");
                wakeLock.acquire(1000);
            }

            Class<?> serviceManagerClass = Class.forName("android.os.ServiceManager");
            java.lang.reflect.Method getServiceMethod = serviceManagerClass.getMethod("getService", String.class);
            Object windowManagerService = getServiceMethod.invoke(null, "window");

            Class<?> iWindowManagerClass = Class.forName("android.view.IWindowManager$Stub");
            java.lang.reflect.Method asInterfaceMethod = iWindowManagerClass.getMethod("asInterface", android.os.IBinder.class);
            Object iWindowManager = asInterfaceMethod.invoke(null, windowManagerService);

            java.lang.reflect.Method lockNowMethod = iWindowManager.getClass().getMethod("lockNow");
            lockNowMethod.invoke(iWindowManager);

        } catch (Exception e) {
            Toast.makeText(this, "锁屏功能需要系统权限", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateSleepTimeDisplay();
        updateCountdown();
    }
}
