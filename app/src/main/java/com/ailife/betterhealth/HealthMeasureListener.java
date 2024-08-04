package com.ailife.betterhealth;

public interface HealthMeasureListener {
    void onError(int i);

    void onHealthMeasure(int i);

    void onstart();

    void onstop();
}
