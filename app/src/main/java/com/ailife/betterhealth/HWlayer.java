package com.ailife.betterhealth;

import static android.content.ContentValues.TAG;

import android.app.ActivityManager;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Looper;
import android.util.Log;
import android.widget.Toast;
import android.os.Handler;


import androidx.preference.PreferenceManager;

import com.smart.cc.stepcounter.PEDOMETERALG;

import java.util.Arrays;
import java.util.List;
import java.util.Random;

public class HWlayer {
    static SharedPreferences sp = null;
    static SensorManager sensorManager = null;
    static Sensor stepcounter = null;
    static int steps;

    static int errorcount;
    static int val1;
    static int val2;
    static int[] buffer={0,0,0,0,0,0,0,0,0,0,0};

    static Handler handler;
    static Handler handler2;
    static Runnable runnable;
    static Runnable runnable2;
    static int fakeval;


    public static void init(Context context) {
        if (sp == null) {
            sp = PreferenceManager.getDefaultSharedPreferences(context);
        }
        if(!(initCheckStep(context)>0)) {
            stepFailed(context);
        }
        if(!checkHeart(context)) {
            heartFailed(context);
        }

    }


    public static int steps() {
        switch (sp.getString("settingStepSensor", "1")) {

            case "1":   //smartcc pedometer
                return PEDOMETERALG.getSteps();
            case "2":   //hsystemassist
                return hscstep.getStep();
            case "3":
                return steps;
            case "4":
                return PedometerService.getStep();
            default:
                return 0;
        }
    }

    public static boolean heartrate(Context context, heartCallBack callBack) {
        if(!checkHeart(context)){
            Log.e(TAG, "heartrate check failed");
            return false;
        }

        errorcount = 0;
        for (int j = 0; j <= 10; j++) {
            buffer[j] = 0;
        }
        if(sp.getString("settingHeartSensor", "1").equals("4")){
            fakeval=65;
            Random Random = new Random(steps());
            handler = new Handler();
            runnable = new Runnable(){
                @Override
                public void run() {
                    if(errorcount<10){
                        callBack.onWait();
                        handler.removeCallbacksAndMessages(null);
                        handler.postDelayed(runnable, 1000L);
                    }else if(errorcount<20){
                        do {
                            fakeval = fakeval + Random.nextInt(10) - 5;
                        }while(!(fakeval>55 && fakeval<85));
                        callBack.onInstaVal(fakeval,0);
                        handler.removeCallbacksAndMessages(null);
                        handler.postDelayed(runnable, 1000L);
                    }else{
                        callBack.onStableVal(fakeval,0);
                        callBack.onStop();
                        handler.removeCallbacksAndMessages(null);
                    }
                    errorcount++;
                }
            };
            runnable.run();
            return true;
        }
        OpticalSensorManager.getInstance().start(context, sp.getString("settingHeartSensor", "1").equals("1") ? MeasureType.Measure_HeartRate : sp.getString("settingHeartSensor", "1").equals("2") ? MeasureType.Measure_HeartRate_HSC_NORMAL : MeasureType.Measure_HeartRate_Compatibility, new HealthMeasureListener() {
            @Override
            public void onError(int i) {
                if (i > 0) {
                    callBack.onError();
                    errorcount++;
                    Log.d(TAG, "on sensor error" + errorcount);
                    if (errorcount > 5) {
                        Log.d(TAG, "watch is not worn, give up.");
                        val1 = 0;
                        OpticalSensorManager.getInstance().stop();
                        callBack.onGiveUp();
                    }
                }else{
                    callBack.onWait();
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
                    List l = Arrays.asList(buffer);
                    callBack.onInstaVal(i,j);
                    if ((buffer[10] != 0) && ((Arrays.stream(buffer).max().getAsInt()-Arrays.stream(buffer).min().getAsInt())<5)) {
                        int stableval = (buffer[0] + buffer[1] + buffer[2]) / 3;
                        Log.d(TAG, "stable value:" + stableval);
                        callBack.onStableVal(stableval,j);
                        OpticalSensorManager.getInstance().stop();
                    }
                }else{
                    if(sp.getString("settingHeartSensor", "1").equals("1")){
                        return;
                    }
                    errorcount++;
                    Log.d(TAG, "on compatibility sensor error" + errorcount);
                    if (errorcount > 30) {
                        Log.d(TAG, "watch is not worn, give up.");
                        OpticalSensorManager.getInstance().stop();
                        callBack.onGiveUp();
                    }
                }
            }

            @Override
            public void onstart() {

            }

            @Override
            public void onstop() {
                callBack.onStop();
            }
        });

        return true;
    }

