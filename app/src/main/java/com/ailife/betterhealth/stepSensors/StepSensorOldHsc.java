package com.ailife.betterhealth.stepSensors;

import android.content.Context;
import android.util.Log;

import com.hsc.gsensor.StepControl;

public class StepSensorOldHsc extends StepSensor {
    private static final String TAG = "StepSensorOldHsc";
    private boolean isStarted = false;
    @Override
    public boolean init(Context context) {
        Log.d(TAG, "Initializing StepSensorOldHsc");
        try {
            if (StepControl.OpenDev() != -1) {
                isStarted = true;
                Log.d(TAG, "StepSensorOldHsc initialized successfully");
                return true;
            }
        } catch (Throwable e) {
            e.printStackTrace();
            Log.e(TAG, "Failed to initialize StepSensorOldHsc", e);
        }
        return false;
    }

    @Override
    public boolean isWorking(Context context) {
        return isStarted;
    }

    @Override
    public int getStep(Context context) {
        try {
            return StepControl.GetStepValue();
        } catch (Throwable e) {
            e.printStackTrace();
        }
        return 0;
    }

    @Override
    public void reset(Context context) {
        try {
            StepControl.SetStepClean();
        } catch (Throwable e) {
            e.printStackTrace();
        }
    }

    @Override
    public void destroy(Context context) {
        isStarted = false;
    }
}
