package com.ailife.betterhealth;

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


public class APIService extends Service {
    NotificationCompat.Builder builder;
    static boolean isRunning = false;

    private final String PACKAGE_NAME = "com.ailife.betterhealth";
    private final String DATA_GET_ACTION = "com.ailife.betterhealth.GET_DATA_API";
    private final String DATA = "DATA";
    private final String DATA_STEP = "STEP";
    private final String DATA_DISTANCE = "DISTANCE";
    private final String DATA_CALORIE = "CALORIE";
    private final String DATA_HR = "HR";
    private final String DATA_OXYGEN = "OXYGEN";
    private final String TYPE = "TYPE";
    private final String TYPE_RAW = "RAW";
    private final String TYPE_TODAY = "TODAY";
    private final String TYPE_LAST = "LAST";
    private final String TYPE_AUTO = "AUTO";
    private final String TYPE_NOW = "NOW";
    private final String TYPE_IMMEDIATELY = "IMMEDIATELY";
    private final String DATA_REPLY_ACTION = "com.ailife.betterhealth.DATA_REPLY";
    private final String ERROR = "ERROR";
    private final String ERROR_NONE = "NONE";
    private final String ERROR_PERMISSION_DENIED = "PERMISSION_DENIED";
    private final String ERROR_WRONG_EXTRA = "WRONG_EXTRA";
    private final String ERROR_HARDWARE = "HARDWARE";
    private final String ERROR_BUSY = "BUSY";
    private final String ERROR_NOT_WEARING = "FALL";
    private final String RESULT = "RESULT";

    private static final String TAG = "APIService";

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
        Log.d(TAG,"API service started");
        createNotificationChannel();
        startForeground(3, getNotification());
        Toast.makeText(getApplicationContext(), getString(R.string.api_popup), Toast.LENGTH_SHORT).show();
        isRunning = true;
        if(HWlayer.isBusy()){
            Intent i = new Intent(DATA_REPLY_ACTION);
            i.putExtra(ERROR, ERROR_BUSY);
            if (sp.getInt("apiMeasureType", 0) == 0) {
                i.putExtra(DATA, DATA_HR);
            }else {
                i.putExtra(DATA, DATA_OXYGEN);
            }
            sendBroadcast(i);
            stopSelf();
        }else {
            if (sp.getInt("apiMeasureType", 0) == 0) {
                measureHeartRate();
            } else {
                measureBloodOxygen();
            }
        }


        return START_STICKY;
    }

    @Override
    public void onDestroy(){
        super.onDestroy();
        HWlayer.stop();
        isRunning = false;
    }

    private void measureHeartRate(){
        boolean working = HWlayer.heartrate(getApplicationContext(), new heartCallBack() {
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
                Intent it = new Intent(DATA_REPLY_ACTION);
                it.putExtra(DATA, DATA_HR);
                it.putExtra(ERROR, ERROR_NONE);
                it.putExtra(RESULT, i);
                sendBroadcast(it);
                stopSelf();
            }

            @Override
            public void onStop() {

            }

            @Override
            public void onGiveUp() {
                Intent i = new Intent(DATA_REPLY_ACTION);
                i.putExtra(DATA, DATA_HR);
                i.putExtra(ERROR, ERROR_NOT_WEARING);
                sendBroadcast(i);
                stopSelf();
            }
        });
        if(!working){
            Intent i = new Intent(DATA_REPLY_ACTION);
            i.putExtra(DATA, DATA_HR);
            i.putExtra(ERROR, ERROR_HARDWARE);
            sendBroadcast(i);
            stopSelf();
        }
    }

    private void measureBloodOxygen(){
        boolean working = HWlayer.bloodoxygen(getApplicationContext(), new heartCallBack() {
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
                Intent it = new Intent(DATA_REPLY_ACTION);
                it.putExtra(DATA, DATA_OXYGEN);
                it.putExtra(ERROR, ERROR_NONE);
                it.putExtra(RESULT, i);
                sendBroadcast(it);
                stopSelf();
            }

            @Override
            public void onStop() {

            }

            @Override
            public void onGiveUp() {
                Intent i = new Intent(DATA_REPLY_ACTION);
                i.putExtra(DATA, DATA_OXYGEN);
                i.putExtra(ERROR, ERROR_NOT_WEARING);
                sendBroadcast(i);
                stopSelf();
            }
        });
        if(!working){
            Intent i = new Intent(DATA_REPLY_ACTION);
            i.putExtra(DATA, DATA_OXYGEN);
            i.putExtra(ERROR, ERROR_HARDWARE);
            sendBroadcast(i);
            stopSelf();
        }
    }



    public static boolean isRunning(){ return isRunning; }


    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel serviceChannel = new NotificationChannel(
                    "3",
                    "API service notification",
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
