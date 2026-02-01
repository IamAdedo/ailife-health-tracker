package com.ailife.betterhealth.healthSensors;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.util.Log;
import com.ailife.betterhealth.SystemProperties;
import com.ailife.betterhealth.heartCallBack;
import java.util.Objects;

public class HealthSensor21HSC extends BaseHealthSensor {
    private static final String TAG = "HealthSensor21HSC";
    private SensorManager sensorManager;
    private Sensor mSensor;
    private heartCallBack currentCallBack;
    private int currentMeasureType = 0; // 1: HR, 2: Oxygen

    private final SensorEventListener mDataListener = new SensorEventListener() {
        @Override
        public void onAccuracyChanged(Sensor sensor, int accuracy) {
        }

        @Override
        public void onSensorChanged(SensorEvent event) {
            if (event == null || event.values == null || event.values.length <= 0 || currentCallBack == null) {
                return;
            }

            int worn = 1;
            if (event.values.length > 7) {
                if (event.values[7] == 3 || event.values[7] == 1) {
                    worn = 0;
                }
            }

            if (worn == 0) {
                currentCallBack.onError();
                errorcount++;
                if (errorcount > 5) {
                    Log.d(TAG, "Watch not worn, stopping");
                    currentCallBack.onGiveUp();
                    stop();
                }
                return;
            }

            errorcount = 0;

            float val1 = event.values[0];

            if (val1 > 0) {
                if (calculateStableValue((int) val1, currentCallBack)) {
                    stop();
                }
            } else {
                currentCallBack.onWait();
            }
        }
    };

    @Override
    public boolean measureHeartRate(Context context, heartCallBack callBack) {
        HSCMode("1");
        return startMeasurement(context, 1, callBack);
    }

    @Override
    public boolean measureBloodOxygen(Context context, heartCallBack callBack) {
        HSCMode("2");
        return startMeasurement(context, 2, callBack);
    }

    @Override
    public boolean measureBloodPressure(Context context, heartCallBack callBack) {
        return false; // Not supported by this sensor
    }

    private boolean startMeasurement(Context context, int measureType, heartCallBack callBack) {
        stop();
        Log.d(TAG, "Starting measurement type: " + measureType);
        this.sensorManager = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
        this.mSensor = sensorManager.getDefaultSensor(Sensor.TYPE_HEART_RATE);
        if (mSensor == null) {
            Log.e(TAG, "Heart Rate sensor not found");
            return false;
        }
        this.currentCallBack = callBack;
        this.currentMeasureType = measureType;
        this.busy = true;
        resetBuffer();
        acquireWakeLock(context);
        startTimeout(callBack);
        sensorManager.registerListener(mDataListener, mSensor, SensorManager.SENSOR_DELAY_FASTEST);
        return true;
    }

    @Override
    public void stop() {
        if (!busy)
            return;
        if (currentMeasureType == 2) {
            HSCMode("1"); // Reset to HR mode when stopping oxygen measurement
        }
        if (sensorManager != null) {
            sensorManager.unregisterListener(mDataListener);
        }
        sensorManager = null;
        mSensor = null;
        currentMeasureType = 0;

        super.stop();

        if (currentCallBack != null) {
            heartCallBack temp = currentCallBack;
            currentCallBack = null;
            temp.onStop();
        }
    }

    private void HSCMode(String mode) {
        String key = "persist.sys.heartrate_test_mode";
        if (!Objects.equals(SystemProperties.get(key, "0"), mode)) {
            Log.d(TAG, "Setting " + key + " to " + mode + " (trying normal set)");
            SystemProperties.set(key, mode);
            if (!Objects.equals(SystemProperties.get(key, "0"), mode)) {
                Log.d(TAG, "Normal set failed, falling back to root");
                SystemProperties.setWroot(key, mode);
            }
        }
    }

    @Override
    public boolean isHeartRateAvailable(Context context) {
        return ((SensorManager) context.getSystemService(Context.SENSOR_SERVICE))
                .getDefaultSensor(Sensor.TYPE_HEART_RATE) != null;
    }

    @Override
    public boolean isBloodOxygenAvailable(Context context) {
        return isHeartRateAvailable(context);
    }

    @Override
    public boolean isBloodPressureAvailable(Context context) {
        return false;
    }
}
