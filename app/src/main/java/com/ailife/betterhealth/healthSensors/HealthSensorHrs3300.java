package com.ailife.betterhealth.healthSensors;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.ailife.betterhealth.SysFsUtil;
import com.ailife.betterhealth.heartCallBack;

public class HealthSensorHrs3300 extends BaseHealthSensor {
    private static final String TAG = "HealthSensorHrs3300";
    private static final String PATH_ENABLE = "/sys/class/hrdrv/hrs3300/enable";
    private static final String PATH_HR = "/sys/class/hrdrv/hrs3300/heartrate";
    private static final String PATH_O2 = "/sys/class/hrdrv/hrs3300/spo2h";
    private static final String PATH_BP_UP = "/sys/class/hrdrv/hrs3300/up";
    private static final String PATH_BP_DOWN = "/sys/class/hrdrv/hrs3300/down";

    private Handler handler;
    private Runnable runnable;
    private heartCallBack currentCallBack;
    private int currentMeasureType = 0; // 1: HR, 2: Oxygen, 3: Pressure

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
        return startMeasurement(context, 3, callBack);
    }

    private boolean startMeasurement(Context context, int measureType, heartCallBack callBack) {
        stop();
        Log.d(TAG, "Starting measurement type: " + measureType);

        // Enable sensor
        if (!SysFsUtil.writeFile(context, PATH_ENABLE, "1")) {
            Log.e(TAG, "Failed to enable sensor at " + PATH_ENABLE);
            return false;
        }

        this.currentCallBack = callBack;
        this.currentMeasureType = measureType;
        this.busy = true;
        resetBuffer();
        acquireWakeLock(context);
        startTimeout(callBack);

        handler = new Handler(Looper.getMainLooper());
        runnable = new Runnable() {
            @Override
            public void run() {
                if (!busy)
                    return;

                int val1 = 0;
                int val2 = 0;

                switch (currentMeasureType) {
                    case 1: // Heart Rate
                        val1 = readInt(context, PATH_HR);
                        break;
                    case 2: // Blood Oxygen
                        val1 = readInt(context, PATH_O2);
                        break;
                    case 3: // Blood Pressure
                        val1 = readInt(context, PATH_BP_UP);
                        val2 = readInt(context, PATH_BP_DOWN);
                        break;
                }

                if (val1 > 0) {
                    if (currentMeasureType == 3) {
                        currentCallBack.onInstaVal(val1, val2);
                        if (calculateStableValueBP(val1, val2, currentCallBack)) {
                            stop();
                        }
                    } else {
                        if (calculateStableValue(val1, currentCallBack)) {
                            stop();
                        }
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
                return Integer.parseInt(result);
            } catch (NumberFormatException e) {
                Log.e(TAG, "Failed to parse value from " + path + ": " + result);
            }
        }
        return 0;
    }

    private boolean calculateStableValueBP(int v1, int v2, heartCallBack callBack) {
        // Simple stability check for BP
        for (int x = 10; x > 0; x--) {
            buffer[x] = buffer[x - 1];
        }
        buffer[0] = v1;

        if (isTimeoutMode) {
            return false;
        }

        if (buffer[10] != 0) {
            int max = buffer[0];
            int min = buffer[0];
            for (int val : buffer) {
                if (val > max)
                    max = val;
                if (val < min)
                    min = val;
            }
            if (max - min < 5) {
                callBack.onStableVal(v1, v2);
                return true;
            }
        }
        return false;
    }

    @Override
    public void stop() {
        if (!busy)
            return;
        Log.d(TAG, "Stopping measurement");
        if (handler != null && runnable != null) {
            handler.removeCallbacks(runnable);
        }
        if (context != null) {
            SysFsUtil.writeFile(context, PATH_ENABLE, "0");
        }
        handler = null;
        runnable = null;
        currentMeasureType = 0;

        super.stop();

        if (currentCallBack != null) {
            heartCallBack temp = currentCallBack;
            currentCallBack = null;
            temp.onStop();
        }
    }

    @Override
    public boolean isHeartRateAvailable(Context context) {
        return new java.io.File(PATH_ENABLE).exists();
    }

    @Override
    public boolean isBloodOxygenAvailable(Context context) {
        return isHeartRateAvailable(context);
    }

    @Override
    public boolean isBloodPressureAvailable(Context context) {
        return isHeartRateAvailable(context);
    }
}
