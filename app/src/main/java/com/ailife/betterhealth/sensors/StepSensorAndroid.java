package com.ailife.betterhealth.sensors;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;

public class StepSensorAndroid extends StepSensor {
    SensorEventListener listener;
    int steps = -1;

    @Override
    public boolean init(Context context) {
        SensorManager sensorManager = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
        if(sensorManager == null) {
            return false;
        }
        Sensor sensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER);
        if(sensor == null) {
            return false;
        }
        listener = new SensorEventListener() {
            @Override
            public void onSensorChanged(android.hardware.SensorEvent event) {
                steps = (int) event.values[0];
            }
            @Override
            public void onAccuracyChanged(android.hardware.Sensor sensor, int accuracy) {
            }
        };
        sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_NORMAL);
        return true;

    }

    @Override
    public void destroy(Context context) {
        SensorManager sensorManager = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
        if(sensorManager != null && listener != null) {
            sensorManager.unregisterListener(listener);
        }
    }

    @Override
    public int getStep(Context context) {
        return steps;
    }

    @Override
    public boolean isWorking(Context context) {
        return listener != null;
    }
}
