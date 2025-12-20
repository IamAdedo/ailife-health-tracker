package com.ailife.betterhealth;

import static android.content.ContentValues.TAG;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.hardware.Sensor;
import android.hardware.SensorManager;
import android.util.Log;
import android.widget.Toast;
import android.os.Handler;

import androidx.preference.PreferenceManager;

import com.ailife.betterhealth.stepSensors.StepSensor;
import com.ailife.betterhealth.stepSensors.StepSensorAndroid;
import com.ailife.betterhealth.stepSensors.StepSensorEmulated;
import com.ailife.betterhealth.stepSensors.StepSensorHSystemAssist;
import com.ailife.betterhealth.stepSensors.StepSensorJxstep;
import com.ailife.betterhealth.stepSensors.StepSensorOldHsc;
import com.ailife.betterhealth.stepSensors.StepSensorSmartCC;

import java.util.Arrays;
import java.util.List;
import java.util.Random;

public class HWlayer {

    public static final String SMARTCC = "1";
    public static final String HSYSTEMASSIST = "2";
    public static final String SENSOR19 = "3";
    public static final String FAKESTEP = "4";
    public static final String HSCOLDAPI = "5";
    public static final String JXSTEP = "6";

    public static final String SENSOR65599 = "1";
    public static final String SENSOR21HSC = "2";
    public static final String SENSOR21 = "3";
    public static final String FAKEHEART = "4";

    static SharedPreferences sp = null;
    static SensorManager sensorManager = null;
    static Sensor stepcounter = null;
    static int steps;
    static boolean busy = false;

    static int errorcount;
    static int val1;
    static int val2;
    static int[] buffer = { 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0 };
    static heartCallBack gCallBack;

    static Handler handler;
    static Handler handler2;
    static Runnable runnable;
    static Runnable runnable2;
    static int fakeval;

    private static HWlayer instance;
    private Context context;

    private HWlayer(Context context) {
        this.context = context;
        init();
    }

    public static synchronized HWlayer getInstance(Context context) {
        if (instance == null) {
            instance = new HWlayer(context.getApplicationContext());
        }
        return instance;
    }

    StepSensor stepSensor = new StepSensor();

    private void init() {
        if (sp == null) {
            sp = PreferenceManager.getDefaultSharedPreferences(context);
        }
        switch (sp.getString("settingStepSensor", HSYSTEMASSIST)) {
            case SMARTCC: // smartcc pedometer
                stepSensor = new StepSensorSmartCC();
                break;
            case HSYSTEMASSIST: // hsystemassist
                stepSensor = new StepSensorHSystemAssist();
                break;
            case HSCOLDAPI: // hsc native lib
                stepSensor = new StepSensorOldHsc();
                break;
            case SENSOR19:
                stepSensor = new StepSensorAndroid();
                break;
            case FAKESTEP:
                stepSensor = new StepSensorEmulated();
                break;
            case JXSTEP: // jxstep sysfs
                stepSensor = new StepSensorJxstep();
                break;
        }
        if (!stepSensor.init(context)) {
            stepFailed(context);
        }
        if (!checkHeart(context)) {
            heartFailed(context);
        }
    }

    public int steps() {
        return stepSensor.getStep(context);
    }

    public void resetSteps() {
        stepSensor.reset(context);
    }

