package com.ailife.betterhealth.healthSensors;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.util.Log;
import com.ailife.betterhealth.heartCallBack;

public class HealthSensorType5 extends BaseHealthSensor {
    private static final String TAG = "HealthSensorType5";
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
        Log.d(TAG, "Starting heart rate measurement via sensor type 5");
        this.sensorManager = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
        // Sensor type 5 is Sensor.TYPE_LIGHT, but used for HR on some devices
        this.mSensor = sensorManager.getDefaultSensor(5);
        if (mSensor == null) {
            Log.e(TAG, "Sensor type 5 not found");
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
        return false; // Not supported for type 5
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
                .getDefaultSensor(5) != null;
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
