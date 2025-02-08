package com.ailife.betterhealth;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.preference.PreferenceManager;

public class BodyManager {
    public static int getHeight(Context context){
        SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(context);
        return Integer.parseInt(sp.getString("settingHeight", "180"));
    }

    public static int getWeight(Context context){
        SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(context);
        return Integer.parseInt(sp.getString("settingWeight", "65"));
    }

    public static int getAge(Context context){
        SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(context);
        return Integer.parseInt(sp.getString("settingAge", "25"));
    }

    public static String getGender(Context context){
        SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(context);
        return sp.getString("settingGender", "0");
    }

    public static double getStepDistance(Context context, int steps){
        double stepLength;
        switch (getGender(context)){
            case "1":
                stepLength = getHeight(context) * 0.415;
                break;
            case "2":
                stepLength = getHeight(context) * 0.413;
                break;
            default:
                stepLength = getHeight(context) * 0.414;
                break;
        }

        return stepLength * steps / 100000;
    }

    public static double getStepCalories(Context context, int steps){
        double energyperkm = getWeight(context) * 0.5;
        return getStepDistance(context, steps) * energyperkm;
    }

}