    public static boolean heartrate(Context context, heartCallBack callBack) {
        if (sp == null) {
            sp = PreferenceManager.getDefaultSharedPreferences(context);
        }
        if (!checkHeart(context)) {
            Log.e(TAG, "heartrate check failed");
            return false;
        }

        errorcount = 0;
        for (int j = 0; j <= 10; j++) {
            buffer[j] = 0;
        }
        busy = true;
        if (sp.getString("settingHeartSensor", SENSOR65599).equals(FAKEHEART)) {
            gCallBack = callBack;
            fakeval = 65;
            Random Random = new Random(System.currentTimeMillis());
            Log.d("FakeSensor", "start heart rate");
            handler = new Handler();
            runnable = new Runnable() {
                @Override
                public void run() {
                    handler.removeCallbacksAndMessages(null);
                    if (errorcount < 10) {
                        callBack.onWait();
                        handler.postDelayed(runnable, 1000L);
                        Log.d("FakeSensor", "waiting");
                    } else if (errorcount < 20) {
                        do {
                            fakeval = fakeval + Random.nextInt(10) - 5;
                        } while (!(fakeval > 55 && fakeval < 85));
                        callBack.onInstaVal(fakeval, 0);
                        handler.postDelayed(runnable, 1000L);
                        Log.d("FakeSensor", "measuring: " + fakeval);
                    } else {
                        callBack.onStableVal(fakeval, 0);
                        callBack.onStop();
                        gCallBack = null;
                        busy = false;
                        Log.d("FakeSensor", "result: " + fakeval);
                    }
                    errorcount++;
                }
            };
            runnable.run();
            return true;
        }
        OpticalSensorManager.getInstance().start(context,
                sp.getString("settingHeartSensor", SENSOR65599).equals(SENSOR65599) ? MeasureType.Measure_HeartRate
                        : sp.getString("settingHeartSensor", SENSOR65599).equals(SENSOR21HSC)
                                ? MeasureType.Measure_HeartRate_HSC_NORMAL
                                : MeasureType.Measure_HeartRate_Compatibility,
                new HealthMeasureListener() {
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
                        } else {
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
                            callBack.onInstaVal(i, j);
                            if ((buffer[10] != 0) && ((Arrays.stream(buffer).max().getAsInt()
                                    - Arrays.stream(buffer).min().getAsInt()) < 5)) {
                                int stableval = (buffer[0] + buffer[1] + buffer[2]) / 3;
                                Log.d(TAG, "stable value:" + stableval);
                                callBack.onStableVal(stableval, j);
                                OpticalSensorManager.getInstance().stop();
                            }
                        } else {
                            if (sp.getString("settingHeartSensor", SENSOR65599).equals(SENSOR65599)) {
                                return;
                            }
                            errorcount++;
                            Log.d(TAG, "on compatibility sensor error" + errorcount);
                            if (errorcount > 20) {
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
                        busy = false;
                    }
                });

        return true;
    }

    public static boolean bloodoxygen(Context context, heartCallBack callBack) {
        if (sp == null) {
            sp = PreferenceManager.getDefaultSharedPreferences(context);
        }
        if (!checkOxygen(context)) {
            Log.e(TAG, "bloodoxygen check failed");
            return false;
        }

        errorcount = 0;
        for (int j = 0; j <= 10; j++) {
            buffer[j] = 0;
        }
        busy = true;
        if (sp.getString("settingHeartSensor", SENSOR65599).equals(FAKEHEART)) {
            gCallBack = callBack;
            fakeval = 95;
            Log.d("FakeSensor", "starting blood oxygen");
            Random Random = new Random(System.currentTimeMillis());
            handler2 = new Handler();
            runnable2 = new Runnable() {
                @Override
                public void run() {
                    if (errorcount < 10) {
                        callBack.onWait();
                        handler2.removeCallbacksAndMessages(null);
                        handler2.postDelayed(runnable2, 1000L);
                        Log.d("FakeSensor", "waiting");
                    } else if (errorcount < 20) {
                        do {
                            fakeval = fakeval + Random.nextInt(5) - 2;
                        } while (!(fakeval > 85 && fakeval < 100));
                        callBack.onInstaVal(fakeval, 0);
                        handler2.removeCallbacksAndMessages(null);
                        handler2.postDelayed(runnable2, 1000L);
                        Log.d("FakeSensor", "measuring: " + fakeval);
                    } else {
                        callBack.onStableVal(fakeval, 0);
                        callBack.onStop();
                        handler2.removeCallbacksAndMessages(null);
                        gCallBack = null;
                        busy = false;
                        Log.d("FakeSensor", "result: " + fakeval);
                    }
                    errorcount++;
                }
            };
            runnable2.run();
            return true;
        }
        OpticalSensorManager.getInstance().start(context,
                sp.getString("settingHeartSensor", SENSOR65599).equals(SENSOR65599) ? MeasureType.Measure_BloodOxygen
                        : MeasureType.Measure_BloodOxygen_HSC_NORMAL,
                new HealthMeasureListener() {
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
                        } else {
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
                            callBack.onInstaVal(i, j);
                            if ((buffer[10] != 0) && ((Arrays.stream(buffer).max().getAsInt()
                                    - Arrays.stream(buffer).min().getAsInt()) < 5)) {
                                int stableval = (buffer[0] + buffer[1] + buffer[2]) / 3;
                                Log.d(TAG, "stable value:" + stableval);
                                callBack.onStableVal(stableval, j);
                                OpticalSensorManager.getInstance().stop();
                            }
                        } else {
                            if (sp.getString("settingHeartSensor", SENSOR65599).equals(SENSOR65599)) {
                                return;
                            }
                            errorcount++;
                            Log.d(TAG, "on compatibility sensor error" + errorcount);
                            if (errorcount > 20) {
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
                        busy = false;
                    }
                });

        return true;
    }

