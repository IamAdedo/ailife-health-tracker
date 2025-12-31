package com.ailife.betterhealth;

import android.app.Notification;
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
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.PowerManager;
import android.util.Log;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;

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
    StringBuilder debugInfo;
    private PowerManager.WakeLock wakeLock;
    private WindowManager windowManager;
    private TextView overlayView;
    private WindowManager.LayoutParams params;
    private SharedPreferences.OnSharedPreferenceChangeListener preferenceChangeListener;

    @Override
    public void onCreate() {
        super.onCreate();
        Log.d(TAG, "onCreate called");
        isRunning = true;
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
                    }
                }
            };
            sp.registerOnSharedPreferenceChangeListener(preferenceChangeListener);
            updateOverlay();

        } catch (Exception e) {
            Log.e(TAG, "Error calling startForeground in onCreate: " + e.getMessage(), e);
        }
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
        try {
            SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
            if (sp.getBoolean("settingWakeLock", false)) {
                PowerManager powerManager = (PowerManager) getSystemService(POWER_SERVICE);
                if (wakeLock == null) {
                    wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,
                            "BetterHealthTracker:SensorServiceWakeLock");
                }
                if (!wakeLock.isHeld()) {
                    wakeLock.acquire();
                    Log.d(TAG, "Wake lock acquired");
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Error in onStartCommand: " + e.getMessage(), e);
        }
        hwlayer = HWlayer.getInstance(getApplicationContext());
        measureHandler = new Handler();
        measureRunnable = new Runnable() {
            @Override
            public void run() {
                measureBloodOxygen();
            }
        };
        m_Handler = new Handler();
        mRunnable = new Runnable() {
            @Override
            public void run() {
                debugInfo = new StringBuilder();
                if (finished && !hwlayer.isBusy()) {
                    BatteryManager batteryManager = (BatteryManager) getApplicationContext()
                            .getSystemService(Context.BATTERY_SERVICE);
                    SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
                    if (sp.getBoolean("settingChargingDetection", false) &&
                            batteryManager.getIntProperty(
                                    batteryManager.BATTERY_PROPERTY_STATUS) != BatteryManager.BATTERY_STATUS_DISCHARGING
                            &&
                            batteryManager.getIntProperty(
                                    batteryManager.BATTERY_PROPERTY_STATUS) != BatteryManager.BATTERY_STATUS_UNKNOWN) {

                        builder.setContentTitle(getText(R.string.notification_charging));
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
                                new HashSet<>(Arrays.asList(getResources().getStringArray(R.array.log_type_default))));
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
                        if (modes.contains("heartrate")) {
                            measureHeartRate();
                        } else if (modes.contains("bloodoxygen")) {
                            measureBloodOxygen();
                        } else {
                            setFinished();
                        }
                    }
                } else {
                    debugInfo.append("previous task is not finished");
                }
                // ------------------loop-----------------//
                SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
                m_Handler.removeCallbacksAndMessages(null);
                m_Handler.postDelayed(mRunnable, Integer.parseInt(sp.getString("settingLogInterval", "15")) * 60000L);// move
                                                                                                                      // this
                                                                                                                      // inside
                                                                                                                      // the
                                                                                                                      // run
                                                                                                                      // method
            }
        };
        mRunnable.run(); // missing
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
        hideOverlay();
        if (preferenceChangeListener != null) {
            SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
            sp.unregisterOnSharedPreferenceChangeListener(preferenceChangeListener);
        }
        Log.d(TAG, "foreground service stopped");
        isRunning = false;
    }

    private void measureHeartRate() {
        hwlayer.heartrate(new heartCallBack() {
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

    private void measureBloodOxygen() {
        hwlayer.bloodoxygen(new heartCallBack() {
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
        Logger.getInstance().Log(getApplicationContext(), steps, heartrate, oxygen);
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
        StringBuilder notification = new StringBuilder();

        int totalsteps = 0;
        long startTimestamp = TimeUtil.getStartOfDayTimestamp();

        ArrayList<JSONObject> arraylist = Logger.getInstance().readLog(getApplicationContext(),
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

    private void showOverlay(String text) {
        if (overlayView == null) {
            overlayView = new TextView(this);
            overlayView.setBackgroundColor(0x88000000);
            overlayView.setTextColor(0xFFFFFFFF);
            overlayView.setPadding(10, 5, 10, 5);
            overlayView.setTextSize(18);

            int layoutType;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                layoutType = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
            } else {
                layoutType = WindowManager.LayoutParams.TYPE_PHONE;
            }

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

            overlayView.setOnTouchListener(new View.OnTouchListener() {
                private int initialX;
                private int initialY;
                private float initialTouchX;
                private float initialTouchY;

                @Override
                public boolean onTouch(View v, MotionEvent event) {
                    switch (event.getAction()) {
                        case MotionEvent.ACTION_DOWN:
                            initialX = params.x;
                            initialY = params.y;
                            initialTouchX = event.getRawX();
                            initialTouchY = event.getRawY();
                            return true;
                        case MotionEvent.ACTION_MOVE:
                            params.x = initialX + (int) (event.getRawX() - initialTouchX);
                            params.y = initialY + (int) (event.getRawY() - initialTouchY);
                            windowManager.updateViewLayout(overlayView, params);
                            return true;
                        case MotionEvent.ACTION_UP:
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

        overlayView.setText(text);

        if (overlayView.getParent() == null) {
            try {
                windowManager.addView(overlayView, params);
            } catch (Exception e) {
                Log.e(TAG, "Error adding overlay: " + e.getMessage());
            }
        } else {
            windowManager.updateViewLayout(overlayView, params);
        }
    }

    private void hideOverlay() {
        if (windowManager != null && overlayView != null && overlayView.getParent() != null) {
            windowManager.removeView(overlayView);
        }
    }

    private void updateOverlay() {
        SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
        Set<String> overlayTypes = sp.getStringSet("settingOverlayTypes", new HashSet<String>());

        if (overlayTypes.isEmpty()) {
            hideOverlay();
            return;
        }

        StringBuilder text = new StringBuilder();
        if (overlayTypes.contains("steps")) {
            int totalsteps = 0;
            long startTimestamp = TimeUtil.getStartOfDayTimestamp();
            ArrayList<JSONObject> arraylist = Logger.getInstance().readLog(getApplicationContext(),
                    startTimestamp,
                    System.currentTimeMillis() / 1000L);
            for (JSONObject jsonobj : arraylist) {
                try {
                    totalsteps += jsonobj.getInt("steps");
                } catch (JSONException e) {
                    e.printStackTrace();
                }
            }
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
