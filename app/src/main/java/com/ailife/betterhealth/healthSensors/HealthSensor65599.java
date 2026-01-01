package com.ailife.betterhealth.healthSensors;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.util.Log;
import com.ailife.betterhealth.heartCallBack;
import java.util.Arrays;

public class HealthSensor65599 extends BaseHealthSensor {
    private static final String TAG = "HealthSensor65599_65596";
    private SensorManager sensorManager;
    private Sensor mSensor;
    private heartCallBack currentCallBack;
    private int currentMeasureType = 0; // 1: HR, 2: Oxygen, 3: Pressure

    private final SensorEventListener mDataListener = new SensorEventListener() {
        @Override
        public void onAccuracyChanged(Sensor sensor, int accuracy) {
        }

        @Override
        public void onSensorChanged(SensorEvent event) {
            if (event == null || event.values == null || event.values.length <= 0 || currentCallBack == null) {
                return;
            }

            int worn = (int) event.values[0];
            if (worn == 0) {
                currentCallBack.onError();
                errorcount++;
                if (errorcount > 5) {
                    Log.d(TAG, "Watch not worn, stopping");
                    currentCallBack.onGiveUp();
                    stop();
                }
                return;
            }

            errorcount = 0;

            float val1 = 0;
            float val2 = 0;

            switch (currentMeasureType) {
                case 1: // Heart Rate
                    val1 = event.values[1];
                    break;
                case 2: // Blood Oxygen
                    val1 = event.values[2];
                    break;
                case 3: // Blood Pressure
                    val1 = event.values[3];
                    val2 = event.values[4];
                    break;
            }

            if (val1 > 0) {
                if (currentMeasureType == 3) {
                    // Blood Pressure doesn't seem to use the same buffering logic in HWlayer
                    currentCallBack.onInstaVal((int) val1, (int) val2);
                    // For now, follow HWlayer's logic for BP stable value
                    if (calculateStableValueBP((int) val1, (int) val2, currentCallBack)) {
                        stop();
                    }
                } else {
                    if (calculateStableValue((int) val1, currentCallBack)) {
                        stop();
                    }
                }
            } else {
                currentCallBack.onWait();
            }
        }
    };

    private boolean calculateStableValueBP(int v1, int v2, heartCallBack callBack) {
        for (int x = 10; x > 0; x--) {
            buffer[x] = buffer[x - 1];
        }
        buffer[0] = v1;

        if (context != null) {
            android.content.SharedPreferences sp = androidx.preference.PreferenceManager
                    .getDefaultSharedPreferences(context);
            String stopCondition = sp.getString("settingSensorStopCondition", "stable");
            int timeout = sp.getInt("settingSensorTimeout", 20);

            if (stopCondition.equals("timeout")) {
                if (System.currentTimeMillis() - startTime > timeout * 1000L) {
                    callBack.onStableVal(v1, v2);
                    return true;
                }
                return false;
            }
        }

        if (buffer[10] != 0 && (Arrays.stream(buffer).max().getAsInt() - Arrays.stream(buffer).min().getAsInt() < 5)) {
            callBack.onStableVal(v1, v2);
            return true;
        }
        return false;
    }

    @Override
    public boolean measureHeartRate(Context context, heartCallBack callBack) {
        return startMeasurement(context, 65599, 1, callBack);
    }

    @Override
    public boolean measureBloodOxygen(Context context, heartCallBack callBack) {
        return startMeasurement(context, 65596, 2, callBack);
    }

    @Override
    public boolean measureBloodPressure(Context context, heartCallBack callBack) {
        return startMeasurement(context, 65598, 3, callBack);
    }

    private boolean startMeasurement(Context context, int sensorType, int measureType, heartCallBack callBack) {
        stop();
        Log.d(TAG, "Starting measurement type: " + measureType);
        this.sensorManager = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
        this.mSensor = sensorManager.getDefaultSensor(sensorType);
        if (mSensor == null) {
            Log.e(TAG, "Sensor " + sensorType + " not found");
            return false;
        }
        this.currentCallBack = callBack;
        this.currentMeasureType = measureType;
        this.busy = true;
        resetBuffer();
        acquireWakeLock(context);
        sensorManager.registerListener(mDataListener, mSensor, SensorManager.SENSOR_DELAY_FASTEST);
        return true;
    }

    @Override
    public void stop() {
        if (sensorManager != null) {
            sensorManager.unregisterListener(mDataListener);
        }
        if (currentCallBack != null) {
            heartCallBack temp = currentCallBack;
            currentCallBack = null;
            temp.onStop();
        }
        releaseWakeLock();
        sensorManager = null;
        mSensor = null;
        currentCallBack = null;
        busy = false;
        currentMeasureType = 0;
    }

    @Override
    public boolean isHeartRateAvailable(Context context) {
        return ((SensorManager) context.getSystemService(Context.SENSOR_SERVICE)).getDefaultSensor(65599) != null;
    }

    @Override
    public boolean isBloodOxygenAvailable(Context context) {
        return ((SensorManager) context.getSystemService(Context.SENSOR_SERVICE)).getDefaultSensor(65596) != null;
    }

    @Override
    public boolean isBloodPressureAvailable(Context context) {
        return ((SensorManager) context.getSystemService(Context.SENSOR_SERVICE)).getDefaultSensor(65598) != null;
    }
}