    public static boolean bloodpressure(Context context, heartCallBack callBack) {
        if (sp == null) {
            sp = PreferenceManager.getDefaultSharedPreferences(context);
        }
        if (!checkPressure(context)) {
            return false;
        }

        errorcount = 0;
        for (int j = 0; j <= 10; j++) {
            buffer[j] = 0;
        }
        busy = true;
        if (sp.getString("settingHeartSensor", SENSOR65599).equals(FAKEHEART)) {
            gCallBack = callBack;
            Log.d("FakeSensor", "starting blood pressure");
            handler = new Handler();
            runnable = new Runnable() {
                @Override
                public void run() {
                    if (errorcount < 10) {
                        callBack.onWait();
                        handler.removeCallbacksAndMessages(null);
                        handler.postDelayed(runnable, 1000L);
                        Log.d("FakeSensor", "waiting");
                    } else {
                        callBack.onStableVal(113, 75);
                        callBack.onStop();
                        handler.removeCallbacksAndMessages(null);
                        gCallBack = null;
                        busy = false;
                        Log.d("FakeSensor", "result: " + fakeval);
                    }
                    errorcount++;
                }
            };
            runnable.run();
            return true;
        }
        OpticalSensorManager.getInstance().start(context, MeasureType.Measure_BloodPressure,
                new HealthMeasureListener() {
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
                        } else {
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
                            callBack.onInstaVal(i, j);
                            if ((buffer[10] != 0) && ((Arrays.stream(buffer).max().getAsInt()
                                    - Arrays.stream(buffer).min().getAsInt()) < 5)) {
                                int stableval = (buffer[0] + buffer[1] + buffer[2]) / 3;
                                Log.d(TAG, "stable value:" + stableval);
                                callBack.onStableVal(stableval, j);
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
                        busy = false;
                    }
                });

        return true;
    }

    public static void stop(Context context) {
        if (sp == null) {
            sp = PreferenceManager.getDefaultSharedPreferences(context);
        }
        if (sp.getString("settingHeartSensor", SENSOR65599).equals(FAKEHEART)) {
            if (handler != null) {
                handler.removeCallbacksAndMessages(null);
                if (gCallBack != null) {
                    gCallBack.onStop();
                    gCallBack = null;
                }
            }
            busy = false;
            return;
        }
        OpticalSensorManager.getInstance().stop();
        busy = false;
    }

    public static boolean isBusy() {
        return busy;
    }

    public static void checkAutoConfig(Context context) {
        if (sp == null) {
            sp = PreferenceManager.getDefaultSharedPreferences(context);
        }
        if (sp.getBoolean("appOpened", false)) {
            if (!sp.getBoolean("crashViewed", false) && sp.getBoolean("willCrash", false)) {
                sp.edit().putBoolean("crashViewed", true).apply();
                AlertDialog.Builder builder = new AlertDialog.Builder(context);
                builder.setTitle(context.getString(R.string.auto_config_dialog_title))
                        .setMessage(context.getString(R.string.auto_config_dialog_crash))
                        .setCancelable(true)
                        .setPositiveButton(context.getString(R.string.auto_config_dialog_yes),
                                new DialogInterface.OnClickListener() {
                                    @Override
                                    public void onClick(DialogInterface dialog, int which) {
                                        Intent intent = new Intent(context, AutoConfigActivity.class);
                                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                                        context.startActivity(intent);
                                    }
                                })
                        .setNegativeButton(context.getString(R.string.auto_config_dialog_no),
                                new DialogInterface.OnClickListener() {
                                    @Override
                                    public void onClick(DialogInterface dialog, int which) {
                                    }
                                })
                        .show();
            }
            return;
        } else {
            AlertDialog.Builder builder = new AlertDialog.Builder(context);
            builder.setTitle(context.getString(R.string.auto_config_dialog_title))
                    .setMessage(context.getString(R.string.auto_config_dialog_content))
                    .setCancelable(true)
                    .setPositiveButton(context.getString(R.string.auto_config_dialog_yes),
                            new DialogInterface.OnClickListener() {
                                @Override
                                public void onClick(DialogInterface dialog, int which) {
                                    Intent intent = new Intent(context, AutoConfigActivity.class);
                                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                                    context.startActivity(intent);
                                    sp.edit().putBoolean("appOpened", true).apply();
                                }
                            })
                    .setNegativeButton(context.getString(R.string.auto_config_dialog_no),
                            new DialogInterface.OnClickListener() {
                                @Override
                                public void onClick(DialogInterface dialog, int which) {
                                    sp.edit().putBoolean("appOpened", true).apply();
                                }
                            })
                    .show();

        }
    }

