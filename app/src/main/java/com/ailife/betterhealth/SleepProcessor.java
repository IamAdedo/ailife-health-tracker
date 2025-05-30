package com.ailife.betterhealth;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import androidx.preference.PreferenceManager;

import org.json.JSONException;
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
    private ArrayList<JSONObject> result;

    public static int AWAKE = 0;
    public static int REM_SLEEP = 1;
    public static int LIGHT_SLEEP = 2;
    public static int DEEP_SLEEP = 3;



    public static int sleepInterruptStepThreshold = 15; //end sleep session instantly after step per minute reach this
    public static int sleepStepThreshold = 1;   //step per minute to consider awake
    public static int maxAwakeTime = 12;    //minute awake to end sleep session
    public static int deepSleepHeartTreshold = 10;  //heartrate < (lowest heart rate of the night + this number) = deep sleep
    public static int awakeHeartThreshold = 90;    //heart rate higher then this value = awake
    public static double lightSleepRemThreshold = 0.7f;    //between highest heart rate and deep sleep threshold what percentage to consider REM
    public static int minSleepTime = 4*3600;    //minimum sleep time in seconds to consider data viable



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

    public boolean findSleepTime() throws JSONException {
        if(fullData.isEmpty()){
            return false;
        }
        long maxstart=0;
        long maxstop=0;
        long start=0;
        long prevTime =  fullData.get(0).getLong("unix");
        int awakeTime=0;
        int stopID = 0;
        SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(context);
        int logInterval = Integer.parseInt(sp.getString("settingLogInterval", "15"));
        for (int i = 0; i < fullData.size(); i++) {
            int stepPerMin = 0;
            long time;
            stepPerMin = fullData.get(i).getInt("steps") / logInterval;
            time = fullData.get(i).getLong("unix");
            if(time-prevTime > 3600){
                if(prevTime - start > maxstop - maxstart && start != 0){
                    maxstart = start;
                    maxstop = prevTime;
                }
                start = 0;
            }else if (stepPerMin > sleepStepThreshold) {
                if(stepPerMin > sleepInterruptStepThreshold){
                    if(time - start > maxstop - maxstart && start != 0){
                        maxstart = start;
                        maxstop = time;
                    }
                    start = 0;
                }else{
                    if(awakeTime==0){
                        stopID = i;
                    }
                    awakeTime+=logInterval;
                    if(awakeTime>maxAwakeTime) {
                        if (fullData.get(stopID).getLong("unix") - start > maxstop - maxstart && start != 0) {
                            maxstart = start;
                            maxstop = fullData.get(stopID).getLong("unix");
                        }
                        start = 0;
                        awakeTime = 0;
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
            prevTime = time;
        }
        if(maxstart!=0 && maxstop!=0){
            sleepTime = maxstart;
            wakeTime = maxstop;
            if(wakeTime-sleepTime>minSleepTime){
                removeAwake();
                return true;
            }else{
                return false;
            }
        }else if(start!=0){
            sleepTime = start;
            wakeTime = fullData.get(fullData.size()-1).getLong("unix");
            if(wakeTime-sleepTime>minSleepTime){
                removeAwake();
                return true;
            }else{
                return false;
            }

        }
        return false;
    }

    private void removeAwake(){
        try {
            for (int i = 0; i < fullData.size(); i++) {
                if (fullData.get(0).getLong("unix") < sleepTime) {
                    fullData.remove(0);
                } else {
                    break;
                }
            }
            for (int i = 0; i < fullData.size(); i++) {
                if (fullData.get(fullData.size() - 1).getLong("unix") > wakeTime) {
                    fullData.remove(fullData.size() - 1);
                } else {
                    break;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void doClassification() throws JSONException {
        this.result = new ArrayList<>();
        awake = 0;
        remSleep = 0;
        lightSleep = 0;
        deepSleep = 0;
        int lowestHeart = 255;
        int highestHeart = 0;
        for (int i = 0; i < fullData.size(); i++) {
            if (fullData.get(i).getInt("heartrate") > highestHeart) {
                highestHeart = fullData.get(i).getInt("heartrate");
            }
            if (fullData.get(i).getInt("heartrate") < lowestHeart) {
                lowestHeart = fullData.get(i).getInt("heartrate");
            }
        }
        int lightSleepRemTreshold = (int) (((float) (highestHeart - (lowestHeart + deepSleepHeartTreshold)) / 2 * lightSleepRemThreshold)+(lowestHeart + deepSleepHeartTreshold));
        long prevTime = fullData.get(0).getLong("unix");
        for (int i = 0; i < fullData.size(); i++) {
            JSONObject jsonobj = new JSONObject();
            jsonobj.put("unix", fullData.get(i).getLong("unix"));
            int heartNow = fullData.get(i).getInt("heartrate");
            int stepNow = fullData.get(i).getInt("steps");
            int timeNow = fullData.get(i).getInt("unix");
            jsonobj.put("heartrate", heartNow);
            if(heartNow<=lowestHeart + deepSleepHeartTreshold){
                jsonobj.put("class", DEEP_SLEEP);
                deepSleep += timeNow - prevTime;
            }else if(stepNow>sleepInterruptStepThreshold || heartNow> awakeHeartThreshold){
                jsonobj.put("class", AWAKE);
                awake += timeNow - prevTime;
            }else if(heartNow<lightSleepRemTreshold){
                jsonobj.put("class", LIGHT_SLEEP);
                lightSleep += timeNow - prevTime;
            }else {
                jsonobj.put("class", REM_SLEEP);
                remSleep += timeNow - prevTime;
            }
            this.result.add(jsonobj);
            prevTime = timeNow;
        }
    }

    public ArrayList<JSONObject> getResult(){
        return this.result;
    }

    public long getSleepTime(){
        return sleepTime;
    }

    public long getWakeTime(){
        return wakeTime;
    }

    public long getAwakeTime(){
        return awake;
    }

    public long getRemTime(){
        return remSleep;
    }

    public long getLightTime(){
        return lightSleep;
    }

    public long getDeepTime(){
        return deepSleep;
    }

    public void setSleepTime(Long sleepTime){
        this.sleepTime = sleepTime;
    }

    public void setWakeTime(Long wakeTime){
        this.wakeTime = wakeTime;
    }

}
