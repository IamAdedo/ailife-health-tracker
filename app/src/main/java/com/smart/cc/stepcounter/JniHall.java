package com.smart.cc.stepcounter;

import android.util.Log;

public class JniHall {
    private static final String TAG = "JniHall";

    private static boolean isLoaded = false;

    static {
        try {
            System.loadLibrary("myled_jni");
            isLoaded = true;
        } catch (UnsatisfiedLinkError e) {
            Log.e(TAG, "Failed to load library myled_jni: " + e.getMessage());
        }
    }

    public static boolean isLibraryLoaded() {
        return isLoaded;
    }

    public static native int closeDev();

    public static native int devOff();

    public static native int devOn();

    public static native int getval();

    public static native int openDev();

    public static native int[] read_bd166x_Array(int i);

    public static void writeFile(String str) {
        try {
            if (android.text.TextUtils.isEmpty(str)) {
                return;
            }
            java.io.BufferedWriter bufferedWriter = new java.io.BufferedWriter(new java.io.FileWriter(f5984b));
            bufferedWriter.write(str + "");
            bufferedWriter.close();
        } catch (java.io.IOException e) {
            e.printStackTrace();
        }
    }

    private static String f5984b = "/sys/bd166x_heartrate/bd166x_heartrate";
}
