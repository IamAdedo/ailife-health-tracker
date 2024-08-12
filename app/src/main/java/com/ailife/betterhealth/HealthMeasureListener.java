package com.ailife.betterhealth;

public interface HealthMeasureListener {
    void onError(int i);

    void onHealthMeasure(int i,int j);

    void onstart();

    void onstop();
}
