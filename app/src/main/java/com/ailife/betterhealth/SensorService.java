package com.ailife.betterhealth;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.util.Log;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.preference.PreferenceManager;

import com.smart.cc.stepcounter.PEDOMETERALG;

import org.json.JSONException;
import org.json.JSONObject;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.util.TimeZone;

public class SensorService extends Service {

    private static final String TAG = SensorService.class.getSimpleName();

    NotificationCompat.Builder builder;
    Runnable mRunnable;
    Handler m_Handler;
    int errorcount;
    int[] buffer={0,0,0,0,0,0,0,0,0,0,0};
    int steps;
    int previoussteps=65536;
    int heartrate;
    int oxygen;
    boolean finished=true;
    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        Log.d(TAG,"foreground service started");
        createNotificationChannel();
        startForeground(1, getNotification());
        m_Handler = new Handler();
        mRunnable = new Runnable(){
            @Override
            public void run() {
                if(finished) {
                    finished=false;
                    steps=oxygen=heartrate=0;
                    SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
                    Set<String> modes = sp.getStringSet("settingLogType",new HashSet<>());
                    //------------------step-----------------//
                    if(modes.contains("steps")) {
                        int currentsteps = PEDOMETERALG.getSteps(getApplicationContext());
                        if (previoussteps > 65535) {
                            steps = 0;
                        } else {
                            if (previoussteps > currentsteps) {
                                steps = (65536 - previoussteps) + currentsteps;//overflow
                            } else {
                                steps = currentsteps - previoussteps;
                            }
                        }
                        previoussteps = currentsteps;
                        if (modes.contains("heartrate")) {
                            if(sp.getBoolean("settingDwHeart",true)) {
                                measureHeartRate();
                            }else{
                                measureHeartRateCompatibility();
                            }
                        }else if (modes.contains("bloodoxygen")&&sp.getBoolean("settingDwHeart",true)) {
                            measureBloodOxygen();
                        } else {
                            Logger.getInstance().Log(getApplicationContext(), steps, heartrate, oxygen);
                            updateNotification();
                            finished=true;
                        }
                    } else if (modes.contains("heartrate")) {
                        if(sp.getBoolean("settingDwHeart",true)) {
                            measureHeartRate();
                        }else{
                            measureHeartRateCompatibility();
                        }
                    }else if (modes.contains("bloodoxygen")&&sp.getBoolean("settingDwHeart",true)) {
                        measureBloodOxygen();
                    }
                    //------------------heart rate-----------------//

                }
                //------------------loop-----------------//
                SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
                m_Handler.removeCallbacksAndMessages(null);
                m_Handler.postDelayed(mRunnable, Integer.parseInt(sp.getString("settingLogInterval", "15"))* 60000L);// move this inside the run method
            }
        };
        mRunnable.run(); // missing
        return START_STICKY;
    }
    @Override
    public void onDestroy(){
        m_Handler.removeCallbacksAndMessages(null);
        OpticalSensorManager.getInstance().stop();
        Log.d(TAG,"foreground service stopped");
    }

    private void measureHeartRate(){
        errorcount = 0;
        for (int j = 0; j <= 10; j++) {
            buffer[j] = 0;
        }
        OpticalSensorManager.getInstance().start(getApplicationContext(), MeasureType.Measure_HeartRate, new HealthMeasureListener() {
            @Override
            public void onError(int i) {
                if (i > 0) {
                    errorcount++;
                    Log.d(TAG, "on sensor error" + errorcount);
                    if (errorcount > 5) {
                        Log.d(TAG, "watch is not worn, give up.");
                        OpticalSensorManager.getInstance().stop();
                        heartrate=0;
                        SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
                        Set<String> modes = sp.getStringSet("settingLogType",new HashSet<>());
                        if (modes.contains("bloodoxygen")) {
                            measureBloodOxygen();
                        } else {
                            Logger.getInstance().Log(getApplicationContext(), steps, heartrate, oxygen);
                            updateNotification();
                            finished=true;
                        }
                    }
                }
            }

            @Override
            public void onHealthMeasure(int i, int j) {
                if (i != 0) {
                    Log.d(TAG, " got heartrate:" + i);
                    for (int x = 10; x > 0; x--) {
                        buffer[x] = buffer[x - 1];
                    }
                    buffer[0] = i;
                    if (buffer[10] != 0) {
                        int stableval = (buffer[0] + buffer[1] + buffer[2]) / 3;
                        Log.d(TAG, "stable value:" + stableval);
                        OpticalSensorManager.getInstance().stop();
                        heartrate=stableval;
                        SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
                        Set<String> modes = sp.getStringSet("settingLogType",new HashSet<>());
                        if (modes.contains("bloodoxygen")) {
                            measureBloodOxygen();
                        } else {
                            Logger.getInstance().Log(getApplicationContext(), steps, heartrate, oxygen);
                            updateNotification();
                            finished=true;
                        }
                    }
                }
            }

            @Override
            public void onstart() {

            }

            @Override
            public void onstop() {

            }
        });
    }

    private void measureHeartRateCompatibility(){
        errorcount = 0;
        for (int j = 0; j <= 10; j++) {
            buffer[j] = 0;
        }
        OpticalSensorManager.getInstance().start(getApplicationContext(), MeasureType.Measure_HeartRate, new HealthMeasureListener() {
            @Override
            public void onError(int i) {

            }

            @Override
            public void onHealthMeasure(int i, int j) {
                if (i != 0) {
                    Log.d(TAG, " got heartrate:" + i);
                    for (int x = 10; x > 0; x--) {
                        buffer[x] = buffer[x - 1];
                    }
                    buffer[0] = i;
                    if (buffer[10] != 0) {
                        int stableval = (buffer[0] + buffer[1] + buffer[2]) / 3;
                        Log.d(TAG, "stable value:" + stableval);
                        OpticalSensorManager.getInstance().stop();
                        heartrate=stableval;
                        SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
                        Set<String> modes = sp.getStringSet("settingLogType",new HashSet<>());
                        if (modes.contains("bloodoxygen")) {
                            measureBloodOxygen();
                        } else {
                            Logger.getInstance().Log(getApplicationContext(), steps, heartrate, oxygen);
                            updateNotification();
                            finished=true;
                        }
                    }
                }else{
                    errorcount++;
                    Log.d(TAG, "on compatibility sensor error" + errorcount);
                    if (errorcount > 20) {
                        Log.d(TAG, "watch is not worn, give up.");
                        OpticalSensorManager.getInstance().stop();
                        heartrate=0;

                        Logger.getInstance().Log(getApplicationContext(), steps, heartrate, oxygen);
                        updateNotification();
                        finished=true;
                    }
                }
            }

            @Override
            public void onstart() {

            }

            @Override
            public void onstop() {

            }
        });
    }

    private void measureBloodOxygen(){
        errorcount = 0;
        for (int j = 0; j <= 10; j++) {
            buffer[j] = 0;
        }
        OpticalSensorManager.getInstance().start(getApplicationContext(), MeasureType.Measure_BloodOxygen, new HealthMeasureListener() {
            @Override
            public void onError(int i) {
                if (i > 0) {
                    errorcount++;
                    Log.d(TAG, "on sensor error" + errorcount);
                    if (errorcount > 5) {
                        Log.d(TAG, "watch is not worn, give up.");
                        OpticalSensorManager.getInstance().stop();
                        oxygen=0;
                        Logger.getInstance().Log(getApplicationContext(), steps, heartrate, oxygen);
                        updateNotification();
                        finished=true;

                    }
                }
            }

            @Override
            public void onHealthMeasure(int i, int j) {
                if (i != 0) {
                    Log.d(TAG, " got oxygen:" + i);
                    for (int x = 10; x > 0; x--) {
                        buffer[x] = buffer[x - 1];
                    }
                    buffer[0] = i;
                    if (buffer[10] != 0) {
                        int stableval = (buffer[0] + buffer[1] + buffer[2]) / 3;
                        Log.d(TAG, "stable value:" + stableval);
                        OpticalSensorManager.getInstance().stop();
                        oxygen=stableval;
                        Logger.getInstance().Log(getApplicationContext(), steps, heartrate, oxygen);
                        updateNotification();

                        finished=true;
                    }
                }
            }

            @Override
            public void onstart() {

            }

            @Override
            public void onstop() {

            }
        });
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel serviceChannel = new NotificationChannel(
                    "1",
                    "foreground service notification",
                    NotificationManager.IMPORTANCE_MIN
            );
            NotificationManager manager =
                    getSystemService(NotificationManager.class);
            manager.createNotificationChannel(serviceChannel);
        }
    }
    private Notification getNotification() {
        Intent notificationIntent = new Intent(this, MainActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(this, 0,
                notificationIntent,
                PendingIntent.FLAG_IMMUTABLE);
                builder = new NotificationCompat.Builder(this, "1")
                .setContentTitle(getApplicationContext().getString(R.string.notification_title))
                .setContentText(getApplicationContext().getString(R.string.notification_waiting_data))
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentIntent(pendingIntent)
                .setOngoing(true);
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            builder.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE);
        }
        return builder.build();
    }
    private void updateNotification(){
        StringBuilder notification = new StringBuilder();

        int totalsteps = 0;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            LocalDateTime startdate = LocalDateTime.of(LocalDateTime.now().getYear(), LocalDateTime.now().getMonth(), LocalDateTime.now().getDayOfMonth(), 0, 0, 0);

            ArrayList<JSONObject> arraylist = Logger.getInstance().readLog(getApplicationContext(), (startdate.atZone(TimeZone.getDefault().toZoneId()).toEpochSecond()), System.currentTimeMillis() / 1000L);

            for (JSONObject jsonobj : arraylist) {
                try {
                    totalsteps += jsonobj.getInt("steps");
                } catch (JSONException e) {
                    e.printStackTrace();
                }
            }
        }
        notification.append(getApplicationContext().getString(R.string.notification_step));
        notification.append(totalsteps);
        if(heartrate!=0){
            notification.append(getApplicationContext().getString(R.string.notification_hr));
            notification.append(heartrate);
        }
        if(oxygen!=0){
            notification.append(getApplicationContext().getString(R.string.notification_oxygen));
            notification.append(oxygen);
        }
        builder.setContentText(notification);
        NotificationManager notificationManager = getSystemService(NotificationManager.class);
        notificationManager.notify(1, builder.build());
    }
}
