package com.ailife.betterhealth.healthSensors;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.util.Log;
import com.ailife.betterhealth.heartCallBack;

public class HealthSensor21x31 extends BaseHealthSensor {
    private static final String TAG = "HealthSensor21x31";
    private static final int TYPE_HEART_RATE = 21;
    private static final int TYPE_BLOOD_OXYGEN = 31;

    private SensorManager sensorManager;
    private Sensor mSensor;
    private heartCallBack currentCallBack;
    private int currentMeasureType; // 1: HR, 2: O2

    private final SensorEventListener mDataListener = new SensorEventListener() {
        @Override
        public void onAccuracyChanged(Sensor sensor, int accuracy) {
            // No wear detection for this sensor type
        }

        @Override
        public void onSensorChanged(SensorEvent event) {
            if (event == null || event.values == null || event.values.length == 0 || currentCallBack == null) {
                return;
            }

            // Extract sensor value based on measurement type
            int value;
            if (currentMeasureType == 1) {
                // Heart rate: read from values[0]
                value = (int) (event.values[0] + 0.5f);
            } else {
                // Blood oxygen (type 31): read from values[1]
                if (event.values.length > 1) {
                    value = (int) (event.values[1] + 0.5f);
                } else {
                    Log.d(TAG, "No values[1] available for blood oxygen");
                    currentCallBack.onWait();
                    return;
                }
            }

            if (value > 0) {
                Log.d(TAG, "Value received: " + value + " (type=" + currentMeasureType + ")");
                // Use BaseHealthSensor's stability calculation
                // It handles both "stable" and "timeout" stop conditions
                if (calculateStableValue(value, currentCallBack)) {
                    // Stable value achieved, stop measurement
                    stop();
                }
            } else {
                Log.d(TAG, "Waiting for value (type=" + currentMeasureType + ")");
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
        // Blood pressure not supported by sensor types 21 and 31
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
