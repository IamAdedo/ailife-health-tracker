package com.ailife.betterhealth.healthSensors;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.util.Log;
import com.ailife.betterhealth.heartCallBack;

public class HealthSensorHscService extends BaseHealthSensor {
    private static final String TAG = "HealthSensorHscService";

    private static final String ACTION_IOTSERVICES = "android.hsc.iotservices";
    private static final String HEART_ACTION_START = "com.hsciot.healthy.action.start";
    private static final String BLOOD_ACTION_START = "com.hsciot.blood.action.start";
    private static final String HSC_PACKAGE = "com.hsc.heartrate";

    private static final String ACTION_KEY = "action";
    private static final int ACTION_HEART = 2048;
    private static final int ACTION_BLOOD_OXYGEN = 102343;

    private BroadcastReceiver dataReceiver;
    private heartCallBack currentCallBack;
    private int currentMeasureType = 0; // 1: HR, 2: Oxygen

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
        return false;
    }

    private boolean startMeasurement(Context context, int measureType, heartCallBack callBack) {
        stop();
        this.context = context;
        this.currentCallBack = callBack;
        this.currentMeasureType = measureType;
        this.busy = true;
        resetBuffer();
        acquireWakeLock(context);
        startTimeout(callBack);

        IntentFilter filter = new IntentFilter(ACTION_IOTSERVICES);
        dataReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                if (intent == null || !intent.hasExtra(ACTION_KEY) || currentCallBack == null) {
                    return;
                }

                int action = intent.getIntExtra(ACTION_KEY, -1);
                Log.d(TAG, "Received action: " + action + " for type: " + currentMeasureType);

                if (currentMeasureType == 1 && action == ACTION_HEART) {
                    int hr = intent.getIntExtra("heart", 0);
                    Log.d(TAG, "Heart rate: " + hr);
                    if (hr > 0) {
                        if (calculateStableValue(hr, currentCallBack)) {
                            stop();
                        }
                    } else {
                        currentCallBack.onWait();
                    }
                } else if (currentMeasureType == 2 && action == ACTION_BLOOD_OXYGEN) {
                    int oxygen = intent.getIntExtra("blood", 0);
                    Log.d(TAG, "Blood oxygen: " + oxygen);
                    if (oxygen > 0) {
                        if (calculateStableValue(oxygen, currentCallBack)) {
                            stop();
                        }
                    } else {
                        currentCallBack.onWait();
                    }
                }
            }
        };
        context.registerReceiver(dataReceiver, filter);

        Intent startIntent = new Intent(measureType == 1 ? HEART_ACTION_START : BLOOD_ACTION_START);
        startIntent.setPackage(HSC_PACKAGE);
        startIntent.putExtra(ACTION_KEY, measureType == 1 ? ACTION_HEART : ACTION_BLOOD_OXYGEN);
        startIntent.putExtra("count", 1);
        startIntent.putExtra("time", (long) 60000); // Default timeout

        try {
            context.startService(startIntent);
            Log.d(TAG, "Started HSC service for " + (measureType == 1 ? "heart rate" : "blood oxygen"));
        } catch (Exception e) {
            Log.e(TAG, "Failed to start HSC service", e);
            stop();
            return false;
        }

        return true;
    }

    @Override
    public void stop() {
        if (!busy)
            return;
        if (dataReceiver != null && context != null) {
            try {
                context.unregisterReceiver(dataReceiver);
            } catch (Exception e) {
                Log.w(TAG, "Error unregistering receiver", e);
            }

            // Stop service
            Intent stopIntent = new Intent(currentMeasureType == 1 ? HEART_ACTION_START : BLOOD_ACTION_START);
            stopIntent.setPackage(HSC_PACKAGE);
            stopIntent.putExtra(ACTION_KEY, currentMeasureType == 1 ? ACTION_HEART : ACTION_BLOOD_OXYGEN);
            stopIntent.putExtra("count", 1);
            try {
                context.stopService(stopIntent);
            } catch (Exception e) {
                Log.w(TAG, "Error stopping service", e);
            }
        }
        dataReceiver = null;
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
        return true;
    }

    @Override
    public boolean isBloodOxygenAvailable(Context context) {
        return true;
    }

    @Override
    public boolean isBloodPressureAvailable(Context context) {
        return false;
    }
}
