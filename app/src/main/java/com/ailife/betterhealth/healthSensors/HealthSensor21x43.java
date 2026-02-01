package com.ailife.betterhealth.healthSensors;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.util.Log;
import com.ailife.betterhealth.heartCallBack;

public class HealthSensor21x43 extends BaseHealthSensor {
    private static final String TAG = "HealthSensor21x43";
    private static final int TYPE_HEART_RATE = 21;
    private static final int TYPE_BLOOD_OXYGEN = 43;

    private SensorManager sensorManager;
    private Sensor mSensor;
    private heartCallBack currentCallBack;
    private int currentMeasureType; // 1: HR, 2: O2
    private boolean isWorn = false;

    private final SensorEventListener mDataListener = new SensorEventListener() {
        @Override
        public void onAccuracyChanged(Sensor sensor, int accuracy) {
            // Wear detection: accuracy == 2 means device is worn
            if (accuracy == 2) {
                isWorn = true;
                Log.d(TAG, "Device worn detected (accuracy=" + accuracy + ")");
            } else {
                isWorn = false;
                Log.d(TAG, "Device not worn (accuracy=" + accuracy + ")");
            }
        }

        @Override
        public void onSensorChanged(SensorEvent event) {
            if (event == null || event.values == null || event.values.length == 0 || currentCallBack == null) {
                return;
            }

            // Wear detection check
            if (!isWorn) {
                currentCallBack.onError();
                errorcount++;
                if (errorcount > 10) {
                    Log.d(TAG, "Too many errors (not worn), giving up");
                    currentCallBack.onGiveUp();
                    stop();
                }
                return;
            }

            // Reset error count when worn
            errorcount = 0;

            // Extract sensor value
            int value = (int) (event.values[0] + 0.5f);

            if (value > 0) {
                Log.d(TAG, "Value received: " + value);
                // Use BaseHealthSensor's stability calculation
                // It handles both "stable" and "timeout" stop conditions
                if (calculateStableValue(value, currentCallBack)) {
                    // Stable value achieved, stop measurement
                    stop();
                }
            } else {
                Log.d(TAG, "Waiting for value");
                // Invalid value, still waiting
                currentCallBack.onWait();
            }
        }
    };

    @Override
    public boolean measureHeartRate(Context context, heartCallBack callBack) {
        Log.d(TAG, "Starting heart rate measurement");
        return startMeasurement(context, TYPE_HEART_RATE, 1, callBack);
    }

    @Override
    public boolean measureBloodOxygen(Context context, heartCallBack callBack) {
        Log.d(TAG, "Starting blood oxygen measurement");
        return startMeasurement(context, TYPE_BLOOD_OXYGEN, 2, callBack);
    }

    @Override
    public boolean measureBloodPressure(Context context, heartCallBack callBack) {
        // Blood pressure not supported by sensor types 21 and 43
        return false;
    }

    private boolean startMeasurement(Context context, int sensorType, int measureType, heartCallBack callBack) {
        if (busy) {
            Log.d(TAG, "Sensor already busy");
            return false;
        }

        sensorManager = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
        if (sensorManager == null) {
            Log.e(TAG, "SensorManager not available");
            return false;
        }

        mSensor = sensorManager.getDefaultSensor(sensorType);
        if (mSensor == null) {
            Log.e(TAG, "Sensor type " + sensorType + " not available");
            return false;
        }

        Log.d(TAG, "Starting measurement with sensor type " + sensorType +
                " (vendor: " + mSensor.getVendor() + ", name: " + mSensor.getName() + ")");

        currentMeasureType = measureType;
        currentCallBack = callBack;
        busy = true;
        isWorn = true;
        errorcount = 0;

        // Reset buffer and timing
        resetBuffer();

        // Acquire wake lock to keep device awake during measurement
        acquireWakeLock(context);
        startTimeout(callBack);

        // Register sensor listener
        boolean registered = sensorManager.registerListener(
                mDataListener,
                mSensor,
                SensorManager.SENSOR_DELAY_NORMAL);

        if (!registered) {
            Log.e(TAG, "Failed to register sensor listener");
            busy = false;
            releaseWakeLock();
            return false;
        }

        // Notify callback that we're waiting for data
        callBack.onWait();
        return true;
    }

    @Override
    public void stop() {
        if (!busy)
            return;
        Log.d(TAG, "Stopping measurement");

        if (sensorManager != null && mDataListener != null) {
            sensorManager.unregisterListener(mDataListener);
        }
        sensorManager = null;
        mSensor = null;
        isWorn = true;

        super.stop();

        if (currentCallBack != null) {
            heartCallBack temp = currentCallBack;
            currentCallBack = null;
            temp.onStop();
        }
    }

    @Override
    public boolean isHeartRateAvailable(Context context) {
        SensorManager sm = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
        if (sm == null)
            return false;
        return sm.getDefaultSensor(TYPE_HEART_RATE) != null;
    }

    @Override
    public boolean isBloodOxygenAvailable(Context context) {
        SensorManager sm = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
        if (sm == null)
            return false;
        return sm.getDefaultSensor(TYPE_BLOOD_OXYGEN) != null;
    }

    @Override
    public boolean isBloodPressureAvailable(Context context) {
        // Blood pressure not supported
        return false;
    }
}
