package com.smart.cc.stepcounter;

public class PEDOMETERALG {

    private static native int clearGsensorSteps();

    private static native int getGsensorSteps();

    private static native int gsensorClose();

    private static native int gsensorOpen();

    public static int enable() {
        return gsensorOpen();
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
        System.loadLibrary("pedometer");
    }
}