    private static boolean checkHeart(Context context) {
        Sensor sensor = null;
        switch (sp.getString("settingHeartSensor", SENSOR65599)) {
            case SENSOR65599:
                if (sensorManager == null) {
                    sensorManager = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
                }
                sensor = sensorManager.getDefaultSensor(65599);
                return sensor != null;
            case SENSOR21HSC:
                if (sensorManager == null) {
                    sensorManager = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
                }
                sensor = sensorManager.getDefaultSensor(Sensor.TYPE_HEART_RATE);
                /*
                 * if(sensor != null){
                 * String str = SystemProperties.get("heartraue.model.name", "");
                 * return str.equals("NORMAL");
                 * }else{
                 * return false;
                 * }
                 * 
                 */
                return sensor != null;
            case SENSOR21:
                if (sensorManager == null) {
                    sensorManager = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
                }
                sensor = sensorManager.getDefaultSensor(Sensor.TYPE_HEART_RATE);
                return sensor != null;
            case FAKEHEART:
                return true;
            default:
                return false;
        }
    }

    private static boolean checkOxygen(Context context) {
        Sensor sensor = null;
        switch (sp.getString("settingHeartSensor", SENSOR65599)) {
            case SENSOR65599:
                if (sensorManager == null) {
                    sensorManager = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
                }
                sensor = sensorManager.getDefaultSensor(65596);
                return sensor != null;
            case SENSOR21HSC:
                if (sensorManager == null) {
                    sensorManager = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
                }
                sensor = sensorManager.getDefaultSensor(Sensor.TYPE_HEART_RATE);
                /*
                 * if(sensor != null){
                 * String str = SystemProperties.get("heartraue.model.name", "");
                 * return str.equals("NORMAL");
                 * }else{
                 * return false;
                 * }
                 * 
                 */
                if (sensor != null) {
                    boolean can = false;
                    SystemProperties.setWroot("persist.sys.heartrate_test_mode", "2");
                    try {
                        SystemProperties.set("persist.sys.heartrate_test_mode", "2");
                    } catch (Exception e) {

                    }
                    if (SystemProperties.get("persist.sys.heartrate_test_mode", "").equals("2")) {
                        can = true;
                    }
                    SystemProperties.setWroot("persist.sys.heartrate_test_mode", "1");
                    try {
                        SystemProperties.set("persist.sys.heartrate_test_mode", "1");
                    } catch (Exception e) {

                    }
                    return can;
                } else {
                    return false;
                }
            case SENSOR21:
                return false;
            case FAKEHEART:
                return true;
            default:
                return false;
        }
    }

    private static boolean checkPressure(Context context) {
        Sensor sensor = null;
        switch (sp.getString("settingHeartSensor", SENSOR65599)) {
            case SENSOR65599:
                if (sensorManager == null) {
                    sensorManager = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
                }
                sensor = sensorManager.getDefaultSensor(65598);
                return sensor != null;
            case SENSOR21HSC:
                return false;
            case SENSOR21:
                return false;
            case FAKEHEART:
                return true;
            default:
                return false;
        }
    }

    private static void stepFailed(Context context) {
        new Handler(android.os.Looper.getMainLooper()).post(() -> {
            Toast.makeText(context, context.getText(R.string.step_sensor_failed), Toast.LENGTH_SHORT).show();
        });
    }

    private static void heartFailed(Context context) {
        new Handler(android.os.Looper.getMainLooper()).post(() -> {
            Toast.makeText(context, context.getText(R.string.heart_sensor_failed), Toast.LENGTH_SHORT).show();
        });
    }

}