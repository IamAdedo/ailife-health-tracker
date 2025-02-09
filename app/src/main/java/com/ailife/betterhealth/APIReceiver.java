package com.ailife.betterhealth;


import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.widget.Toast;

import androidx.preference.PreferenceManager;

import org.json.JSONException;
import org.json.JSONObject;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Objects;
import java.util.TimeZone;

public class APIReceiver extends BroadcastReceiver {

    private final String PACKAGE_NAME = "com.ailife.betterhealth";
    private final String DATA_GET_ACTION = "com.ailife.betterhealth.GET_DATA_API";
    private final String DATA = "DATA";
    private final String DATA_STEP = "STEP";
    private final String DATA_DISTANCE = "DISTANCE";
    private final String DATA_CALORIE = "CALORIE";
    private final String DATA_HR = "HR";
    private final String DATA_OXYGEN = "OXYGEN";
    private final String TYPE = "TYPE";
    private final String TYPE_RAW = "RAW";
    private final String TYPE_TODAY = "TODAY";
    private final String TYPE_LAST = "LAST";
    private final String TYPE_NOW = "NOW";
    private final String DATA_REPLY_ACTION = "com.ailife.betterhealth.DATA_REPLY";
    private final String ERROR = "ERROR";
    private final String ERROR_NONE = "NONE";
    private final String ERROR_PERMISSION_DENIED = "PERMISSION_DENIED";
    private final String ERROR_WRONG_EXTRA = "WRONG_EXTRA";
    private final String RESULT = "RESULT";




    @Override
    public void onReceive(Context context, Intent intent) {
        Bundle extras = intent.getExtras();
        if(Objects.equals(intent.getAction(), DATA_GET_ACTION)) {
            Intent broadcast;
            if(extras==null){
                broadcast = new Intent(DATA_REPLY_ACTION);
                broadcast.setPackage(PACKAGE_NAME);
                broadcast.putExtra(ERROR, ERROR_WRONG_EXTRA);
            }else {
                broadcast = getdata(context, extras);
            }
            Toast.makeText(context, "An app got access to health data", Toast.LENGTH_SHORT).show();
            context.sendBroadcast(broadcast);

        }
    }



    private Intent getdata(Context context, Bundle extra){
        Intent intent = new Intent(DATA_REPLY_ACTION);
        intent.setPackage(PACKAGE_NAME);
        intent.putExtra(ERROR, ERROR_NONE);
        intent.putExtra(DATA, extra.getString(DATA));

        SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(context);

        int totalsteps = 0;
        int hr = 0;
        int oxygen = 0;


        if(!sp.getBoolean("settingSensorApi", false)){
            intent.putExtra(ERROR, ERROR_PERMISSION_DENIED);
            return intent;
        }
        if(extra.getString(DATA)==null) {
            intent.putExtra(ERROR, ERROR_WRONG_EXTRA);
            return intent;
        }
        switch (Objects.requireNonNull(extra.getString(DATA))){
            case DATA_STEP:
                if(Objects.equals(extra.getString(TYPE), TYPE_RAW)) {
                    intent.putExtra(RESULT, HWlayer.steps());
                    return intent;
                }else if(Objects.equals(extra.getString(TYPE), TYPE_TODAY)){
                    intent.putExtra(RESULT, readTodayStep(context));
                    return intent;
                }else{
                    intent.putExtra(ERROR, ERROR_WRONG_EXTRA);
                    return intent;
                }
            case DATA_DISTANCE:
                intent.putExtra(RESULT, BodyManager.getStepDistance(context, readTodayStep(context)));
                return intent;
            case DATA_CALORIE:
                intent.putExtra(RESULT, BodyManager.getStepCalories(context, readTodayStep(context)));
                return intent;
            case DATA_HR:
                if(Objects.equals(extra.getString(TYPE), TYPE_LAST)) {
                    intent.putExtra(RESULT, readLastHeart(context));
                    return intent;
                }else if(Objects.equals(extra.getString(TYPE), TYPE_NOW)){

                }else {
                    intent.putExtra(ERROR, ERROR_WRONG_EXTRA);
                    return intent;
                }
            case DATA_OXYGEN:
                if(Objects.equals(extra.getString(TYPE), TYPE_LAST)) {
                    intent.putExtra(RESULT, readLastOxygen(context));
                    return intent;
                }else if(Objects.equals(extra.getString(TYPE), TYPE_NOW)){

                }else {
                    intent.putExtra(ERROR, ERROR_WRONG_EXTRA);
                    return intent;
                }
            default:
                intent.putExtra(ERROR, ERROR_WRONG_EXTRA);
                return intent;
        }

    }

    private int readTodayStep(Context context){
        int totalsteps = 0;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            LocalDateTime startdate = LocalDateTime.of(LocalDateTime.now().getYear(), LocalDateTime.now().getMonth(), LocalDateTime.now().getDayOfMonth(), 0, 0, 0);
            ArrayList<JSONObject> arraylist = Logger.getInstance().readLog(context, (startdate.atZone(TimeZone.getDefault().toZoneId()).toEpochSecond()), System.currentTimeMillis() / 1000L);
            for (JSONObject jsonobj : arraylist) {
                try {
                    totalsteps += jsonobj.getInt("steps");
                } catch (JSONException e) {
                    e.printStackTrace();
                }
            }
        }
        return totalsteps;
    }

    private int readLastHeart(Context context){
        int val = 0;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            LocalDateTime startdate = LocalDateTime.of(LocalDateTime.now().getYear(), LocalDateTime.now().getMonth(), LocalDateTime.now().getDayOfMonth(), 0, 0, 0);
            ArrayList<JSONObject> arraylist = Logger.getInstance().readLog(context, (startdate.atZone(TimeZone.getDefault().toZoneId()).toEpochSecond()), System.currentTimeMillis() / 1000L);
            try {
                val = arraylist.get(arraylist.size() - 1).getInt("heartrate");
            } catch (JSONException e) {
                e.printStackTrace();
                return 0;
            }
        }
        return val;
    }

    private int readLastOxygen(Context context){
        int val = 0;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            LocalDateTime startdate = LocalDateTime.of(LocalDateTime.now().getYear(), LocalDateTime.now().getMonth(), LocalDateTime.now().getDayOfMonth(), 0, 0, 0);
            ArrayList<JSONObject> arraylist = Logger.getInstance().readLog(context, (startdate.atZone(TimeZone.getDefault().toZoneId()).toEpochSecond()), System.currentTimeMillis() / 1000L);
            try {
                val = arraylist.get(arraylist.size() - 1).getInt("bloodoxygen");
            } catch (JSONException e) {
                e.printStackTrace();
                return 0;
            }
        }
        return val;
    }
}
