package com.ailife.betterhealth.healthSensors;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import com.ailife.betterhealth.heartCallBack;
import java.util.Random;

public class HealthSensorFake extends BaseHealthSensor {
    private static final String TAG = "HealthSensorFake";
    private Handler handler;
    private Runnable runnable;
    private int fakeval;
    private heartCallBack currentCallBack;

    @Override
    public boolean measureHeartRate(Context context, heartCallBack callBack) {
        stop();
        busy = true;
        currentCallBack = callBack;
        startTimeout(callBack);
        fakeval = 65;
        Random random = new Random(System.currentTimeMillis());
        Log.d(TAG, "start fake heart rate");
        handler = new Handler(Looper.getMainLooper());
        runnable = new Runnable() {
            @Override
            public void run() {
                if (errorcount < 10) {
                    callBack.onWait();
                    handler.postDelayed(this, 1000L);
                } else if (errorcount < 20) {
                    fakeval = fakeval + random.nextInt(11) - 5; // -5 to +5
                    if (fakeval < 55)
                        fakeval = 55;
                    if (fakeval > 85)
                        fakeval = 85;
                    callBack.onInstaVal(fakeval, 0);
                    handler.postDelayed(this, 1000L);
                } else {
                    callBack.onStableVal(fakeval, 0);
                    stop();
                }
                errorcount++;
            }
        };
        handler.post(runnable);
        return true;
    }

    @Override
    public boolean measureBloodOxygen(Context context, heartCallBack callBack) {
        stop();
        busy = true;
        currentCallBack = callBack;
        startTimeout(callBack);
        fakeval = 95;
        Random random = new Random(System.currentTimeMillis());
        Log.d(TAG, "start fake blood oxygen");
        handler = new Handler(Looper.getMainLooper());
        runnable = new Runnable() {
            @Override
            public void run() {
                if (errorcount < 10) {
                    callBack.onWait();
                    handler.postDelayed(this, 1000L);
                } else if (errorcount < 20) {
                    fakeval = fakeval + random.nextInt(5) - 2; // -2 to +2
                    if (fakeval < 90)
                        fakeval = 90;
                    if (fakeval > 100)
                        fakeval = 100;
                    callBack.onInstaVal(fakeval, 0);
                    handler.postDelayed(this, 1000L);
                } else {
                    callBack.onStableVal(fakeval, 0);
                    stop();
                }
                errorcount++;
            }
        };
        handler.post(runnable);
        return true;
    }

    @Override
    public boolean measureBloodPressure(Context context, heartCallBack callBack) {
        stop();
        busy = true;
        currentCallBack = callBack;
        startTimeout(callBack);
        Log.d(TAG, "start fake blood pressure");
        handler = new Handler(Looper.getMainLooper());
        runnable = new Runnable() {
            @Override
            public void run() {
                if (errorcount < 10) {
                    callBack.onWait();
                    handler.postDelayed(this, 1000L);
                } else {
                    callBack.onStableVal(113, 75);
                    stop();
                }
                errorcount++;
            }
        };
        handler.post(runnable);
        return true;
    }

    @Override
    public void stop() {
        if (!busy)
            return;
        if (handler != null && runnable != null) {
            handler.removeCallbacks(runnable);
        }
        handler = null;
        runnable = null;
        errorcount = 0;

        super.stop();

        if (currentCallBack != null) {
            heartCallBack temp = currentCallBack;
            currentCallBack = null;
            temp.onStop();
        }
    }

    @Override
    public boolean isHeartRateAvailable(Context context) {
        return true;
    }

    @Override
    public boolean isBloodOxygenAvailable(Context context) {
        return true;
    }

    @Override
    public boolean isBloodPressureAvailable(Context context) {
        return true;
    }
}
