package com.smart.cc.stepcounter;

import static android.content.ContentValues.TAG;

import android.content.Context;
import android.content.SharedPreferences;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.util.Log;

import androidx.preference.PreferenceManager;

public class PEDOMETERALG {

    private static int steps;

    private static native int clearGsensorSteps();

    private static native int getGsensorSteps();

    private static native int gsensorClose();

    public static native int gsensorOpen();

    public static int enable() {
        try{
            return gsensorOpen();
        } catch (Exception e) {
            e.printStackTrace();
        }
        return 0;
    }

    public static int getSteps() {
        return getGsensorSteps();
    }

    public static int clear() {
        return clearGsensorSteps();
    }

    public static void disable() {
        gsensorClose();
    }

    static {
        try {
            System.loadLibrary("pedometer");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}