package com.ailife.betterhealth.stepSensors;

import android.content.Context;

public class StepSensor {
    public boolean init(Context context){
        return false;
    }

    public boolean isWorking(Context context){
        return false;
    }

    public int getStep(Context context){
        return -1;
    }

    public void reset(Context context){

    }

    public void destroy(Context context){

    }
}
