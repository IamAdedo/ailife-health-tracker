package com.ailife.betterhealth.stepSensors;

import android.content.Context;
import android.util.Log;

import com.smart.cc.stepcounter.PEDOMETERALG;

public class StepSensorSmartCC extends StepSensor {
    private static final String TAG = "StepSensorSmartCC";

    @Override
    public boolean init(Context context) {
        Log.d(TAG, "Initializing StepSensorOldHsc");
        try{
            if(PEDOMETERALG.gsensorOpen()== 1){
                Log.d(TAG, "StepSensorOldHsc initialized successfully");
                return true;
            }

        }catch (Exception e){
            e.printStackTrace();
            Log.e(TAG, "Failed to initialize StepSensorOldHsc", e);
        }
        return false;
    }

    @Override
    public boolean isWorking(Context context) {
        return PEDOMETERALG.gsensorOpen() == 1;
    }

    @Override
    public int getStep(Context context) {
        return PEDOMETERALG.getGsensorSteps();
    }

    @Override
    public void reset(Context context) {
        PEDOMETERALG.clearGsensorSteps();
    }

    @Override
    public void destroy(Context context) {
        PEDOMETERALG.gsensorClose();
    }
}
