package com.ailife.betterhealth;

import android.app.ActivityManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.IBinder;
import android.provider.Settings;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.preference.PreferenceManager;

public class PedometerService extends Service {

    NotificationCompat.Builder builder;
    static Pedometer pedometer;
    public static boolean isRunning = false;

    private static final String TAG = "pedometer_service";

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        Log.d(TAG,"foreground service started");
        createNotificationChannel();
        startForeground(2, getNotification());

        pedometer = new Pedometer();
        pedometer.init(getApplicationContext(), new PedometerCallBack() {
            @Override
            public void onStepChange(int step) {

            }
        });
        isRunning = true;

        return START_STICKY;
    }

    @Override
    public void onDestroy(){
        super.onDestroy();
        pedometer.stop();
        isRunning = false;
    }

    public static int getStep(){
        if(pedometer == null){
            return 0;
        }
        return pedometer.getCurrentStep();
    }

    public static void resetStep(){
        if(pedometer != null) {
            pedometer.setStep(0);
        }
    }

    public static boolean isRunning(){ return isRunning; }


    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel serviceChannel = new NotificationChannel(
                    "2",
                    "pedometer service notification",
                    NotificationManager.IMPORTANCE_MIN
            );
            NotificationManager manager =
                    getSystemService(NotificationManager.class);
            manager.createNotificationChannel(serviceChannel);
        }
    }
    private Notification getNotification() {
        Intent intent = new Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS);
        intent.putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
        intent.putExtra(Settings.EXTRA_CHANNEL_ID, "2");
        PendingIntent pendingIntent = PendingIntent.getActivity(this, 0,
                intent,
                PendingIntent.FLAG_IMMUTABLE);
        builder = new NotificationCompat.Builder(this, "2")
                .setContentTitle(getApplicationContext().getString(R.string.pedometer_notification_title))
                .setContentText(getApplicationContext().getString(R.string.pedometer_notification_description))
                .setSmallIcon(R.drawable.ic_notification)
                .setContentIntent(pendingIntent)
                .setOngoing(true);
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            builder.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE);
        }
        return builder.build();
    }
}



