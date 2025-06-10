package com.ailife.betterhealth.sensors;

import android.content.Context;
import android.content.Intent;
import android.hardware.Sensor;
import android.hardware.SensorManager;

import com.ailife.betterhealth.PedometerService;

public class StepSensorEmulated extends StepSensor {
    @Override
    public boolean init(Context context) {
        SensorManager sensorManager = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
        if(sensorManager == null) {
            return false;
        }
        Sensor sensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        if(sensor == null) {
            return false;
        }
        if(!PedometerService.isRunning) {
            context.startService(new Intent(context, PedometerService.class));
        }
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
