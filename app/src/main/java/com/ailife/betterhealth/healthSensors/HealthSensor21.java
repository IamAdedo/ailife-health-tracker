package com.ailife.betterhealth.healthSensors;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.util.Log;
import com.ailife.betterhealth.heartCallBack;

public class HealthSensor21 extends BaseHealthSensor {
    private static final String TAG = "HealthSensor21";
    private SensorManager sensorManager;
    private Sensor mSensor;
    private heartCallBack currentCallBack;

    private final SensorEventListener mDataListener = new SensorEventListener() {
        @Override
        public void onAccuracyChanged(Sensor sensor, int accuracy) {
        }

        @Override
        public void onSensorChanged(SensorEvent event) {
            if (event == null || event.values == null || event.values.length <= 0 || currentCallBack == null) {
                return;
            }

            int worn = event.values[0] >= 254 ? 0 : 1;
            if (worn == 0) {
                currentCallBack.onError();
                errorcount++;
                if (errorcount > 20) { // Compatibility mode uses 20 in HWlayer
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
        stop();
        Log.d(TAG, "Starting compatibility heart rate measurement");
        this.sensorManager = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
        this.mSensor = sensorManager.getDefaultSensor(Sensor.TYPE_HEART_RATE);
        if (mSensor == null) {
            Log.e(TAG, "Heart Rate sensor not found");
            return false;
        }
        this.currentCallBack = callBack;
        this.busy = true;
        resetBuffer();
        acquireWakeLock(context);
        startTimeout(callBack);
        sensorManager.registerListener(mDataListener, mSensor, SensorManager.SENSOR_DELAY_FASTEST);
        return true;
    }

    @Override
    public boolean measureBloodOxygen(Context context, heartCallBack callBack) {
        return false;
    }

    @Override
    public boolean measureBloodPressure(Context context, heartCallBack callBack) {
        return false;
    }

    @Override
    public void stop() {
        if (!busy)
            return;
        if (sensorManager != null) {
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
        return ((SensorManager) context.getSystemService(Context.SENSOR_SERVICE))
                .getDefaultSensor(Sensor.TYPE_HEART_RATE) != null;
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
