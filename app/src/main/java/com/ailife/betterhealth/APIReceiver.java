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
import java.util.Arrays;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.TimeZone;

public class APIReceiver extends BroadcastReceiver {

    public static final String PACKAGE_NAME = "com.ailife.betterhealth";
    public static final String DATA_GET_ACTION = "com.ailife.betterhealth.GET_DATA_API";
    public static final String DATA = "DATA";
    public static final String DATA_STEP = "STEP";
    public static final String DATA_DISTANCE = "DISTANCE";
    public static final String DATA_CALORIE = "CALORIE";
    public static final String DATA_HR = "HR";
    public static final String DATA_OXYGEN = "OXYGEN";
    public static final String TYPE = "TYPE";
    public static final String TYPE_RAW = "RAW";
    public static final String TYPE_TODAY = "TODAY";
    public static final String TYPE_LAST = "LAST";
    public static final String TYPE_AUTO = "AUTO";
    public static final String TYPE_NOW = "NOW";
    public static final String TYPE_IMMEDIATELY = "IMMEDIATELY";
    public static final String DATA_REPLY_ACTION = "com.ailife.betterhealth.DATA_REPLY";
    public static final String ERROR = "ERROR";
    public static final String ERROR_NONE = "NONE";
    public static final String ERROR_PERMISSION_DENIED = "PERMISSION_DENIED";
    public static final String ERROR_WRONG_EXTRA = "WRONG_EXTRA";
    public static final String ERROR_HARDWARE = "HARDWARE";
    public static final String ERROR_BUSY = "BUSY";
    public static final String ERROR_NOT_WEARING = "FALL";
    public static final String RESULT = "RESULT";
    public static final String SETTING_API_ACTION = "com.ailife.betterhealth.SETTING_API";
    public static final String MODE = "MODE";
    public static final String MODE_READ = "READ";
    public static final String MODE_WRITE = "WRITE";
    public static final String KEY = "KEY";
    public static final String KEY_BACKGROUND_EN = "BACKGROUND";
    public static final String KEY_TYPE = "TYPE";
    public static final String KEY_INTERVAL = "INTERVAL";
    public static final String KEY_HEIGHT = "HEIGHT";
    public static final String KEY_WEIGHT = "WEIGHT";
    public static final String KEY_AGE = "AGE";
    public static final String KEY_GENDER = "GENDER";
    public static final String VALUE = "VALUE";
    public static final String VALUE_STEP = "STEP";
    public static final String VALUE_HR = "HR";
    public static final String VALUE_OXYGEN = "OXYGEN";
    public static final String SETTING_REPLY_ACTION = "com.ailife.betterhealth.SETTING_REPLY";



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
            if(Objects.equals(broadcast.getStringExtra(ERROR), ERROR_PERMISSION_DENIED)){
                Toast.makeText(context, context.getString(R.string.data_api_popup_deny), Toast.LENGTH_SHORT).show();
            }else {
                Toast.makeText(context, context.getString(R.string.data_api_popup), Toast.LENGTH_SHORT).show();
            }

        }else if(Objects.equals(intent.getAction(), SETTING_API_ACTION)) {
            Intent broadcast;
            if(extras==null){
                broadcast = new Intent(SETTING_REPLY_ACTION);
                broadcast.putExtra(ERROR, ERROR_WRONG_EXTRA);
            }else {
                broadcast = handleSetting(context, extras);
            }
            context.sendBroadcast(broadcast);
            if(Objects.equals(broadcast.getStringExtra(ERROR), ERROR_PERMISSION_DENIED)){
                Toast.makeText(context, context.getString(R.string.setting_api_popup_deny), Toast.LENGTH_SHORT).show();
            }else {
                Toast.makeText(context, context.getString(R.string.setting_api_popup), Toast.LENGTH_SHORT).show();
            }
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
                    intent.putExtra(RESULT, HWlayer.steps(context));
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

    private Intent handleSetting(Context context, Bundle extra){
        Intent intent = new Intent(SETTING_REPLY_ACTION);
        intent.putExtra(ERROR, ERROR_NONE);
        intent.putExtra(KEY, extra.getString(KEY));
        intent.putExtra(MODE, extra.getString(MODE));

        SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(context);



        if(!sp.getBoolean("settingSettingApi", false)){
            intent.putExtra(ERROR, ERROR_PERMISSION_DENIED);
            return intent;
        }
        if(extra.getString(KEY)==null) {
            intent.putExtra(ERROR, ERROR_WRONG_EXTRA);
            return intent;
        }
        switch (Objects.requireNonNull(extra.getString(KEY))){
            case KEY_BACKGROUND_EN:
                if(Objects.equals(extra.getString(MODE), MODE_WRITE)){
                    sp.edit().putBoolean("settingBackgroundEnabled", extra.getBoolean(VALUE)).apply();
                }
                intent.putExtra(VALUE, sp.getBoolean("settingBackgroundEnabled", false));
                return intent;
            case KEY_TYPE:
                if(Objects.equals(extra.getString(MODE), MODE_WRITE)){
                    HashSet<String> set = new HashSet<>();
                    if(extra.getString(VALUE)==null){
                        intent.putExtra(ERROR, ERROR_WRONG_EXTRA);
                        return intent;
                    }
                    if(extra.getString(VALUE).contains(VALUE_STEP)){
                        set.add("steps");
                    }
                    if(extra.getString(VALUE).contains(VALUE_HR)){
                        set.add("heartrate");
                    }
                    if(extra.getString(VALUE).contains(VALUE_OXYGEN)){
                        set.add("bloodoxygen");
                    }
                    sp.edit().putStringSet("SettingLogType",set).apply();
                }
                StringBuilder str = new StringBuilder();
                Set<String> set = sp.getStringSet("apiMeasureType", new HashSet<>(Arrays.asList(context.getResources().getStringArray(R.array.log_type_default))));
                if(set.contains("steps")){
                    str.append(VALUE_STEP);
                    str.append(",");
                }
                if(set.contains("heartrate")){
                    str.append(VALUE_HR);
                    str.append(",");
                }
                if(set.contains("bloodoxygen")){
                    str.append(VALUE_OXYGEN);
                    str.append(",");
                }
                intent.putExtra(VALUE, str.toString());
                return intent;
            case KEY_INTERVAL:
                if(Objects.equals(extra.getString(MODE), MODE_WRITE)){
                    if(extra.getInt(VALUE)==1 || extra.getInt(VALUE)==3 || extra.getInt(VALUE)==5 || extra.getInt(VALUE)==10 || extra.getInt(VALUE)==15 || extra.getInt(VALUE)==20 || extra.getInt(VALUE)==30 || extra.getInt(VALUE)==60) {
                        sp.edit().putString("settingLogInterval", String.valueOf(extra.getInt(VALUE))).apply();
                    }else{
                        intent.putExtra(ERROR, ERROR_WRONG_EXTRA);
                        return intent;
                    }
                }
                intent.putExtra(VALUE, sp.getString("settingLogInterval", "15"));
                return intent;
            case KEY_HEIGHT:
                if(Objects.equals(extra.getString(MODE), MODE_WRITE)){
                    sp.edit().putString("settingHeight", String.valueOf(extra.getInt(VALUE))).apply();
                }
                intent.putExtra(VALUE, sp.getString("settingHeight", "180"));
                return intent;
            case KEY_WEIGHT:
                if(Objects.equals(extra.getString(MODE), MODE_WRITE)){
                    sp.edit().putString("settingWeight", String.valueOf(extra.getInt(VALUE))).apply();
                }
                intent.putExtra(VALUE, sp.getString("settingWeight", "65"));
                return intent;
            case KEY_AGE:
                if(Objects.equals(extra.getString(MODE), MODE_WRITE)){
                    sp.edit().putString("settingAge", String.valueOf(extra.getInt(VALUE))).apply();
                }
                intent.putExtra(VALUE, sp.getString("settingAge", "25"));
                return intent;
            case KEY_GENDER:
                if(Objects.equals(extra.getString(MODE), MODE_WRITE)){
                    if(extra.getInt(VALUE)==0 || extra.getInt(VALUE)==1 || extra.getInt(VALUE)==2) {
                        sp.edit().putString("settingGender", String.valueOf(extra.getInt(VALUE))).apply();
                    }else{
                        intent.putExtra(ERROR, ERROR_WRONG_EXTRA);
                        return intent;
                    }
                }
                intent.putExtra(VALUE, sp.getString("settingGender", "1"));
                return intent;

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
                    sp.edit().putInt("apiMeasureType",type).apply();
                    sp.edit().putBoolean("apiResumeLogger",true).apply();
                    context.startService(new Intent(context, APIService.class));
                    return null;
                }
            }else{
                i.putExtra(ERROR, ERROR_BUSY);
                return i;
            }
        }else{
            sp.edit().putInt("apiMeasureType",type).apply();
            context.startService(new Intent(context, APIService.class));
            return null;
        }
    }
}
