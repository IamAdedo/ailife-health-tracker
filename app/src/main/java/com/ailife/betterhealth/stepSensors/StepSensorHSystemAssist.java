package com.ailife.betterhealth.stepSensors;

import android.annotation.SuppressLint;
import android.content.Context;
import android.util.Log;

public class StepSensorHSystemAssist extends StepSensor {
    private static final String TAG = "StepSensorHSystemAssist";
    private static Object mHSystemAssistManager;

    @Override
    public void destroy(Context context) {
        mHSystemAssistManager = null;
    }

    @Override
    public boolean isWorking(Context context) {
        return mHSystemAssistManager != null;
    }

    @SuppressLint("WrongConstant")
    @Override
    public boolean init(Context context) {
        Log.d(TAG, "Initializing StepSensorHSystemAssist");
        try {
            // Get the HSystemAssistManager using reflection
            mHSystemAssistManager = context.getSystemService("hsystemassist");
            if (mHSystemAssistManager == null) {
                Log.d(TAG, "HSystemAssistManager not found");
                return false;
            }
            // Get the step count using reflection
            int step = (int) mHSystemAssistManager.getClass().getMethod("getSetpCount").invoke(mHSystemAssistManager);
            Log.d(TAG, "StepSensorHSystemAssist initialized successfully");
            return true;
        } catch (Exception e) {
            mHSystemAssistManager = null;
            Log.e(TAG, "Failed to initialize StepSensorHSystemAssist", e);
            return false;
        }
    }

    @Override
    public int getStep(Context context) {
        try {
            return (int) mHSystemAssistManager.getClass().getMethod("getSetpCount").invoke(mHSystemAssistManager);
        } catch (Exception e) {
            return 0;
        }
    }
}
