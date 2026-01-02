package com.ailife.betterhealth;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.hardware.Sensor;
import android.hardware.SensorManager;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.Toast;

import androidx.preference.PreferenceManager;

import com.ailife.betterhealth.healthSensors.HealthSensor;
import com.ailife.betterhealth.healthSensors.HealthSensor21;
import com.ailife.betterhealth.healthSensors.HealthSensor21HSC;
import com.ailife.betterhealth.healthSensors.HealthSensor21x31;
import com.ailife.betterhealth.healthSensors.HealthSensor21x43;
import com.ailife.betterhealth.healthSensors.HealthSensor65599;
import com.ailife.betterhealth.healthSensors.HealthSensorFake;
import com.ailife.betterhealth.healthSensors.HealthSensorHscService;
import com.ailife.betterhealth.healthSensors.HealthSensor65599Alt;
import com.ailife.betterhealth.healthSensors.HealthSensorHrs3300;
import com.ailife.betterhealth.healthSensors.HealthSensorZyApp;
import com.ailife.betterhealth.healthSensors.HealthSensorZtAsr;
import com.ailife.betterhealth.healthSensors.HealthSensorBd166x;
import com.ailife.betterhealth.healthSensors.HealthSensorGh3018;
import com.ailife.betterhealth.healthSensors.HealthSensorType5;
import com.ailife.betterhealth.stepSensors.StepSensor;
import com.ailife.betterhealth.stepSensors.StepSensorAndroid;
import com.ailife.betterhealth.stepSensors.StepSensorEmulated;
import com.ailife.betterhealth.stepSensors.StepSensorHSystemAssist;
import com.ailife.betterhealth.stepSensors.StepSensorJxstep;
import com.ailife.betterhealth.stepSensors.StepSensorOldHsc;
import com.ailife.betterhealth.stepSensors.StepSensorSmartCC;

public class HWlayer implements SharedPreferences.OnSharedPreferenceChangeListener {
    private static final String TAG = "HWlayer";

    public static final String SMARTCC = "1";
    public static final String HSYSTEMASSIST = "2";
    public static final String SENSOR19 = "3";
    public static final String FAKESTEP = "4";
    public static final String HSCOLDAPI = "5";
    public static final String JXSTEP = "6";

    public static final String SENSOR65599_65596 = "1";
    public static final String SENSOR21HSC = "2";
    public static final String SENSOR21 = "3";
    public static final String FAKEHEART = "4";
    public static final String SENSOR21_43 = "5";
    public static final String SENSOR21_31 = "6";
    public static final String SENSOR_HSC_SERVICE = "7";
    public static final String SENSOR_TYPE_5 = "8";
    public static final String SENSOR65599_ALT = "9";
    public static final String SENSOR_HRS3300 = "10";
    public static final String SENSOR_ZYAPP = "11";
    public static final String SENSOR_ZT_ASR = "12";
    public static final String SENSOR_BD166X = "13";
    public static final String SENSOR_GH3018 = "14";

    private SharedPreferences sp = null;
    private SensorManager sensorManager = null;
    private Context context;
    private static HWlayer instance;

    private StepSensor stepSensor = new StepSensor();
    private HealthSensor healthSensor = new HealthSensor() {
        @Override
        public boolean measureHeartRate(Context context, heartCallBack callBack) {
            return false;
        }

        @Override
        public boolean measureBloodOxygen(Context context, heartCallBack callBack) {
            return false;
        }

        @Override
        public boolean measureBloodPressure(Context context, heartCallBack callBack) {
            return false;
        }

        @Override
        public void stop() {
        }

        @Override
        public boolean isBusy() {
            return false;
        }

        @Override
        public boolean isHeartRateAvailable(Context context) {
            return false;
        }

        @Override
        public boolean isBloodOxygenAvailable(Context context) {
            return false;
        }

        @Override
        public boolean isBloodPressureAvailable(Context context) {
            return false;
        }
    };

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

    private void init() {
        if (sp == null) {
            sp = PreferenceManager.getDefaultSharedPreferences(context);
        }
        sp.registerOnSharedPreferenceChangeListener(this);
        reloadSettings();
    }

