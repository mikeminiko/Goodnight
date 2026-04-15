# 🌙 晚安提醒 App

一款帮助用户养成规律作息习惯的 Android 晚安提醒应用，通过智能提醒和人性化的拖延机制，温柔地引导用户按时入睡。

## 📱 功能特点

| 功能 | 描述 |
|------|------|
| **⏰ 时间设置** | 自定义睡觉时间，支持快捷设置（10/30/60分钟后提醒） |
| **🔔 双重提醒** | 睡前10分钟预备通知 + 到点正式振动提醒 |
| **😴 智能拖延** | 支持两次拖延（5分钟/10分钟），帮助用户灵活调整 |
| **⚠️ 强制提醒** | 两次拖延后仅显示"立马睡"选项，强制用户入睡 |
| **🔒 一键锁屏** | 点击"立马睡"按钮直接锁屏，快速进入睡眠状态 |
| **🔊 持续振动** | 提醒振动持续直到用户做出选择，确保不被忽略 |

## 🎯 设计理念

- **深色主题**：护眼的午夜紫蓝色调，适合夜间使用
- **极简界面**：操作简单直观，一键设置
- **人性拖延**：允许合理延迟，避免用户抵触
- **强制机制**：两次拖延后强制提醒，确保按时入睡

## 🏗️ 项目结构

```
GoodNightReminder/
├── app/
│   ├── src/
│   │   └── main/
│   │       ├── java/com/example/goodnightreminder/
│   │       │   ├── MainActivity.java      # 主界面
│   │       │   ├── AlarmReceiver.java     # 闹钟接收器
│   │       │   ├── AlarmService.java      # 前台服务（振动）
│   │       │   ├── SnoozeReceiver.java    # 拖延接收器
│   │       │   └── SleepReceiver.java     # 睡眠接收器
│   │       ├── res/
│   │       │   ├── layout/
│   │       │   │   └── activity_main.xml  # 主界面布局
│   │       │   ├── values/
│   │       │   │   ├── colors.xml         # 颜色配置
│   │       │   │   ├── strings.xml        # 字符串资源
│   │       │   │   └── styles.xml         # 样式配置
│   │       │   └── drawable/
│   │       │       └── ic_moon.xml        # 月亮图标
│   │       └── AndroidManifest.xml        # 应用配置
│   └── build.gradle                       # 构建配置
├── build.gradle                           # 项目构建配置
└── gradle/wrapper/                        # Gradle 包装器
```

## 🔄 业务流程

### 整体流程

```mermaid
flowchart TD
    A[用户设置睡觉时间] --> B[保存到 SharedPreferences]
    B --> C[调度闹钟提醒]
    C --> D{到点触发}
    D -->|睡前10分钟| E[显示预备通知]
    D -->|正式时间| F[启动前台服务]
    F --> G[开始持续振动]
    G --> H[显示通知按钮]
    H -->|再拖5分钟| I[snoozeCount+1]
    H -->|再拖10分钟| I
    H -->|立马睡| J[停止振动]
    I --> K[重新调度闹钟]
    K --> D
    J --> L[重置 snoozeCount]
    L --> M[锁屏处理]
```

### 提醒机制

| 提醒次数 | snoozeCount | 显示按钮 | 振动 |
|----------|-------------|----------|------|
| 第一次 | 0 | 再拖10分钟、再拖5分钟、立马睡 | ✅ |
| 第二次 | 1 | 再拖10分钟、再拖5分钟、立马睡 | ✅ |
| 第三次 | 2 | 立马睡（强制） | ✅ |

### 类职责说明

| 类名 | 职责 | 关键方法 |
|------|------|----------|
| **MainActivity** | 主界面，时间设置 | `showTimePicker()`, `scheduleReminders()` |
| **AlarmReceiver** | 接收闹钟触发 | `onReceive()` → 启动 AlarmService |
| **AlarmService** | 前台服务，持续振动 | `startContinuousVibration()` |
| **SnoozeReceiver** | 处理拖延请求 | `stopAlarmService()` → 重新调度 |
| **SleepReceiver** | 处理睡眠请求 | `stopAlarmService()` → 锁屏 |

## 🚀 核心实现

### 1. 闹钟调度

```java
// MainActivity.java - 调度闹钟
private void scheduleReminders(int hour, int minute) {
    AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
    
    Calendar calendar = Calendar.getInstance();
    calendar.set(Calendar.HOUR_OF_DAY, hour);
    calendar.set(Calendar.MINUTE, minute);
    calendar.set(Calendar.SECOND, 0);
    calendar.set(Calendar.MILLISECOND, 0);

    Intent intent = new Intent(this, AlarmReceiver.class);
    intent.putExtra("type", "main_reminder");
    PendingIntent pendingIntent = PendingIntent.getBroadcast(
            this, MAIN_ALARM_REQUEST_CODE, intent,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

    // 使用精确闹钟
    alarmManager.setExactAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), pendingIntent);
}
```

