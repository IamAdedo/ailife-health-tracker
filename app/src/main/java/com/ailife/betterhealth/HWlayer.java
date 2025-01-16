package com.ailife.betterhealth;

import static android.content.ContentValues.TAG;

import static com.smart.cc.stepcounter.PEDOMETERALG.gsensorOpen;

import android.content.Context;
import android.content.SharedPreferences;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.util.Log;


import androidx.preference.PreferenceManager;

import com.smart.cc.stepcounter.PEDOMETERALG;

import java.util.HashSet;
import java.util.Set;

public class HWlayer {
    static SharedPreferences sp = null;
    static SensorManager sensorManager = null;
    static Sensor stepcounter = null;
    static int steps;


    public static void init(Context context) {
        if (sp == null) {
            sp = PreferenceManager.getDefaultSharedPreferences(context);
        }
        if(!(initCheckStep(context)>0)) {
            stepFailed();
        }
        if(!checkHeart(context)) {
            heartFailed();
        }

    }


    public static int steps() {
        switch (sp.getString("settingStepSensor", "1")) {

            case "1":   //smartcc pedometer
                return PEDOMETERALG.getSteps();
            case "2":   //hsystemassist
                return 0;
            case "3":
                return steps;
            default:
                return 0;
        }
    }

    public static boolean heartrate(Context context, heartCallBack callBack) {
        if(!checkHeart(context)){
            return false;
        }
        errorcount = 0;
        for (int j = 0; j <= 10; j++) {
            buffer[j] = 0;
        }
        OpticalSensorManager.getInstance().start(getApplicationContext(), MeasureType.Measure_HeartRate, new HealthMeasureListener() {
            @Override
            public void onError(int i) {
                if (i > 0) {
                    errorcount++;
                    Log.d(TAG, "on sensor error" + errorcount);
                    if (errorcount > 5) {
                        Log.d(TAG, "watch is not worn, give up.");
                        heartrate=0;
                        OpticalSensorManager.getInstance().stop();
                    }
                }
            }

            @Override
            public void onHealthMeasure(int i, int j) {
                if (i != 0) {
                    Log.d(TAG, " got heartrate:" + i);
                    for (int x = 10; x > 0; x--) {
                        buffer[x] = buffer[x - 1];
                    }
                    buffer[0] = i;
                    if (buffer[10] != 0) {
                        int stableval = (buffer[0] + buffer[1] + buffer[2]) / 3;
                        Log.d(TAG, "stable value:" + stableval);
                        heartrate=stableval;
                        OpticalSensorManager.getInstance().stop();
                    }
                }
            }

            @Override
            public void onstart() {

            }

            @Override
            public void onstop() {
                SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
                Set<String> modes = sp.getStringSet("settingLogType",new HashSet<>());
                if (modes.contains("bloodoxygen")) {
                    measureBloodOxygen();
                } else {
                    setFinished();
                }
            }
        });


        return true;
    }

    public static boolean bloodoxygen() {
    return false;
    }
    public static boolean bloodpressure() {
    return false;
    }

    public static void stop() {

    }

    private static int initCheckStep(Context context) {

        switch (sp.getString("settingStepSensor", "1")) {

            case "1":   //smartcc pedometer
                return PEDOMETERALG.enable();
            case "2":   //hsystemassist
                return 0;
            case "3":
                if (sensorManager == null){
                    sensorManager = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
                }
                stepcounter = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER);
                if (stepcounter == null) {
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
            default:
                return 0;
        }
    }

    private static void stepFailed() {

    }

    private static boolean checkHeart(Context context) {
        Sensor sensor = null;
        switch (sp.getString("settingHeartSensor", "1")) {
            case "1":
                if (sensorManager == null){
                    sensorManager = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
                }
                sensor = sensorManager.getDefaultSensor(65599);
                return sensor != null;
            case "2":
                if (sensorManager == null){
                    sensorManager = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
                }
                sensor = sensorManager.getDefaultSensor(Sensor.TYPE_HEART_RATE);
                if(sensor != null){
                    String str = SystemProperties.get("heartraue.model.name", "");
                    return str.equals("NORMAL");
                }else{
                    return false;
                }
            case "3":
                if (sensorManager == null){
                    sensorManager = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
                }
                sensor = sensorManager.getDefaultSensor(Sensor.TYPE_HEART_RATE);
                return sensor != null;
            default:
                return false;
        }
    }

    private static boolean checkOxygen(Context context){
        Sensor sensor = null;
        switch (sp.getString("settingHeartSensor", "1")) {
            case "1":
                if (sensorManager == null){
                    sensorManager = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
                }
                sensor = sensorManager.getDefaultSensor(65596);
                return sensor != null;
            case "2":
                if (sensorManager == null){
                    sensorManager = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
                }
                sensor = sensorManager.getDefaultSensor(Sensor.TYPE_HEART_RATE);
                if(sensor != null){
                    String str = SystemProperties.get("heartraue.model.name", "");
                    return str.equals("NORMAL");
                }else{
                    return false;
                }
            case "3":
                return false;
            default:
                return false;
        }
    }

    private static boolean checkPressure(Context context){
        Sensor sensor = null;
        switch (sp.getString("settingHeartSensor", "1")) {
            case "1":
                if (sensorManager == null){
                    sensorManager = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
                }
                sensor = sensorManager.getDefaultSensor(65598);
                return sensor != null;
            case "2":
                return false;
            case "3":
                return false;
            default:
                return false;
        }
    }

    private static void heartFailed() {

    }


}