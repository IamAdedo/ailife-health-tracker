package com.ailife.betterhealth.stepSensors;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.util.Log;

public class StepSensorAndroid extends StepSensor {
    private static final String TAG = "StepSensorAndroid";

    private SensorManager sensorManager;
    private Sensor sensor;
    private SensorEventListener listener;
    private int steps = -1;

    @Override
    public boolean init(Context context) {
        Log.d(TAG, "Initializing StepSensorAndroid");
        sensorManager = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
        if (sensorManager == null) {
            Log.d(TAG, "SensorManager not found");
            return false;
        }
        sensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER);
        if (sensor == null) {
            Log.d(TAG, "Step counter sensor not found");
            return false;
        }
        if (listener != null) {
            Log.d(TAG, "Listener already registered, skipping");
            return true;
        }
        listener = new SensorEventListener() {
            @Override
            public void onSensorChanged(android.hardware.SensorEvent event) {
                steps = (int) event.values[0];
                Log.d(TAG, "onSensorChanged: steps=" + steps);
            }

            @Override
            public void onAccuracyChanged(android.hardware.Sensor sensor, int accuracy) {
                Log.d(TAG, "onAccuracyChanged: accuracy=" + accuracy);
            }
        };
        sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_NORMAL);
        Log.d(TAG, "StepSensorAndroid initialized successfully");
        return true;
    }

    @Override
    public void destroy(Context context) {
        if (sensorManager != null && listener != null) {
            sensorManager.unregisterListener(listener);
        }
        sensorManager = null;
        sensor = null;
        listener = null;
    }

    @Override
    public int getStep(Context context) {
        Log.d(TAG, "getStep called, returning: " + steps);
        return steps;
    }

    @Override
    public boolean isWorking(Context context) {
        return listener != null && sensorManager != null;
    }
}
