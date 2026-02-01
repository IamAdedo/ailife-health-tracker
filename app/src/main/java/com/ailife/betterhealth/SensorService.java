package com.ailife.betterhealth;

import android.app.Notification;
import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.BatteryManager;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.util.Log;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.preference.PreferenceManager;

import com.smart.cc.stepcounter.PEDOMETERALG;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.HashSet;
import java.util.Set;
import android.content.BroadcastReceiver;
import android.content.IntentFilter;

public class SensorService extends Service {

    private static final String TAG = SensorService.class.getSimpleName();

    NotificationCompat.Builder builder;
    Runnable mRunnable;
    Handler m_Handler;
    Runnable measureRunnable;
    Handler measureHandler;
    int errorcount;
    int[] buffer = { 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0 };
    int steps;
    int previoussteps = 65536;
    int heartrate;
    int oxygen;
    boolean finished = true;
    static boolean isRunning = false;
    private boolean isIntentionalStop = false;
    private boolean isFirstStartCommand = true;
    private BroadcastReceiver shutdownReceiver;
    StringBuilder debugInfo;
    private PowerManager.WakeLock wakeLock;
    private WindowManager windowManager;
    private static TextView overlayView;
    private static Handler uiHandler;
    private static WindowManager.LayoutParams params;
    private SharedPreferences.OnSharedPreferenceChangeListener preferenceChangeListener;
    private boolean overlayDisabled = false;
    private String lastOverlayText = "";
    private boolean isMinimized = false;
    private int lastExpandedWidth = 200;
    private boolean touchDownAtEdge = false;
    private int minimizedSide = 0; // 0 = none, -1 = left, 1 = right

    private int dpToPx(int dp) {
        float density = getResources().getDisplayMetrics().density;
        return Math.round((float) dp * density);
    }

