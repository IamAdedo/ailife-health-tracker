package com.smart.cc.stepcounter;

public class PEDOMETERALG {

    public static native int clearGsensorSteps();

    public static native int getGsensorSteps();

    public static native int gsensorClose();

    public static native int gsensorOpen();

    static {
        try {
            System.loadLibrary("pedometer");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}