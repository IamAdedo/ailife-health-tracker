package com.ailife.betterhealth.healthSensors;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.util.Log;
import com.ailife.betterhealth.heartCallBack;

import java.util.Arrays;

public class HealthSensorZtAsr extends BaseHealthSensor {
    private static final String TAG = "HealthSensorZtAsr";
    private static final int TYPE_HEART_RATE = 43;
    private static final int TYPE_BLOOD_OXYGEN = 44;

    private SensorManager sensorManager;
    private Sensor mSensor;
    private heartCallBack currentCallBack;
    private int currentMeasureType; // 1: HR, 2: O2
    private boolean isOnBody = true;

    private final SensorEventListener mDataListener = new SensorEventListener() {
        @Override
        public void onAccuracyChanged(Sensor sensor, int accuracy) {
        }

        @Override
        public void onSensorChanged(SensorEvent event) {
            if (event == null || event.values == null || event.values.length < 2 || currentCallBack == null) {
                return;
            }

            float[] fArr = event.values;
            Log.d(TAG, "ZT ASR sensor values=" + Arrays.toString(fArr));

            // Based on decompiled source:
            // values[1] == 0.0f means off-body
            if (fArr[1] == 0.0f) {
                Log.d(TAG, "Off-body detected");
                isOnBody = false;
                currentCallBack.onError();
                errorcount++;
                if (errorcount > 10) {
                    Log.d(TAG, "Too many errors (off-body), giving up");
                    currentCallBack.onGiveUp();
                    stop();
                }
                return;
            }

            isOnBody = true;
            errorcount = 0;

            // values[0] is the measurement value
            float val = fArr[0];
            int value = (int) (val + 0.5f);

            if (value > 0) {
                Log.d(TAG, "Value received: " + value);
                if (calculateStableValue(value, currentCallBack)) {
                    stop();
                }
            } else {
                Log.d(TAG, "Waiting for value");
                currentCallBack.onWait();
            }
        }
    };

    @Override
    public boolean measureHeartRate(Context context, heartCallBack callBack) {
        Log.d(TAG, "Starting heart rate measurement (type 43)");
        return startMeasurement(context, TYPE_HEART_RATE, 1, callBack);
    }

    @Override
    public boolean measureBloodOxygen(Context context, heartCallBack callBack) {
        Log.d(TAG, "Starting blood oxygen measurement (type 44)");
        return startMeasurement(context, TYPE_BLOOD_OXYGEN, 2, callBack);
    }

    @Override
    public boolean measureBloodPressure(Context context, heartCallBack callBack) {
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
        isOnBody = true;
        errorcount = 0;

        resetBuffer();
        acquireWakeLock(context);
        startTimeout(callBack);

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
        return sm != null && sm.getDefaultSensor(TYPE_HEART_RATE) != null;
    }

    @Override
    public boolean isBloodOxygenAvailable(Context context) {
        SensorManager sm = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
        return sm != null && sm.getDefaultSensor(TYPE_BLOOD_OXYGEN) != null;
    }

    @Override
    public boolean isBloodPressureAvailable(Context context) {
        return false;
    }
}