### 2. 持续振动

```java
// AlarmService.java - 启动持续振动
private void startContinuousVibration() {
    Vibrator vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
    if (vibrator != null && vibrator.hasVibrator()) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createWaveform(
                    new long[]{0, 500, 200, 500, 200, 500, 200, 500, 200, 500},
                    0)); // 0 = 无限循环
        } else {
            long[] pattern = {0, 500, 200, 500, 200, 500, 200, 500, 200, 500};
            vibrator.vibrate(pattern, 0);
        }
    }
}
```

### 3. 拖延处理

```java
// SnoozeReceiver.java - 处理拖延
@Override
public void onReceive(Context context, Intent intent) {
    stopAlarmService(context);  // 停止振动服务
    stopVibration(context);     // 确保振动停止

    int snoozeMinutes = intent.getIntExtra("snooze_minutes", 5);
    
    // 更新睡眠时间
    SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    int currentMinute = prefs.getInt(PREF_MINUTE, 0);
    currentMinute += snoozeMinutes;
    
    // 更新拖延计数
    SharedPreferences.Editor editor = prefs.edit();
    editor.putInt(PREF_MINUTE, currentMinute);
    editor.putInt(PREF_SNOOZE_COUNT, prefs.getInt(PREF_SNOOZE_COUNT, 0) + 1);
    editor.apply();

    // 重新调度闹钟
    scheduleNextReminder(context, prefs.getInt(PREF_HOUR, 23), currentMinute);
}
```

### 4. 锁屏实现

```java
// SleepReceiver.java - 锁屏处理
private void lockScreen(Context context) {
    try {
        // 返回主屏幕
        Intent homeIntent = new Intent(Intent.ACTION_MAIN);
        homeIntent.addCategory(Intent.CATEGORY_HOME);
        homeIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(homeIntent);

        // 通过反射调用系统锁屏
        Class<?> serviceManagerClass = Class.forName("android.os.ServiceManager");
        Method getServiceMethod = serviceManagerClass.getMethod("getService", String.class);
        Object windowManagerService = getServiceMethod.invoke(null, "window");

        Class<?> iWindowManagerClass = Class.forName("android.view.IWindowManager$Stub");
        Method asInterfaceMethod = iWindowManagerClass.getMethod("asInterface", IBinder.class);
        Object iWindowManager = asInterfaceMethod.invoke(null, windowManagerService);

        Method lockNowMethod = iWindowManager.getClass().getMethod("lockNow");
        lockNowMethod.invoke(iWindowManager);
    } catch (Exception e) {
        e.printStackTrace();
    }
}
```

## 📋 权限说明

| 权限 | 用途 |
|------|------|
| `SCHEDULE_EXACT_ALARM` | 精确调度闹钟 |
| `WAKE_LOCK` | 唤醒设备 |
| `VIBRATE` | 振动提醒 |
| `FOREGROUND_SERVICE` | 前台服务 |
| `POST_NOTIFICATIONS` | 发送通知 |

## 🛠️ 技术栈

- **语言**: Java 8
- **框架**: Android SDK 34
- **构建工具**: Gradle 8.5
- **UI组件**: Material Design CardView

## 📦 安装方式

### 手动安装

```bash
# 构建 APK
./gradlew assembleDebug

# 安装到设备
adb install app/build/outputs/apk/debug/app-debug.apk
```

### Android Studio 运行

1. 打开项目
2. 连接 Android 设备或启动模拟器
3. 点击 Run 按钮

## 🎨 界面预览

```
┌─────────────────────────────┐
│        🌙 晚安              │
│      放松身心，准备入睡        │
├─────────────────────────────┤
│        预定时间              │
│      23:00                  │
│    还有 2小时 30分钟         │
├─────────────────────────────┤
│     [ 设置睡觉时间 ]          │
├─────────────────────────────┤
│        快捷设置              │
│  [10分钟] [30分钟] [60分钟]   │
├─────────────────────────────┤
│     [ 立马睡觉 ]             │
└─────────────────────────────┘
```

## 📝 更新日志

### v1.1.0 (2026-04-15)
- ✅ 优化安装包大小（从 81MB 降至 2.8MB）
- ✅ 优化耗电性能
- ✅ 全新深色主题 UI
- ✅ 修复振动不持续问题
- ✅ 修复提醒时间不准问题

### v1.0.0 (2026-04-14)
- ✅ 初始版本
- ✅ 基本提醒功能
- ✅ 拖延机制
- ✅ 锁屏功能

## 📄 许可证

MIT License

## 🤝 贡献

欢迎提交 Issue 和 Pull Request！

---

**晚安，好梦 🌙**
