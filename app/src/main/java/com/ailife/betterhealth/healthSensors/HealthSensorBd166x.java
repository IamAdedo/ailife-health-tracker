package com.ailife.betterhealth.healthSensors;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import com.ailife.betterhealth.heartCallBack;
import com.smart.cc.stepcounter.JniHall;

public class HealthSensorBd166x extends BaseHealthSensor {
    private static final String TAG = "HealthSensorBd166x";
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
        return false;
    }

    @Override
    public boolean measureBloodPressure(Context context, heartCallBack callBack) {
        return false;
    }

    private boolean startMeasurement(Context context, int measureType, heartCallBack callBack) {
        if (busy)
            return false;

        Log.d(TAG, "Starting measurement type: " + measureType);

        if (!JniHall.isLibraryLoaded()) {
            Log.e(TAG, "Native library myled_jni not loaded");
            return false;
        }

        this.currentMeasureType = measureType;
        this.currentCallBack = callBack;
        this.busy = true;

        resetBuffer();
        acquireWakeLock(context);
        startTimeout(callBack);

        try {
            JniHall.openDev();
            JniHall.devOn();
        } catch (Exception e) {
            Log.e(TAG, "Error starting native sensor: " + e.getMessage());
        }

        handler = new Handler(Looper.getMainLooper());
        runnable = new Runnable() {
            @Override
            public void run() {
                if (!busy)
                    return;

                int[] iArr = JniHall.read_bd166x_Array(5);
                if (iArr != null && iArr.length > 4) {
                    int val = iArr[0];

                    // Specific logic for BD166X
                    if (iArr[4] == 1) {
                        JniHall.writeFile("0");
                    } else if (iArr[4] == 2) {
                        JniHall.writeFile("1");
                    }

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

        if (JniHall.isLibraryLoaded()) {
            try {
                JniHall.devOff();
                JniHall.closeDev();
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
        return JniHall.isLibraryLoaded();
    }

    @Override
    public boolean isBloodOxygenAvailable(Context context) {
        return false;
    }

    @Override
    public boolean isBloodPressureAvailable(Context context) {
        return false;
    }
}