    public static boolean bloodoxygen(Context context, heartCallBack callBack) {
        if(!checkOxygen(context)){
            Log.e(TAG, "bloodoxygen check failed" );
            return false;
        }

        errorcount = 0;
        for (int j = 0; j <= 10; j++) {
            buffer[j] = 0;
        }
        if(sp.getString("settingHeartSensor", "1").equals("4")){
            fakeval=95;
            Random Random = new Random(steps());
            handler2 = new Handler();
            runnable2 = new Runnable(){
                @Override
                public void run() {
                    if(errorcount<10){
                        callBack.onWait();
                        handler2.removeCallbacksAndMessages(null);
                        handler2.postDelayed(runnable2, 1000L);
                    }else if(errorcount<20){
                        do {
                            fakeval = fakeval + Random.nextInt(5) - 2;
                        }while(!(fakeval>85 && fakeval<100));
                        callBack.onInstaVal(fakeval,0);
                        handler2.removeCallbacksAndMessages(null);
                        handler2.postDelayed(runnable2, 1000L);
                    }else{
                        callBack.onStableVal(fakeval,0);
                        callBack.onStop();
                        handler2.removeCallbacksAndMessages(null);
                    }
                    errorcount++;
                }
            };
            runnable2.run();
            return true;
        }
        OpticalSensorManager.getInstance().start(context, sp.getString("settingHeartSensor", "1").equals("1") ? MeasureType.Measure_BloodOxygen :  MeasureType.Measure_BloodOxygen_HSC_NORMAL, new HealthMeasureListener() {
            @Override
            public void onError(int i) {
                if (i > 0) {
                    callBack.onError();
                    errorcount++;
                    Log.d(TAG, "on sensor error" + errorcount);
                    if (errorcount > 5) {
                        Log.d(TAG, "watch is not worn, give up.");
                        val1 = 0;
                        OpticalSensorManager.getInstance().stop();
                        callBack.onGiveUp();
                    }
                }else{
                    callBack.onWait();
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
                    List l = Arrays.asList(buffer);
                    callBack.onInstaVal(i,j);
                    if ((buffer[10] != 0) && ((Arrays.stream(buffer).max().getAsInt()-Arrays.stream(buffer).min().getAsInt())<5)) {
                        int stableval = (buffer[0] + buffer[1] + buffer[2]) / 3;
                        Log.d(TAG, "stable value:" + stableval);
                        callBack.onStableVal(stableval,j);
                        OpticalSensorManager.getInstance().stop();
                    }
                }else{
                    if(sp.getString("settingHeartSensor", "1").equals("1")){
                        return;
                    }
                    errorcount++;
                    Log.d(TAG, "on compatibility sensor error" + errorcount);
                    if (errorcount > 50) {
                        Log.d(TAG, "watch is not worn, give up.");
                        OpticalSensorManager.getInstance().stop();
                        callBack.onGiveUp();
                    }
                }
            }

            @Override
            public void onstart() {

            }

            @Override
            public void onstop() {
                callBack.onStop();
            }
        });

        return true;
    }

    public static boolean bloodpressure(Context context, heartCallBack callBack) {
        if(!checkPressure(context)){
            return false;
        }

        errorcount = 0;
        for (int j = 0; j <= 10; j++) {
            buffer[j] = 0;
        }
        if(sp.getString("settingHeartSensor", "1").equals("4")){
            handler = new Handler();
            runnable = new Runnable(){
                @Override
                public void run() {
                    if(errorcount<10){
                        callBack.onWait();
                        handler.removeCallbacksAndMessages(null);
                        handler.postDelayed(runnable, 1000L);
                    }else{
                        callBack.onStableVal(113,75);
                        callBack.onStop();
                        handler.removeCallbacksAndMessages(null);
                    }
                    errorcount++;
                }
            };
            runnable.run();
            return true;
        }
        OpticalSensorManager.getInstance().start(context, MeasureType.Measure_BloodPressure, new HealthMeasureListener() {
            @Override
            public void onError(int i) {
                if (i > 0) {
                    callBack.onError();
                    errorcount++;
                    Log.d(TAG, "on sensor error" + errorcount);
                    if (errorcount > 5) {
                        Log.d(TAG, "watch is not worn, give up.");
                        val1 = 0;
                        OpticalSensorManager.getInstance().stop();
                        callBack.onGiveUp();
                    }
                }else{
                    callBack.onWait();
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
                    List l = Arrays.asList(buffer);
                    callBack.onInstaVal(i,j);
                    if ((buffer[10] != 0) && ((Arrays.stream(buffer).max().getAsInt()-Arrays.stream(buffer).min().getAsInt())<5)) {
                        int stableval = (buffer[0] + buffer[1] + buffer[2]) / 3;
                        Log.d(TAG, "stable value:" + stableval);
                        callBack.onStableVal(stableval,j);
                        OpticalSensorManager.getInstance().stop();
                    }
                }
            }

            @Override
            public void onstart() {

            }

            @Override
            public void onstop() {
                callBack.onStop();
            }
        });

        return true;
    }

