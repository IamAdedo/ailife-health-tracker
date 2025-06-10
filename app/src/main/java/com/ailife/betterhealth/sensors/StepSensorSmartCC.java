package com.ailife.betterhealth.sensors;

import android.content.Context;

import com.smart.cc.stepcounter.PEDOMETERALG;

public class StepSensorSmartCC extends StepSensor {
    @Override
    public boolean init(Context context) {
        try{
            return PEDOMETERALG.gsensorOpen() == 1;
        }catch (Exception e){
            e.printStackTrace();
            return false;
        }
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
