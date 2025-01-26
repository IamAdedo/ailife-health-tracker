package com.ailife.betterhealth;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import androidx.preference.PreferenceManager;

import org.json.JSONObject;

import java.util.ArrayList;

public class SleepProcessor {
    private static final String TAG = "SleepProcessor";
    private ArrayList<JSONObject> fullData;
    private Context context;
    private long sleepTime;
    private long wakeTime;
    private long lightSleep;
    private long deepSleep;
    private long remSleep;
    private long awake;

    public static int sleepInterruptStepThreshold = 20;
    public static int sleepStepThreshold = 1;
    public static int maxAwakeTime = 15;



    public SleepProcessor(Context context, ArrayList<JSONObject> fullData) {
        this.fullData = fullData;
        this.context = context;
        for (int i = 0; i < fullData.size(); i++) {
            try {
                if (fullData.get(i).getInt("heartrate")==0) {
                    fullData.remove(i);
                }
            } catch (Exception e) {
                Log.e(TAG, "filterNoHeartRate: " + e.getMessage());
            }
        }
    }

    public boolean findSleepTime() {
        long maxstart=0;
        long maxstop=0;
        long start=0;
        int awakeTime=0;
        int stopID = 0;
        SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(context);
        int logInterval = Integer.parseInt(sp.getString("settingLogInterval", "15"));
        for (int i = 0; i < fullData.size(); i++) {
            int stepPerMin = 0;
            long time;
            try {
                stepPerMin = fullData.get(i).getInt("steps") / logInterval;
                time = fullData.get(i).getLong("unix");
                if (stepPerMin > sleepStepThreshold) {
                    if(stepPerMin > sleepInterruptStepThreshold){
                        if(time - start > maxstop - maxstart){
                            maxstart = start;
                            maxstop = time;
                            start = 0;
                        }
                    }else{
                        if(awakeTime==0){
                            stopID = i;
                        }
                        awakeTime+=logInterval;
                        if(awakeTime>maxAwakeTime) {
                            if (fullData.get(stopID).getLong("unix") - start > maxstop - maxstart) {
                                maxstart = start;
                                maxstop = fullData.get(stopID).getLong("unix");
                                start = 0;
                            }
                        }
                    }
    
                }else {
                    awakeTime -= logInterval;
                    if (awakeTime < 0){
                        awakeTime = 0;
                    }
                    if (start == 0) {
                        start = time;
                    }
                }
            } catch (Exception e) {
                Log.e(TAG, "findSleepTime: " + e.getMessage());
                return false;
            }
        }
        if(maxstart!=0 && maxstop!=0){
            sleepTime = maxstart;
            wakeTime = maxstop;
            if(wakeTime-sleepTime>3600){
                return true;
            }else{
                return false;
            }
        }else if(start!=0){
            sleepTime = start;
            try{
                wakeTime = fullData.get(fullData.size()-1).getLong("unix");
            }catch (Exception e){
                Log.e(TAG, "findSleepTime: " + e.getMessage());
                return false;
            }
            if(wakeTime-sleepTime>3600){
                return true;
            }else{
                return false;
            }

        }
        return false;
    }

    public long getSleepTime(){
        return sleepTime;
    }

    public long getWakeTime(){
        return wakeTime;
    }
}
