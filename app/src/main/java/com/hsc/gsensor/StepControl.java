package com.hsc.gsensor;

import com.ailife.betterhealth.SystemProperties;

/* loaded from: classes.dex */
public class StepControl {
    private String TAG = "StepControl";

    public static native int GetMotionState();

    public static native int GetStepValue();

    public static native int OpenDev();

    public static native int SetStepClean();

    static {
        if (SystemProperties.get("sys.gsensor.info", "").equals("sc7a22")
                || SystemProperties.get("step.counting.sensor.info", "").equals("sc7a22")) {
            try {
                System.loadLibrary("jni_step");
            } catch (UnsatisfiedLinkError unused) {
            }
        }
    }
}