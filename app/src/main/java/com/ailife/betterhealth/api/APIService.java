package com.ailife.betterhealth.api;

import static com.ailife.betterhealth.api.APIReceiver.ERROR_HARDWARE;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.IBinder;
import android.provider.Settings;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.preference.PreferenceManager;

import com.ailife.betterhealth.HWlayer;
import com.ailife.betterhealth.R;
import com.ailife.betterhealth.SensorService;
import com.ailife.betterhealth.ServiceUtil;
import com.ailife.betterhealth.heartCallBack;

public class APIService extends Service {
    NotificationCompat.Builder builder;
    static boolean isRunning = false;

    private static final String TAG = "APIService";
    private HWlayer hwlayer;

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
        Log.d(TAG, "API service started");
        createNotificationChannel();
        startForeground(3, getNotification());
        Toast.makeText(getApplicationContext(), getString(R.string.data_api_popup), Toast.LENGTH_SHORT).show();
        isRunning = true;
        hwlayer = HWlayer.getInstance(getApplicationContext());
        if (hwlayer.isBusy()) {
            Intent i = new Intent(APIReceiver.DATA_REPLY_ACTION);
            i.putExtra(APIReceiver.ERROR, APIReceiver.ERROR_BUSY);
            if (sp.getInt("apiMeasureType", 0) == 0) {
                i.putExtra(APIReceiver.DATA, APIReceiver.DATA_HR);
            } else {
                i.putExtra(APIReceiver.DATA, APIReceiver.DATA_OXYGEN);
            }
            sendBroadcast(i);
            stopSelf();
        } else {
            if (sp.getInt("apiMeasureType", 0) == 0) {
                measureHeartRate();
            } else {
                measureBloodOxygen();
            }
        }

        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (hwlayer != null) {
            hwlayer.stop();
        }
        SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
        if (sp.getBoolean("apiResumeLogger", false) && sp.getBoolean("settingBackgroundEnabled", false)
                && !SensorService.isRunning()) {
            sp.edit().putBoolean("apiResumeLogger", false).apply();
            ServiceUtil.startForegroundServiceCompat(this, new Intent(this, SensorService.class));
        }
        isRunning = false;
    }

    private void measureHeartRate() {
        boolean working = hwlayer.heartrate(new heartCallBack() {
            @Override
            public void onError() {

            }

            @Override
            public void onWait() {

            }

            @Override
            public void onInstaVal(int i, int j) {
                Intent it = new Intent(APIReceiver.DATA_REPLY_ACTION);
                it.putExtra(APIReceiver.DATA, APIReceiver.DATA_HR);
                it.putExtra(APIReceiver.ERROR, APIReceiver.ERROR_NONE);
                it.putExtra(APIReceiver.RESULT_INSTANT, i);
                sendBroadcast(it);
            }

            @Override
            public void onStableVal(int i, int j) {
                Intent it = new Intent(APIReceiver.DATA_REPLY_ACTION);
                it.putExtra(APIReceiver.DATA, APIReceiver.DATA_HR);
                it.putExtra(APIReceiver.ERROR, APIReceiver.ERROR_NONE);
                it.putExtra(APIReceiver.RESULT, i);
                sendBroadcast(it);
                stopSelf();
            }

            @Override
            public void onStop() {

            }

            @Override
            public void onGiveUp() {
                Intent i = new Intent(APIReceiver.DATA_REPLY_ACTION);
                i.putExtra(APIReceiver.DATA, APIReceiver.DATA_HR);
                i.putExtra(APIReceiver.ERROR, APIReceiver.ERROR_NOT_WEARING);
                sendBroadcast(i);
                stopSelf();
            }
        });
        if (!working) {
            Intent i = new Intent(APIReceiver.DATA_REPLY_ACTION);
            i.putExtra(APIReceiver.DATA, APIReceiver.DATA_HR);
            i.putExtra(APIReceiver.ERROR, APIReceiver.ERROR_HARDWARE);
            sendBroadcast(i);
            stopSelf();
        }
    }

    private void measureBloodOxygen() {
        boolean working = hwlayer.bloodoxygen(new heartCallBack() {
            @Override
            public void onError() {

            }

            @Override
            public void onWait() {

            }

            @Override
            public void onInstaVal(int i, int j) {
                Intent it = new Intent(APIReceiver.DATA_REPLY_ACTION);
                it.putExtra(APIReceiver.DATA, APIReceiver.DATA_OXYGEN);
                it.putExtra(APIReceiver.ERROR, APIReceiver.ERROR_NONE);
                it.putExtra(APIReceiver.RESULT_INSTANT, i);
                sendBroadcast(it);
            }

            @Override
            public void onStableVal(int i, int j) {
                Intent it = new Intent(APIReceiver.DATA_REPLY_ACTION);
                it.putExtra(APIReceiver.DATA, APIReceiver.DATA_OXYGEN);
                it.putExtra(APIReceiver.ERROR, APIReceiver.ERROR_NONE);
                it.putExtra(APIReceiver.RESULT, i);
                sendBroadcast(it);
                stopSelf();
            }

            @Override
            public void onStop() {

            }

            @Override
            public void onGiveUp() {
                Intent i = new Intent(APIReceiver.DATA_REPLY_ACTION);
                i.putExtra(APIReceiver.DATA, APIReceiver.DATA_OXYGEN);
                i.putExtra(APIReceiver.ERROR, APIReceiver.ERROR_NOT_WEARING);
                sendBroadcast(i);
                stopSelf();
            }
        });
        if (!working) {
            Intent i = new Intent(APIReceiver.DATA_REPLY_ACTION);
            i.putExtra(APIReceiver.DATA, APIReceiver.DATA_OXYGEN);
            i.putExtra(APIReceiver.ERROR, ERROR_HARDWARE);
            sendBroadcast(i);
            stopSelf();
        }
    }

    public static boolean isRunning() {
        return isRunning;
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel serviceChannel = new NotificationChannel(
                    "3",
                    "API service notification",
                    NotificationManager.IMPORTANCE_MIN);
            NotificationManager manager = getSystemService(NotificationManager.class);
            manager.createNotificationChannel(serviceChannel);
        }
    }

    private Notification getNotification() {
        Intent intent = new Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS);
        intent.putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
        intent.putExtra(Settings.EXTRA_CHANNEL_ID, "3");
        PendingIntent pendingIntent = PendingIntent.getActivity(this, 0,
                intent,
                PendingIntent.FLAG_IMMUTABLE);
        builder = new NotificationCompat.Builder(this, "3")
                .setContentTitle(getApplicationContext().getString(R.string.api_notification_title))
                .setSmallIcon(R.drawable.ic_notification)
                .setContentIntent(pendingIntent)
                .setOngoing(true);
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            builder.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE);
        }
        return builder.build();
    }
}