    public static void stop() {
        if(sp.getString("settingHeartSensor", "1").equals("4")){
            handler.removeCallbacksAndMessages(null);
            return;
        }
        OpticalSensorManager.getInstance().stop();
    }

    public static void checkAutoConfig(Context context){
        if (sp == null) {
            sp = PreferenceManager.getDefaultSharedPreferences(context);
        }
        if(sp.getBoolean("appOpened", false)){
            return;
        }else{
            AlertDialog.Builder builder = new AlertDialog.Builder(context);
            builder.setTitle(context.getString(R.string.auto_config_dialog_title))
                    .setMessage(context.getString(R.string.auto_config_dialog_content))
                    .setCancelable(true)
                    .setPositiveButton(context.getString(R.string.auto_config_dialog_yes), new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            Intent intent = new Intent(context, AutoConfigActivity.class);
                            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                            context.startActivity(intent);
                            sp.edit().putBoolean("appOpened", true).apply();
                        }
                    }).setNegativeButton(context.getString(R.string.auto_config_dialog_no), new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            sp.edit().putBoolean("appOpened", true).apply();
                        }
                    }).show();

        }
    }

    private static int initCheckStep(Context context) {

        switch (sp.getString("settingStepSensor", "1")) {

            case "1":   //smartcc pedometer
                return PEDOMETERALG.enable();
            case "2":   //hsystemassist
                return hscstep.init(context) ? 1 : 0;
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
            case "4":
                if (sensorManager == null){
                    sensorManager = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
                }
                stepcounter = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
                if (stepcounter == null) {
                    return 0;
                }
                if(!PedometerService.isRunning) {
                    context.startService(new Intent(context, PedometerService.class));
                }
                return 1;
            default:
                return 0;
        }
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
                /*
                if(sensor != null){
                    String str = SystemProperties.get("heartraue.model.name", "");
                    return str.equals("NORMAL");
                }else{
                    return false;
                }

                 */
                return sensor != null;
            case "3":
                if (sensorManager == null){
                    sensorManager = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
                }
                sensor = sensorManager.getDefaultSensor(Sensor.TYPE_HEART_RATE);
                return sensor != null;
            case "4":
                return true;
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
                /*
                if(sensor != null){
                    String str = SystemProperties.get("heartraue.model.name", "");
                    return str.equals("NORMAL");
                }else{
                    return false;
                }

                 */
                if(sensor != null){
                    boolean can = false;
                    SystemProperties.setWroot("persist.sys.heartrate_test_mode", "2");
                    try {
                        SystemProperties.set("persist.sys.heartrate_test_mode", "2");
                    }catch (Exception e){

                    }
                    if(SystemProperties.get("persist.sys.heartrate_test_mode", "").equals("2")){
                        can = true;
                    }
                    SystemProperties.setWroot("persist.sys.heartrate_test_mode", "1");
                    try {
                        SystemProperties.set("persist.sys.heartrate_test_mode", "1");
                    }catch (Exception e){

                    }
                    return can;
                }else{
                    return false;
                }
            case "3":
                return false;
            case "4":
                return true;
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
            case "4":
                return true;
            default:
                return false;
        }
    }

    private static void stepFailed(Context context) {
        Toast.makeText(context, context.getText(R.string.step_sensor_failed), Toast.LENGTH_SHORT).show();
    }

    private static void heartFailed(Context context) {
        Toast.makeText(context, context.getText(R.string.heart_sensor_failed), Toast.LENGTH_SHORT).show();
    }





}