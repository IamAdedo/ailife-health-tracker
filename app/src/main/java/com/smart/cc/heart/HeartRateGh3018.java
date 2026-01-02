package com.smart.cc.heart;

import android.util.Log;

public class HeartRateGh3018 {
    private static final String TAG = "HeartRateGh3018";

    static {
        try {
            System.loadLibrary("gh30x_jni");
        } catch (UnsatisfiedLinkError e) {
            Log.e(TAG, "Failed to load library gh30x_jni: " + e.getMessage());
        }
    }

    public static native int closeDev();

    public static native int devOff();

    public static native int devOn(int i);

    public static native int getval();

    public static native int openDev();

    public static native int[] read_gh30x_Array(int i);
}
