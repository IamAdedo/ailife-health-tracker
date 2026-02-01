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
    private int offset = 0;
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

        // Load offset from SharedPreferences
        offset = context.getSharedPreferences("StepSensorAndroid", Context.MODE_PRIVATE)
                .getInt("offset", 0);
        Log.d(TAG, "Loaded offset: " + offset);

        if (listener != null) {
            Log.d(TAG, "Listener already registered, skipping");
            return true;
        }
        listener = new SensorEventListener() {
            @Override
            public void onSensorChanged(android.hardware.SensorEvent event) {
                steps = (int) event.values[0];
                Log.d(TAG, "onSensorChanged: rawSteps=" + steps + ", steps=" + (steps - offset));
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
        if (steps == -1)
            return -1;

        // Handle reboot: If hardware steps reset to 0, the offset becomes invalid.
        if (steps < offset) {
            Log.w(TAG, "Hardware steps (" + steps + ") less than offset (" + offset
                    + "). Resetting offset to 0 due to reboot detection.");
            offset = 0;
            context.getSharedPreferences("StepSensorAndroid", Context.MODE_PRIVATE)
                    .edit().putInt("offset", offset).apply();
        }

        int currentSteps = steps - offset;
        Log.d(TAG, "getStep: raw=" + steps + ", offset=" + offset + ", returning=" + currentSteps);
        return Math.max(0, currentSteps);
    }

    @Override
    public void reset(Context context) {
        if (steps != -1) {
            offset = steps;
            context.getSharedPreferences("StepSensorAndroid", Context.MODE_PRIVATE)
                    .edit().putInt("offset", offset).apply();
            Log.d(TAG, "Reset performed, new offset: " + offset);
        }
    }

    @Override
    public boolean isWorking(Context context) {
        return listener != null && sensorManager != null;
    }
}
