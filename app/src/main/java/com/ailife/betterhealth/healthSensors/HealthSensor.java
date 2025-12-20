package com.ailife.betterhealth.healthSensors;

import android.content.Context;
import com.ailife.betterhealth.heartCallBack;

public abstract class HealthSensor {
    public abstract boolean measureHeartRate(Context context, heartCallBack callBack);

    public abstract boolean measureBloodOxygen(Context context, heartCallBack callBack);

    public abstract boolean measureBloodPressure(Context context, heartCallBack callBack);

    public abstract void stop();

    public abstract boolean isBusy();

    public abstract boolean isHeartRateAvailable(Context context);

    public abstract boolean isBloodOxygenAvailable(Context context);

    public abstract boolean isBloodPressureAvailable(Context context);
}
