package com.smart.cc.stepcounter;

import static android.content.ContentValues.TAG;

import android.content.Context;
import android.content.SharedPreferences;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.util.Log;

import androidx.preference.PreferenceManager;

public class PEDOMETERALG {

    private static int steps;

    private static native int clearGsensorSteps();

    private static native int getGsensorSteps();

    private static native int gsensorClose();

    private static native int gsensorOpen();

    public static int enable(Context context) {
        SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(context);
        if(!sp.getBoolean("settingCompatibility",false)) {
            System.loadLibrary("pedometer");
            return gsensorOpen();
        }else{
            SensorManager sensorManager = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
            Sensor stepcounter = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER);
            if(stepcounter == null){
                return 0;
            }
            sensorManager.registerListener(new SensorEventListener() {
                @Override
                public void onSensorChanged(SensorEvent sensorEvent) {
                    steps = (int) sensorEvent.values[0];
                    Log.d(TAG, "onCompatibilitySensorChanged: " + steps);
                }

                @Override
                public void onAccuracyChanged(Sensor sensor, int i) {

                }
            }, stepcounter, 3);
            Log.d(TAG, "onCompatibilitySensorChanged: registered");
            return 1;
        }
    }

    public static int getSteps(Context context) {
        SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(context);
        if(!sp.getBoolean("settingCompatibility",false)) {
            return getGsensorSteps();
        }else{
            return steps;
        }
    }

    public static int clear() {
        return clearGsensorSteps();
    }

    public static void disable() {
        gsensorClose();
    }

    static {

    }
}