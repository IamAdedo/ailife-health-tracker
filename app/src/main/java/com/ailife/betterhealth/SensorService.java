package com.ailife.betterhealth;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

public class SensorService extends Service {

    private static final String TAG = SensorService.class.getSimpleName();

    Runnable mRunnable;
    Handler m_Handler;
    int errorcount;
    int[] buffer={0,0,0,0,0,0,0,0,0,0,0};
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
                errorcount = 0;
                for (int j=0;j<=10;j++){
                    buffer[j]=0;
                }
                OpticalSensorManager.getInstance().start(getApplicationContext(), MeasureType.Measure_HeartRate, new HealthMeasureListener() {
                    @Override
                    public void onError(int i) {
                        if(i>0){
                            errorcount++;
                            Log.d(TAG, "on sensor error"+errorcount);
                            if(errorcount>5){
                                Log.d(TAG, "watch is not worn, give up.");
                                OpticalSensorManager.getInstance().stop();
                                Logger.getInstance().Log(getApplicationContext(),"failed");
                            }
                        }
                    }

                    @Override
                    public void onHealthMeasure(int i, int j) {
                        if(i != 0){
                            Log.d(TAG, " got heartrate:"+i );
                            for (int x=10;x>0;x--){
                                buffer[x]=buffer[x-1];
                            }
                            buffer[0]=i;
                            if(buffer[10]!=0){
                                int stableval=(buffer[0]+buffer[1]+buffer[2])/3;
                                Log.d(TAG, "stable value:"+stableval );
                                OpticalSensorManager.getInstance().stop();
                                Logger.getInstance().Log(getApplicationContext(),String.valueOf(stableval));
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
                m_Handler.removeCallbacksAndMessages(null);
                m_Handler.postDelayed(mRunnable, Settings.getInstance().getInterval()* 60000L);// move this inside the run method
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
                NotificationCompat.Builder builder = new NotificationCompat.Builder(this, "1")
                .setContentTitle("useless notification")
                .setContentText("logging your health data")
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentIntent(pendingIntent)
                .setOngoing(true);
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {

            builder.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE);
        }
        return builder.build();
    }
}
