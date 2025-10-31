package com.ailife.betterhealth.stepSensors;

import android.content.Context;
import android.content.Intent;
import android.hardware.Sensor;
import android.hardware.SensorManager;
import android.util.Log;

import com.ailife.betterhealth.PedometerService;

public class StepSensorEmulated extends StepSensor {
    private static final String TAG = "StepSensorEmulated";

    @Override
    public boolean init(Context context) {
        Log.d(TAG, "Initializing StepSensorEmulated");
        SensorManager sensorManager = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
        if(sensorManager == null) {
            Log.d(TAG, "SensorManager not found");
            return false;
        }
        Sensor sensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        if(sensor == null) {
            Log.d(TAG, "Accelerometer not found");
            return false;
        }
        if(!PedometerService.isRunning) {
            context.startService(new Intent(context, PedometerService.class));
        }
        Log.d(TAG, "StepSensorEmulated initialized successfully");
        return true;
    }

    @Override
    public boolean isWorking(Context context) {
        return PedometerService.isRunning;
    }

    @Override
    public int getStep(Context context) {
        return PedometerService.getStep();
    }

    @Override
    public void reset(Context context) {
        PedometerService.resetStep();
    }

    @Override
    public void destroy(Context context) {
        context.stopService(new Intent(context, PedometerService.class));
    }
}