    private void reloadSettings() {
        Log.d(TAG, "Reloading settings...");
        // Initialize Step Sensor
        switch (sp.getString("settingStepSensor", HSYSTEMASSIST)) {
            case SMARTCC:
                stepSensor = new StepSensorSmartCC();
                break;
            case HSYSTEMASSIST:
                stepSensor = new StepSensorHSystemAssist();
                break;
            case HSCOLDAPI:
                stepSensor = new StepSensorOldHsc();
                break;
            case SENSOR19:
                stepSensor = new StepSensorAndroid();
                break;
            case FAKESTEP:
                stepSensor = new StepSensorEmulated();
                break;
            case JXSTEP:
                stepSensor = new StepSensorJxstep();
                break;
        }
        if (!stepSensor.init(context)) {
            stepFailed(context);
        }

        // Initialize Health Sensor
        switch (sp.getString("settingHeartSensor", SENSOR65599_65596)) {
            case SENSOR65599_65596:
                healthSensor = new HealthSensor65599();
                break;
            case SENSOR21HSC:
                healthSensor = new HealthSensor21HSC();
                break;
            case SENSOR21:
                healthSensor = new HealthSensor21();
                break;
            case SENSOR21_43:
                healthSensor = new HealthSensor21x43();
                break;
            case SENSOR21_31:
                healthSensor = new HealthSensor21x31();
                break;
            case FAKEHEART:
                healthSensor = new HealthSensorFake();
                break;
            case SENSOR_HSC_SERVICE:
                healthSensor = new HealthSensorHscService();
                break;
            case SENSOR_TYPE_5:
                healthSensor = new HealthSensorType5();
                break;
            case SENSOR65599_ALT:
                healthSensor = new HealthSensor65599Alt();
                break;
            case SENSOR_HRS3300:
                healthSensor = new HealthSensorHrs3300();
                break;
            case SENSOR_ZYAPP:
                healthSensor = new HealthSensorZyApp();
                break;
            case SENSOR_ZT_ASR:
                healthSensor = new HealthSensorZtAsr();
                break;
            case SENSOR_BD166X:
                healthSensor = new HealthSensorBd166x();
                break;
            case SENSOR_GH3018:
                healthSensor = new HealthSensorGh3018();
                break;
        }

        if (!checkHeart()) {
            heartFailed(context);
        }
    }

    @Override
    public void onSharedPreferenceChanged(SharedPreferences sharedPreferences, String key) {
        if (key.equals("settingStepSensor") || key.equals("settingHeartSensor")) {
            Log.d(TAG, "Sensor setting changed: " + key);
            reloadSettings();
        }
    }

    public int steps() {
        return stepSensor.getStep(context);
    }

    public void resetSteps() {
        stepSensor.reset(context);
    }

    public boolean heartrate(heartCallBack callBack) {
        return healthSensor.measureHeartRate(context, callBack);
    }

    public boolean bloodoxygen(heartCallBack callBack) {
        return healthSensor.measureBloodOxygen(context, callBack);
    }

    public boolean bloodpressure(heartCallBack callBack) {
        return healthSensor.measureBloodPressure(context, callBack);
    }

    public void stop() {
        healthSensor.stop();
    }

    public boolean isBusy() {
        return healthSensor.isBusy();
    }

    public boolean checkHeart() {
        if (sp.getString("settingHeartSensor", SENSOR65599_65596).equals(FAKEHEART))
            return true;
        return healthSensor.isHeartRateAvailable(context);
    }

    public boolean checkOxygen() {
        if (sp.getString("settingHeartSensor", SENSOR65599_65596).equals(FAKEHEART))
            return true;
        return healthSensor.isBloodOxygenAvailable(context);
    }

    public boolean checkPressure() {
        if (sp.getString("settingHeartSensor", SENSOR65599_65596).equals(FAKEHEART))
            return true;
        return healthSensor.isBloodPressureAvailable(context);
    }

    public void showAutoConfigDialog(Context context) {
        if (sp.getBoolean("appOpened", false)) {
            if (!sp.getBoolean("crashViewed", false) && sp.getBoolean("willCrash", false)) {
                sp.edit().putBoolean("crashViewed", true).apply();
                new AlertDialog.Builder(context)
                        .setTitle(R.string.auto_config_dialog_title)
                        .setMessage(R.string.auto_config_dialog_crash)
                        .setCancelable(true)
                        .setPositiveButton(R.string.auto_config_dialog_yes, (dialog, which) -> {
                            Intent intent = new Intent(context, AutoConfigActivity.class);
                            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                            context.startActivity(intent);
                        })
                        .setNegativeButton(R.string.auto_config_dialog_no, null)
                        .show();
            }
        } else {
            new AlertDialog.Builder(context)
                    .setTitle(R.string.auto_config_dialog_title)
                    .setMessage(R.string.auto_config_dialog_content)
                    .setCancelable(true)
                    .setPositiveButton(R.string.auto_config_dialog_yes, (dialog, which) -> {
                        Intent intent = new Intent(context, AutoConfigActivity.class);
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        context.startActivity(intent);
                        sp.edit().putBoolean("appOpened", true).apply();
                    })
                    .setNegativeButton(R.string.auto_config_dialog_no, (dialog, which) -> {
                        sp.edit().putBoolean("appOpened", true).apply();
                    })
                    .show();
        }
    }

    private void stepFailed(Context context) {
        new Handler(Looper.getMainLooper())
                .post(() -> Toast.makeText(context, R.string.step_sensor_failed, Toast.LENGTH_SHORT).show());
    }

    private void heartFailed(Context context) {
        new Handler(Looper.getMainLooper())
                .post(() -> Toast.makeText(context, R.string.heart_sensor_failed, Toast.LENGTH_SHORT).show());
    }
}