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
    private final String TYPE_AUTO = "AUTO";
    private final String TYPE_NOW = "NOW";
    private final String TYPE_IMMEDIATELY = "IMMEDIATELY";
    private final String DATA_REPLY_ACTION = "com.ailife.betterhealth.DATA_REPLY";
    private final String ERROR = "ERROR";
    private final String ERROR_NONE = "NONE";
    private final String ERROR_PERMISSION_DENIED = "PERMISSION_DENIED";
    private final String ERROR_WRONG_EXTRA = "WRONG_EXTRA";
    private final String ERROR_HARDWARE = "HARDWARE";
    private final String ERROR_BUSY = "BUSY";
    private final String ERROR_NOT_WEARING = "FALL";
    private final String RESULT = "RESULT";




    @Override
    public void onReceive(Context context, Intent intent) {
        Bundle extras = intent.getExtras();
        if(Objects.equals(intent.getAction(), DATA_GET_ACTION)) {
            Intent broadcast;
            if(extras==null){
                broadcast = new Intent(DATA_REPLY_ACTION);
                broadcast.putExtra(ERROR, ERROR_WRONG_EXTRA);
            }else {
                broadcast = getdata(context, extras);
            }
            if(broadcast == null){
                return;
            }
            context.sendBroadcast(broadcast);
            Toast.makeText(context, context.getString(R.string.api_popup), Toast.LENGTH_SHORT).show();

        }
    }



    private Intent getdata(Context context, Bundle extra){
        Intent intent = new Intent(DATA_REPLY_ACTION);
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
                }else if(Objects.equals(extra.getString(TYPE), TYPE_AUTO)){
                    int value = readLastHeart(context);
                    if(value!=0){
                        intent.putExtra(RESULT, value);
                        return intent;
                    }else {
                        return measureNow(context, intent, 0, 1);
                    }
                }else if(Objects.equals(extra.getString(TYPE), TYPE_NOW)){
                    return measureNow(context, intent, 0,0);
                }else if(Objects.equals(extra.getString(TYPE), TYPE_IMMEDIATELY)){
                    return measureNow(context, intent, 0,1);
                }else {
                    intent.putExtra(ERROR, ERROR_WRONG_EXTRA);
                    return intent;
                }
            case DATA_OXYGEN:
                if(Objects.equals(extra.getString(TYPE), TYPE_LAST)) {
                    intent.putExtra(RESULT, readLastOxygen(context));
                    return intent;
                }else if(Objects.equals(extra.getString(TYPE), TYPE_AUTO)){
                    int value = readLastOxygen(context);
                    if(value!=0){
                        intent.putExtra(RESULT, value);
                        return intent;
                    }else {
                        return measureNow(context, intent, 1, 1);
                    }
                }else if(Objects.equals(extra.getString(TYPE), TYPE_NOW)){
                    return measureNow(context, intent, 1,0);
                }else if(Objects.equals(extra.getString(TYPE), TYPE_IMMEDIATELY)){
                    return measureNow(context, intent, 1,1);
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
            for (int i = arraylist.size()-1; i >= 0 ; i--) {
                try {
                    val = arraylist.get(i).getInt("heartrate");
                    if(val != 0){
                        break;
                    }
                } catch (JSONException e) {
                    e.printStackTrace();
                }
            }
        }
        return val;
    }

    private int readLastOxygen(Context context){
        int val = 0;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            LocalDateTime startdate = LocalDateTime.of(LocalDateTime.now().getYear(), LocalDateTime.now().getMonth(), LocalDateTime.now().getDayOfMonth(), 0, 0, 0);
            ArrayList<JSONObject> arraylist = Logger.getInstance().readLog(context, (startdate.atZone(TimeZone.getDefault().toZoneId()).toEpochSecond()), System.currentTimeMillis() / 1000L);
            for (int i = arraylist.size()-1; i >= 0 ; i--) {
                try {
                    val = arraylist.get(i).getInt("bloodoxygen");
                    if(val != 0){
                        break;
                    }
                } catch (JSONException e) {
                    e.printStackTrace();
                }
            }
        }
        return val;
    }

    private Intent measureNow(Context context, Intent intent, int type, int urgency){
        Intent i = intent;
        SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(context);
        if(HWlayer.isBusy()){
            if(SensorService.isRunning()){
                if(urgency==0) {
                    if (type == 0){
                        i.putExtra(RESULT, readLastHeart(context));
                    }else if(type==1) {
                        i.putExtra(RESULT, readLastOxygen(context));
                    }
                    return i;
                }else {
                    context.stopService(new Intent(context, SensorService.class));
                    sp.edit().putInt("apiMeasureType",type);
                    context.startService(new Intent(context, APIService.class));
                    return null;
                }
            }else{
                i.putExtra(ERROR, ERROR_BUSY);
                return i;
            }
        }else{
            sp.edit().putInt("apiMeasureType",type);
            context.startService(new Intent(context, APIService.class));
            return null;
        }
    }
}