    @Override
    public void onCreate() {
        super.onCreate();
        Log.d(TAG, "onCreate called");
        isRunning = true;
        uiHandler = new Handler(Looper.getMainLooper());
        try {
            Log.d(TAG, "creating notification channel...");
            createNotificationChannel();
            Log.d(TAG, "notification channel created");

            Log.d(TAG, "getting notification...");
            Notification notification = getNotification();
            Log.d(TAG, "notification created, calling startForeground...");

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(1, notification, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH);
            } else {
                startForeground(1, notification);
            }
            Log.d(TAG, "startForeground called successfully in onCreate");

            windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
            SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
            preferenceChangeListener = new SharedPreferences.OnSharedPreferenceChangeListener() {
                @Override
                public void onSharedPreferenceChanged(SharedPreferences sharedPreferences, String key) {
                    if (key.equals("settingOverlayTypes")) {
                        updateOverlay();
                    } else if (key.equals("settingAlarmLogging") || key.equals("settingLogInterval")
                            || key.equals("settingWakeLock")) {
                        Log.d(TAG, "Logging or WakeLock settings changed, rescheduling...");
                        if (!sharedPreferences.getBoolean("settingAlarmLogging", false)) {
                            if (sharedPreferences.getBoolean("settingWakeLock", false)) {
                                acquireWakeLock();
                            } else {
                                releaseWakeLock();
                            }
                        }
                        if (mRunnable != null) {
                            m_Handler.removeCallbacksAndMessages(null);
                            mRunnable.run();
                        }
                    }
                }
            };
            sp.registerOnSharedPreferenceChangeListener(preferenceChangeListener);
            updateOverlay();

        } catch (Exception e) {
            Log.e(TAG, "Error calling startForeground in onCreate: " + e.getMessage(), e);
        }
    }

    private void registerShutdownReceiver() {
        shutdownReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                if (Intent.ACTION_SHUTDOWN.equals(intent.getAction())) {
                    isIntentionalStop = true;
                }
            }
        };
        IntentFilter filter = new IntentFilter(Intent.ACTION_SHUTDOWN);
        registerReceiver(shutdownReceiver, filter);
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    HWlayer hwlayer;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        Log.d(TAG, "onStartCommand called");
        if (intent != null && intent.getBooleanExtra("intentional_stop", false)) {
            isIntentionalStop = true;
            cancelLoggingAlarm();
            stopSelf();
            return START_NOT_STICKY;
        }
        isIntentionalStop = false;

        if (shutdownReceiver == null) {
            registerShutdownReceiver();
        }
        SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());

        if (isFirstStartCommand) {
            isFirstStartCommand = false;
            // Check for evidence of a crash from a previous run (Heartbeat persistence)
            if (sp.contains("service_last_alive_time")) {
                long lastAlive = sp.getLong("service_last_alive_time", 0);
                sp.edit().putLong("service_abnormal_stop_time", lastAlive).apply();
                sp.edit().remove("service_last_alive_time").apply();
                Log.w(TAG, "Detected previous abnormal stop (sticky restart) at " + lastAlive);
            }
        }

        // Initialize sensors and handlers before any intent processing
        hwlayer = HWlayer.getInstance(getApplicationContext());
        if (measureHandler == null)
            measureHandler = new Handler();
        if (measureRunnable == null) {
            measureRunnable = new Runnable() {
                @Override
                public void run() {
                    measureBloodOxygen();
                }
            };
        }
        if (m_Handler == null)
            m_Handler = new Handler();
        if (mRunnable == null) {
            mRunnable = new Runnable() {
                @Override
                public void run() {
                    debugInfo = new StringBuilder();
                    SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
                    if (finished && !hwlayer.isBusy()) {
                        if (sp.getBoolean("settingAlarmLogging", false)) {
                            acquireWakeLock();
                        }
                        BatteryManager batteryManager = (BatteryManager) getApplicationContext()
                                .getSystemService(Context.BATTERY_SERVICE);
                        if (sp.getBoolean("settingChargingDetection", false) &&
                                batteryManager.getIntProperty(
                                        batteryManager.BATTERY_PROPERTY_STATUS) != BatteryManager.BATTERY_STATUS_DISCHARGING
                                &&
                                batteryManager.getIntProperty(
                                        batteryManager.BATTERY_PROPERTY_STATUS) != BatteryManager.BATTERY_STATUS_UNKNOWN) {

                            builder.setContentTitle(getText(R.string.notification_waiting_data));
                            if (sp.getBoolean("settingDebugService", false)) {
                                builder.setContentText(getString(R.string.debug_charging)
                                        + batteryManager.getIntProperty(batteryManager.BATTERY_PROPERTY_STATUS));
                            }
                            NotificationManager notificationManager = getSystemService(NotificationManager.class);
                            notificationManager.notify(1, builder.build());
                        } else {
                            finished = false;
                            steps = oxygen = heartrate = 0;
                            Set<String> modes = sp.getStringSet("settingLogType",
                                    new HashSet<>(
                                            Arrays.asList(getResources().getStringArray(R.array.log_type_default))));
                            // ------------------step-----------------//
                            if (modes.contains("steps")) {
                                int currentsteps = hwlayer.steps();
                                if (previoussteps > 65535) {
                                    steps = 0;
                                } else {
                                    if (previoussteps > currentsteps) {
                                        if (previoussteps > 60000) {
                                            steps = (65536 - previoussteps) + currentsteps;// overflow
                                        }
                                    } else {
                                        steps = currentsteps - previoussteps;
                                    }
                                }
                                debugInfo.append(getString(R.string.debug_raw_steps));
                                debugInfo.append(currentsteps);
                                debugInfo.append(", ");
                                debugInfo.append(getString(R.string.debug_prev_steps));
                                debugInfo.append(previoussteps);
                                debugInfo.append(", ");
                                debugInfo.append(getString(R.string.debug_steps));
                                debugInfo.append(steps);
                                debugInfo.append(", ");
                                previoussteps = currentsteps;

                            }
                            // -------------heart--------------//
                            boolean measurementStarted = false;
                            if (modes.contains("heartrate")) {
                                if (measureHeartRate()) {
                                    measurementStarted = true;
                                }
                            } else if (modes.contains("bloodoxygen")) {
                                if (measureBloodOxygen()) {
                                    measurementStarted = true;
                                }
                            }

                            if (!measurementStarted) {
                                setFinished();
                            }
                        }
                    } else {
                        debugInfo.append("previous task is not finished");
                    }
                    // ------------------loop-----------------//
                    // Heartbeat: Update last alive time
                    sp.edit().putLong("service_last_alive_time", System.currentTimeMillis()).apply();

                    m_Handler.removeCallbacksAndMessages(null);
                    if (sp.getBoolean("settingAlarmLogging", false)) {
                        scheduleNextLoggingAlarm();
                    } else {
                        cancelLoggingAlarm();
                        m_Handler.postDelayed(mRunnable,
                                Integer.parseInt(sp.getString("settingLogInterval", "15")) * 60000L);
                    }
                }
            };
        }

        // Trigger or normal run
        if (intent != null && intent.getBooleanExtra("trigger_measurement", false)) {
            Log.d(TAG, "Triggered by AlarmManager");
            m_Handler.removeCallbacksAndMessages(null);
            mRunnable.run();
            return START_STICKY;
        }

        // Only use long-lived WakeLock if NOT using AlarmManager logging
        if (!sp.getBoolean("settingAlarmLogging", false) && sp.getBoolean("settingWakeLock", false)) {
            acquireWakeLock();
        }

        mRunnable.run();
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        if (m_Handler != null) {
            m_Handler.removeCallbacksAndMessages(null);
        }
        if (hwlayer != null) {
            hwlayer.stop();
        }
        if (measureHandler != null) {
            measureHandler.removeCallbacksAndMessages(null);
        }
        if (wakeLock != null && wakeLock.isHeld()) {
            wakeLock.release();
            Log.d(TAG, "Wake lock released");
        }
        if (uiHandler != null) {
            uiHandler.removeCallbacksAndMessages(null);
            uiHandler.post(this::hideOverlay);
        } else {
            hideOverlay();
        }
        if (preferenceChangeListener != null) {
            SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
            sp.unregisterOnSharedPreferenceChangeListener(preferenceChangeListener);
        }
        Log.d(TAG, "foreground service stopped");

        if (!isIntentionalStop) {
            SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
            sp.edit().putLong("service_abnormal_stop_time", System.currentTimeMillis()).apply();
            Log.w(TAG, "Service stopped abnormally at " + System.currentTimeMillis());
        } else {
            SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
            sp.edit().remove("service_last_alive_time").apply();
        }

        if (shutdownReceiver != null) {
            try {
                unregisterReceiver(shutdownReceiver);
            } catch (IllegalArgumentException e) {
                // Receiver not registered
            }
            shutdownReceiver = null;
        }

        isRunning = false;
    }

    @Override
    public void onTaskRemoved(Intent rootIntent) {
        Log.d(TAG, "onTaskRemoved called");
        // Do not flag as abnormal stop here. If the service is truly killed,
        // onDestroy will be called (flagging it) or the heartbeat will detect the
        // crash.
        // Marking it here causes false positives if the service continues running.
        super.onTaskRemoved(rootIntent);
    }

    private boolean measureHeartRate() {
        return hwlayer.heartrate(new heartCallBack() {
            @Override
            public void onError() {
            }

            @Override
            public void onWait() {
            }

            @Override
            public void onInstaVal(int i, int j) {
            }

            @Override
            public void onStableVal(int i, int j) {
                heartrate = i;
            }

            @Override
            public void onStop() {
                SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
                Set<String> modes = sp.getStringSet("settingLogType",
                        new HashSet<>(Arrays.asList(getResources().getStringArray(R.array.log_type_default))));
                if (modes.contains("bloodoxygen")) {
                    measureHandler.postDelayed(measureRunnable, 500);
                } else {
                    setFinished();
                }
            }

            @Override
            public void onGiveUp() {
            }
        });
    }

    private boolean measureBloodOxygen() {
        return hwlayer.bloodoxygen(new heartCallBack() {
            @Override
            public void onError() {
            }

            @Override
            public void onWait() {
            }

            @Override
            public void onInstaVal(int i, int j) {
            }

            @Override
            public void onStableVal(int i, int j) {
                oxygen = i;
            }

            @Override
            public void onStop() {
                setFinished();
            }

            @Override
            public void onGiveUp() {
            }
        });
    }

    private void setFinished() {
        Logger.getInstance(getApplicationContext()).Log(getApplicationContext(), steps, heartrate, oxygen);
        debugInfo.append(getString(R.string.debug_time));
        Calendar calendar = Calendar.getInstance();
        debugInfo.append(calendar.get(Calendar.HOUR_OF_DAY));
        debugInfo.append(":");
        debugInfo.append(calendar.get(Calendar.MINUTE));
        debugInfo.append(":");
        debugInfo.append(calendar.get(Calendar.SECOND));
        Log.d("debug", debugInfo.toString());
        updateNotification();
        updateWidget();
        updateOverlay();
        SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
        if (sp.getBoolean("settingHeartRateWarning", false) && heartrate != 0) {
            if (heartrate > Integer.parseInt(sp.getString("settingHeartHigh", "160"))) {
                Log.d("heart", heartrate + "high");
                NotificationManager notificationManager = (NotificationManager) getSystemService(
                        Context.NOTIFICATION_SERVICE);
                NotificationCompat.Builder builder = new NotificationCompat.Builder(getApplicationContext(), "5")
                        .setSmallIcon(R.drawable.ic_notification)
                        .setContentTitle(getString(R.string.heart_warning_title))
                        .setContentText(getString(R.string.heart_warning_high) + heartrate)
                        .setPriority(NotificationCompat.PRIORITY_MAX);
                notificationManager.notify(5, builder.build());
            } else if (heartrate < Integer.parseInt(sp.getString("settingHeartLow", "50"))) {
                Log.d("heart", heartrate + "low");
                NotificationManager notificationManager = (NotificationManager) getSystemService(
                        Context.NOTIFICATION_SERVICE);
                NotificationCompat.Builder builder = new NotificationCompat.Builder(getApplicationContext(), "5")
                        .setSmallIcon(R.drawable.ic_notification)
                        .setContentTitle(getString(R.string.heart_warning_title))
                        .setContentText(getString(R.string.heart_warning_low) + heartrate)
                        .setPriority(NotificationCompat.PRIORITY_MAX);
                notificationManager.notify(5, builder.build());
            }

        }
        finished = true;

        // Release temporary WakeLock if using AlarmManager logging
        if (sp.getBoolean("settingAlarmLogging", false)) {
            releaseWakeLock();
        }
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel serviceChannel = new NotificationChannel(
                    "1",
                    "foreground service notification",
                    NotificationManager.IMPORTANCE_MIN);
            NotificationChannel warningChannel = new NotificationChannel(
                    "5",
                    "heartrate warning notification",
                    NotificationManager.IMPORTANCE_HIGH);
            warningChannel.enableVibration(true);
            warningChannel.setBypassDnd(true);
            warningChannel.enableLights(true);
            NotificationManager manager = getSystemService(NotificationManager.class);
            manager.createNotificationChannel(serviceChannel);
            manager.createNotificationChannel(warningChannel);
        }
    }

    private Notification getNotification() {
        Intent notificationIntent = new Intent(this, MainActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(this, 0,
                notificationIntent,
                PendingIntent.FLAG_IMMUTABLE);
        builder = new NotificationCompat.Builder(this, "1")
                .setContentTitle(getApplicationContext().getString(R.string.notification_waiting_data))
                .setSmallIcon(R.drawable.ic_notification)
                .setContentIntent(pendingIntent)
                .setOngoing(true);
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            builder.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE);
        }
        return builder.build();
    }

    private void updateNotification() {
        new Thread(() -> {
            StringBuilder notification = new StringBuilder();

            int totalsteps = 0;
            long startTimestamp = TimeUtil.getStartOfDayTimestamp();

            ArrayList<JSONObject> arraylist = Logger.getInstance(getApplicationContext()).readLog(
                    getApplicationContext(),
                    startTimestamp,
                    System.currentTimeMillis() / 1000L);

            for (JSONObject jsonobj : arraylist) {
                try {
                    totalsteps += jsonobj.getInt("steps");
                } catch (JSONException e) {
                    e.printStackTrace();
                }
            }
            notification.append(getApplicationContext().getString(R.string.notification_step));
            notification.append(totalsteps);
            notification.append(" ");
            if (heartrate != 0) {
                notification.append(getApplicationContext().getString(R.string.notification_hr));
                notification.append(heartrate);
            }
            notification.append(" ");
            if (oxygen != 0) {
                notification.append(getApplicationContext().getString(R.string.notification_oxygen));
                notification.append(oxygen);
            }
            builder.setContentTitle(notification);
            SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
            if (sp.getBoolean("settingDebugService", false)) {
                builder.setContentText(debugInfo.toString());
            }
            NotificationManager notificationManager = getSystemService(NotificationManager.class);
            notificationManager.notify(1, builder.build());
        }).start();
    }

    private void updateWidget() {
        Intent intent = new Intent(this, Widget.class);
        intent.setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE);
        int[] ids = AppWidgetManager.getInstance(getApplication())
                .getAppWidgetIds(new ComponentName(getApplication(), Widget.class));
        intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids);
        sendBroadcast(intent);
    }

    public static boolean isRunning() {
        return isRunning;
    }

    private void acquireWakeLock() {
        if (wakeLock == null) {
            PowerManager powerManager = (PowerManager) getSystemService(POWER_SERVICE);
            wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,
                    "BetterHealthTracker:SensorServiceWakeLock");
        }
        if (!wakeLock.isHeld()) {
            wakeLock.acquire();
            Log.d(TAG, "Wake lock acquired");
        }
    }

    private void releaseWakeLock() {
        if (wakeLock != null && wakeLock.isHeld()) {
            wakeLock.release();
            Log.d(TAG, "Wake lock released");
        }
    }

    public void scheduleNextLoggingAlarm() {
        SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
        int intervalMinutes = Integer.parseInt(sp.getString("settingLogInterval", "15"));
        long triggerAtMillis = System.currentTimeMillis() + (intervalMinutes * 60000L);

        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(this, LoggingAlarmReceiver.class);
        intent.setAction(LoggingAlarmReceiver.ACTION_TRIGGER_LOGGING);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(this, 1, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
        } else {
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
        }
        Log.d(TAG, "Next logging alarm scheduled in " + intervalMinutes + " minutes");
    }

    public void cancelLoggingAlarm() {
        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(this, LoggingAlarmReceiver.class);
        intent.setAction(LoggingAlarmReceiver.ACTION_TRIGGER_LOGGING);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(this, 1, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        alarmManager.cancel(pendingIntent);
    }

    private void showOverlay(String text) {
        if (overlayDisabled)
            return;
        if (windowManager == null) {
            windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        }

        int layoutType;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            layoutType = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
        } else {
            layoutType = WindowManager.LayoutParams.TYPE_PHONE;
        }

        if (params == null) {
            params = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    layoutType,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                    android.graphics.PixelFormat.TRANSLUCENT);

            params.gravity = Gravity.TOP | Gravity.START;
            SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
            params.x = sp.getInt("overlayX", 100);
            params.y = sp.getInt("overlayY", 100);
        }

        if (overlayView == null) {
            overlayView = new TextView(getApplicationContext());
            overlayView.setBackgroundColor(0x88000000);
            overlayView.setTextColor(0xFFFFFFFF);
            overlayView.setPadding(10, 5, 10, 5);
            overlayView.setTextSize(18);

            overlayView.setOnTouchListener(new View.OnTouchListener() {
                private int initialX;
                private int initialY;
                private float initialTouchX;
                private float initialTouchY;
                private long pressStartTime;
                private boolean isMoving;
                private final float CLICK_THRESHOLD = 10;
                private final long LONG_PRESS_TIMEOUT = 1000;

                @Override
                public boolean onTouch(View v, MotionEvent event) {
                    if (params == null)
                        return false;
                    switch (event.getAction()) {
                        case MotionEvent.ACTION_DOWN:
                            initialX = params.x;
                            initialY = params.y;
                            initialTouchX = event.getRawX();
                            initialTouchY = event.getRawY();
                            pressStartTime = System.currentTimeMillis();
                            isMoving = false;

                            int screenWidth = windowManager.getDefaultDisplay().getWidth();
                            int margin = dpToPx(12);

                            // Check if touch started at an edge for push-to-minimize
                            touchDownAtEdge = false;
                            if (params.x <= margin) {
                                touchDownAtEdge = true;
                                minimizedSide = -1; // Potential left dock
                            } else if (params.x >= screenWidth - overlayView.getWidth() - margin) {
                                touchDownAtEdge = true;
                                minimizedSide = 1; // Potential right dock
                            }
                            return true;

                        case MotionEvent.ACTION_MOVE:
                            float rawDx = event.getRawX() - initialTouchX;
                            float rawDy = event.getRawY() - initialTouchY;

                            if (Math.abs(rawDx) > dpToPx(4) || Math.abs(rawDy) > dpToPx(4)) {
                                isMoving = true;

                                if (isMinimized) {
                                    // Minimized Mode Logic
                                    int expandThreshold = dpToPx(24);
                                    boolean shouldExpand = false;

                                    // Check for pull-to-expand
                                    if (minimizedSide == -1 && rawDx > expandThreshold) {
                                        shouldExpand = true;
                                    } else if (minimizedSide == 1 && rawDx < -expandThreshold) {
                                        shouldExpand = true;
                                    }

                                    if (shouldExpand) {
                                        isMinimized = false;
                                        minimizedSide = 0;
                                        updateMinimizedState();
                                        // Reset touch anchor to prevent jumping
                                        initialTouchX = event.getRawX();
                                        initialX = params.x;
                                    } else {
                                        // Rail Lock: Only move Y, keep X locked to edge
                                        int newY = initialY + (int) rawDy;
                                        int screenHeight = windowManager.getDefaultDisplay().getHeight();
                                        int viewHeight = overlayView.getHeight();
                                        if (viewHeight == 0)
                                            viewHeight = dpToPx(50);

                                        // Clamp Y
                                        if (newY < 0)
                                            newY = 0;
                                        if (newY > screenHeight - viewHeight)
                                            newY = screenHeight - viewHeight;

                                        params.y = newY;
                                        // Keep X at current edge position
                                        windowManager.updateViewLayout(overlayView, params);
                                        return true;
                                    }
                                }

                                // Full Mode Logic (or just expanded)
                                int newX = initialX + (int) rawDx;
                                int newY = initialY + (int) rawDy;

                                screenWidth = windowManager.getDefaultDisplay().getWidth();
                                int screenHeight = windowManager.getDefaultDisplay().getHeight();

                                int viewWidth = overlayView.getWidth();
                                if (viewWidth == 0)
                                    viewWidth = dpToPx(50);
                                int viewHeight = overlayView.getHeight();
                                if (viewHeight == 0)
                                    viewHeight = dpToPx(50);

                                // Clamp boundaries
                                if (newX < 0)
                                    newX = 0;
                                if (newX > screenWidth - viewWidth)
                                    newX = screenWidth - viewWidth;
                                if (newY < 0)
                                    newY = 0;
                                if (newY > screenHeight - viewHeight)
                                    newY = screenHeight - viewHeight;

                                params.x = newX;
                                params.y = newY;

                                // Push-to-Minimize Logic
                                if (!isMinimized && touchDownAtEdge) {
                                    boolean mostlyHorizontal = Math.abs(rawDx) > Math.abs(rawDy);
                                    boolean pushingIntoEdge = false;

                                    if (minimizedSide == -1 && rawDx < -dpToPx(4)) { // Pushing left
                                        pushingIntoEdge = true;
                                    } else if (minimizedSide == 1 && rawDx > dpToPx(4)) { // Pushing right
                                        pushingIntoEdge = true;
                                    }

                                    if (mostlyHorizontal && pushingIntoEdge) {
                                        isMinimized = true;
                                        updateMinimizedState();
                                    }
                                }

                                windowManager.updateViewLayout(overlayView, params);
                            }
                            return true;
                        case MotionEvent.ACTION_UP:
                            if (!isMoving && (System.currentTimeMillis() - pressStartTime) > LONG_PRESS_TIMEOUT) {
                                // Long press detected
                                Toast.makeText(getApplicationContext(), R.string.overlay_hidden_toast,
                                        Toast.LENGTH_LONG).show();
                                overlayDisabled = true;
                                hideOverlay();
                                return true;
                            }
                            SharedPreferences.Editor editor = PreferenceManager
                                    .getDefaultSharedPreferences(getApplicationContext()).edit();
                            editor.putInt("overlayX", params.x);
                            editor.putInt("overlayY", params.y);
                            editor.apply();
                            return true;
                    }
                    return false;
                }
            });
        }

        lastOverlayText = text;
        overlayView.setText(text);

        if (overlayView.getParent() == null) {
            updateMinimizedState();
            try {
                windowManager.addView(overlayView, params);
            } catch (Exception e) {
                Log.e(TAG, "Error adding overlay: " + e.getMessage());
            }
        } else {
            updateMinimizedState();
            windowManager.updateViewLayout(overlayView, params);
        }
    }

    private void updateMinimizedState() {
        if (overlayView == null || params == null)
            return;

        int screenWidth = windowManager.getDefaultDisplay().getWidth();

        if (!isMinimized) {
            int currentWidth = overlayView.getWidth();
            // Store valid expanded width
            if (currentWidth > dpToPx(40)) { // Should be larger than minimized width
                lastExpandedWidth = currentWidth;
            }
            // Restore full visual state
            params.width = WindowManager.LayoutParams.WRAP_CONTENT;
            params.height = WindowManager.LayoutParams.WRAP_CONTENT;
            overlayView.setBackgroundColor(0x88000000); // Semi-transparent black
            overlayView.setText(lastOverlayText);
        } else {
            // Apply minimized visual state
            params.width = dpToPx(22); // Minimized width (resized to 70%)
            params.height = dpToPx(50);

            // Better approach for programmatic LayerDrawable with centering:
            ColorDrawable bgDrawable = new ColorDrawable(0x88000000);
            GradientDrawable barDrawable = new GradientDrawable();
            barDrawable.setColor(0xFFFFFFFF);
            barDrawable.setShape(GradientDrawable.RECTANGLE);
            barDrawable.setSize(dpToPx(3), dpToPx(28));
            // Corner radius for the bar looks nice
            barDrawable.setCornerRadius(dpToPx(2));

            Drawable[] layers = { bgDrawable, barDrawable };
            LayerDrawable layerDrawable = new LayerDrawable(layers);

            // Center the bar
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                layerDrawable.setLayerGravity(1, Gravity.CENTER);
                layerDrawable.setLayerSize(1, dpToPx(3), dpToPx(28));
            } else {
                // Fallback for older API: calculate insets loosely or just set gravity
                // LayerDrawable.setLayerGravity wasn't available before API 23 properly for
                // this usage in some contexts?
                // setLayerGravity is API 23.
                // For older versions, we might settle for a simpler look or just padding.
                // Given minSdk is 24, we are safe to use setLayerGravity.
            }
            // Actually, setLayerSize is API 23+.

            overlayView.setBackground(layerDrawable);
            overlayView.setText("");

            // Snap to edge
            if (minimizedSide == -1) {
                params.x = 0;
            } else if (minimizedSide == 1) {
                // Ensure we use the correct minimized width for the right edge snap
                params.x = screenWidth - dpToPx(22);
            }
        }
    }

    private void hideOverlay() {
        if (windowManager != null && overlayView != null && overlayView.getParent() != null) {
            try {
                windowManager.removeView(overlayView);
            } catch (Exception e) {
                Log.e(TAG, "Error removing overlay: " + e.getMessage());
            }
        }
        overlayView = null;
        params = null;
    }

    private void updateOverlay() {
        if (uiHandler == null)
            return;
        uiHandler.post(() -> {
            if (!isRunning)
                return;
            if (overlayDisabled) {
                hideOverlay();
                return;
            }
            SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
            final Set<String> overlayTypes = sp.getStringSet("settingOverlayTypes", new HashSet<String>());

            if (overlayTypes.isEmpty()) {
                hideOverlay();
                return;
            }

            if (overlayTypes.contains("steps")) {
                new Thread(() -> {
                    int totalsteps = 0;
                    long startTimestamp = TimeUtil.getStartOfDayTimestamp();
                    ArrayList<JSONObject> arraylist = Logger.getInstance(getApplicationContext()).readLog(
                            getApplicationContext(),
                            startTimestamp,
                            System.currentTimeMillis() / 1000L);
                    for (JSONObject jsonobj : arraylist) {
                        try {
                            totalsteps += jsonobj.getInt("steps");
                        } catch (JSONException e) {
                            e.printStackTrace();
                        }
                    }
                    final int finalSteps = totalsteps;
                    if (uiHandler != null) {
                        uiHandler.post(() -> {
                            if (isRunning) {
                                buildAndShowOverlay(overlayTypes, finalSteps);
                            }
                        });
                    }
                }).start();
            } else {
                buildAndShowOverlay(overlayTypes, 0);
            }
        });
    }

    private void buildAndShowOverlay(Set<String> overlayTypes, int totalsteps) {
        StringBuilder text = new StringBuilder();
        if (overlayTypes.contains("steps")) {
            text.append(getString(R.string.notification_step)).append(totalsteps);
        }
        if (overlayTypes.contains("heartrate")) {
            if (text.length() > 0)
                text.append("\n");
            text.append(getString(R.string.notification_hr)).append(heartrate);
        }
        if (overlayTypes.contains("bloodoxygen")) {
            if (text.length() > 0)
                text.append("\n");
            text.append(getString(R.string.notification_oxygen)).append(oxygen);
        }

        if (text.length() == 0) {
            hideOverlay();
        } else {
            showOverlay(text.toString());
        }
    }
}
