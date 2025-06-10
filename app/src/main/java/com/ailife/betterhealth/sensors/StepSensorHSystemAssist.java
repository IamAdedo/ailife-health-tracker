package com.ailife.betterhealth.sensors;

import android.annotation.SuppressLint;
import android.content.Context;

public class StepSensorHSystemAssist extends StepSensor {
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
        try {
            // Get the HSystemAssistManager using reflection
            mHSystemAssistManager = context.getSystemService("hsystemassist");
            if (mHSystemAssistManager == null) {
                return false;
            }
            // Get the step count using reflection
            int step = (int) mHSystemAssistManager.getClass().getMethod("getSetpCount").invoke(mHSystemAssistManager);
            return true;
        } catch (Exception e) {
            mHSystemAssistManager = null;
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
