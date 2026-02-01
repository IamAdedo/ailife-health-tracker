package com.ailife.betterhealth.healthSensors;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import com.ailife.betterhealth.heartCallBack;
import com.smart.cc.heart.HeartRateGh3018;

public class HealthSensorGh3018 extends BaseHealthSensor {
    private static final String TAG = "HealthSensorGh3018";
    private Handler handler;
    private Runnable runnable;
    private heartCallBack currentCallBack;
    private int currentMeasureType; // 1: HR, 2: O2

    @Override
    public boolean measureHeartRate(Context context, heartCallBack callBack) {
        return startMeasurement(context, 1, callBack);
    }

    @Override
    public boolean measureBloodOxygen(Context context, heartCallBack callBack) {
        return startMeasurement(context, 2, callBack);
    }

    @Override
    public boolean measureBloodPressure(Context context, heartCallBack callBack) {
        return false;
    }

    private boolean startMeasurement(Context context, int measureType, heartCallBack callBack) {
        if (busy)
            return false;

        Log.d(TAG, "Starting measurement type: " + measureType);

        if (!HeartRateGh3018.isLibraryLoaded()) {
            Log.e(TAG, "Native library gh30x_jni not loaded");
            return false;
        }

        this.currentMeasureType = measureType;
        this.currentCallBack = callBack;
        this.busy = true;

        resetBuffer();
        acquireWakeLock(context);
        startTimeout(callBack);

        try {
            HeartRateGh3018.openDev();
            // Mode 1: HR, Mode 3: SpO2 (based on reference)
            HeartRateGh3018.devOn(measureType == 1 ? 1 : 3);
        } catch (Exception e) {
            Log.e(TAG, "Error starting native sensor: " + e.getMessage());
        }

        handler = new Handler(Looper.getMainLooper());
        runnable = new Runnable() {
            @Override
            public void run() {
                if (!busy)
                    return;

                int[] data = HeartRateGh3018.read_gh30x_Array(5);
                if (data != null && data.length > 2) {
                    // Ref: GH3018 Array: [0] = HR, [2] = Blood Oxygen (%)
                    int val = (currentMeasureType == 1) ? data[0] : data[2];

                    if (val > 0) {
                        if (calculateStableValue(val, currentCallBack)) {
                            stop();
                            return;
                        }
                    } else {
                        currentCallBack.onWait();
                    }
                } else {
                    currentCallBack.onWait();
                }
                handler.postDelayed(this, 1000L);
            }
        };
        handler.post(runnable);
        return true;
    }

    @Override
    public void stop() {
        if (!busy)
            return;
        Log.d(TAG, "Stopping measurement");
        if (handler != null && runnable != null) {
            handler.removeCallbacks(runnable);
        }

        if (HeartRateGh3018.isLibraryLoaded()) {
            try {
                HeartRateGh3018.devOff();
                HeartRateGh3018.closeDev();
            } catch (Exception e) {
                Log.e(TAG, "Error stopping native sensor: " + e.getMessage());
            }
        }
        handler = null;
        runnable = null;

        super.stop();

        if (currentCallBack != null) {
            heartCallBack temp = currentCallBack;
            currentCallBack = null;
            temp.onStop();
        }
    }

    @Override
    public boolean isHeartRateAvailable(Context context) {
        return HeartRateGh3018.isLibraryLoaded();
    }

    @Override
    public boolean isBloodOxygenAvailable(Context context) {
        return HeartRateGh3018.isLibraryLoaded();
    }

    @Override
    public boolean isBloodPressureAvailable(Context context) {
        return false;
    }
}
