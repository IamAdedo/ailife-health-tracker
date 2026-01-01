package com.ailife.betterhealth.healthSensors;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.ailife.betterhealth.SysFsUtil;
import com.ailife.betterhealth.heartCallBack;

import java.util.Arrays;

public class HealthSensorZyApp extends BaseHealthSensor implements SensorEventListener {
    private static final String TAG = "HealthSensorZyApp";
    private static final String PATH_HR = "/sys/heartrate/heartrate";
    private static final String PATH_O2 = "/sys/heartrate/spo2";
    private static final int SENSOR_TYPE_OFF_BODY = 34;

    private Handler handler;
    private Runnable runnable;
    private heartCallBack currentCallBack;
    private int currentMeasureType = 0; // 1: HR, 2: Oxygen
    private SensorManager sensorManager;
    private Sensor offBodySensor;
    private boolean isOnBody = true;

    @Override
    public boolean measureHeartRate(Context context, heartCallBack callBack) {
        return startMeasurement(context, 1, callBack);
    }

    @Override
    public boolean measureBloodOxygen(Context context, heartCallBack callBack) {
        return startMeasurement(context, 2, callBack);
    }

    @Override
    public boolean measureBloodPressure(Context context, heartCallBack callBack) {
        // Not implemented in the provided ZYApp samples
        return false;
    }

    private boolean startMeasurement(Context context, int measureType, heartCallBack callBack) {
        stop();
        Log.d(TAG, "Starting measurement type: " + measureType);

        this.currentCallBack = callBack;
        this.currentMeasureType = measureType;
        this.busy = true;
        resetBuffer();
        acquireWakeLock(context);

        // Enable sensor via sysfs
        String path = (measureType == 1) ? PATH_HR : PATH_O2;
        if (!SysFsUtil.writeFile(context, path, "1")) {
            Log.e(TAG, "Failed to enable sensor at " + path);
            // Don't return false yet, some devices might not need this explicitly or it
            // might fail but still work
        }

        // Initialize off-body sensor
        sensorManager = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
        offBodySensor = sensorManager.getDefaultSensor(SENSOR_TYPE_OFF_BODY);
        if (offBodySensor != null) {
            sensorManager.registerListener(this, offBodySensor, SensorManager.SENSOR_DELAY_NORMAL);
        } else {
            Log.w(TAG, "Off-body sensor (type 34) not found");
        }

        handler = new Handler(Looper.getMainLooper());
        runnable = new Runnable() {
            @Override
            public void run() {
                if (!busy)
                    return;

                if (!isOnBody) {
                    currentCallBack.onError(); // Or a custom "Not Wearing" state if supported
                    handler.postDelayed(this, 1000L);
                    return;
                }

                int val = readInt(context, (currentMeasureType == 1) ? PATH_HR : PATH_O2);

                if (val > 0) {
                    if (calculateStableValue(val, currentCallBack)) {
                        stop();
                    }
                } else {
                    currentCallBack.onWait();
                }

                handler.postDelayed(this, 1000L);
            }
        };
        handler.post(runnable);
        return true;
    }

    private int readInt(Context context, String path) {
        String result = SysFsUtil.readFile(context, path);
        if (result != null && !result.isEmpty()) {
            try {
                return Integer.parseInt(result.trim());
            } catch (NumberFormatException e) {
                Log.e(TAG, "Failed to parse value from " + path + ": " + result);
            }
        }
        return 0;
    }

    @Override
    public void stop() {
        Log.d(TAG, "Stopping measurement");
        if (handler != null && runnable != null) {
            handler.removeCallbacks(runnable);
        }

        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
        }

        // Disable sensor via sysfs
        if (context != null) {
            String path = (currentMeasureType == 1) ? PATH_HR : PATH_O2;
            if (currentMeasureType != 0) {
                SysFsUtil.writeFile(context, path, "0");
            }
        }

        if (currentCallBack != null) {
            heartCallBack temp = currentCallBack;
            currentCallBack = null;
            temp.onStop();
        }
        releaseWakeLock();
        handler = null;
        runnable = null;
        currentCallBack = null;
        busy = false;
        currentMeasureType = 0;
        isOnBody = true;
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() == SENSOR_TYPE_OFF_BODY) {
            Log.d(TAG, "OffBody event values=" + Arrays.toString(event.values));
            // Based on ZYApp sample: values[0] == 0 means on-body
            isOnBody = (event.values != null && event.values.length > 0 && (int) event.values[0] == 0);
            Log.d(TAG, "Is On Body: " + isOnBody);
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }

    @Override
    public boolean isHeartRateAvailable(Context context) {
        return new java.io.File(PATH_HR).exists();
    }

    @Override
    public boolean isBloodOxygenAvailable(Context context) {
        return new java.io.File(PATH_O2).exists();
    }

    @Override
    public boolean isBloodPressureAvailable(Context context) {
        return false;
    }
}
