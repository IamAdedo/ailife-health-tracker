package com.ailife.betterhealth;

import android.annotation.SuppressLint;
import android.content.Context;

import java.lang.reflect.InvocationTargetException;

public class hscstep {

    private static Object mHSystemAssistManager;

    @SuppressLint("WrongConstant")
    public static boolean init(Context context){
        try {
            // Get the HSystemAssistManager using reflection
            mHSystemAssistManager = context.getSystemService("hsystemassist");
            int step = (int) mHSystemAssistManager.getClass().getMethod("getSetpCount").invoke(mHSystemAssistManager);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static int getStep(){
        if(mHSystemAssistManager == null){
            return 0;
        }else{
            try {
                int step = (int) mHSystemAssistManager.getClass().getMethod("getSetpCount").invoke(mHSystemAssistManager);
                return step;
            } catch (Exception e) {
                return 0;
            }
        }
    }








}
