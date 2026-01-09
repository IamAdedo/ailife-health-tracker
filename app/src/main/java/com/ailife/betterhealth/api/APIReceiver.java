package com.ailife.betterhealth.api;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import androidx.preference.PreferenceManager;

import com.ailife.betterhealth.BodyManager;
import com.ailife.betterhealth.HWlayer;
import com.ailife.betterhealth.HistoryUtil;
import com.ailife.betterhealth.R;
import com.ailife.betterhealth.SensorService;
import com.ailife.betterhealth.ServiceUtil;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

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
    public static final String RESULT_INSTANT = "RESULT_INSTANT";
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
    public static final String KEY_GOAL_STEP = "GOAL_STEP";
    public static final String VALUE = "VALUE";
    public static final String VALUE_STEP = "STEP";
    public static final String VALUE_HR = "HR";
    public static final String VALUE_OXYGEN = "OXYGEN";
    public static final String SETTING_REPLY_ACTION = "com.ailife.betterhealth.SETTING_REPLY";

    @Override
    public void onReceive(Context context, Intent intent) {
        final PendingResult pendingResult = goAsync();
        final Bundle extras = intent.getExtras();
        final SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(context);
        final String action = intent.getAction();
        final Handler mainHandler = new Handler(Looper.getMainLooper());

        if (Objects.equals(action, DATA_GET_ACTION)) {
            if (extras == null) {
                Intent broadcast = new Intent(DATA_REPLY_ACTION);
                broadcast.putExtra(ERROR, ERROR_WRONG_EXTRA);
                context.sendBroadcast(broadcast);
                pendingResult.finish();
                return;
            }

            String data = extras.getString(DATA);
            String type = extras.getString(TYPE);
            boolean needsDelay = (DATA_STEP.equals(data) || DATA_DISTANCE.equals(data) || DATA_CALORIE.equals(data))
                    && TYPE_RAW.equals(type);

            if (needsDelay) {
                // Initialize HWlayer on main thread to ensure sensor listener is registered
                // correctly
                final HWlayer hwlayer = HWlayer.getInstance(context);

                mainHandler.postDelayed(() -> {
                    try {
                        Intent broadcast = getdataInternal(context, extras, hwlayer);
                        sendDataReply(context, broadcast, sp);
                    } finally {
                        pendingResult.finish();
                    }
                }, 300);
            } else {
                new Thread(() -> {
                    try {
                        Intent broadcast = getdataInternal(context, extras, null);
                        sendDataReply(context, broadcast, sp);
                    } finally {
                        pendingResult.finish();
                    }
                }).start();
            }
        } else if (Objects.equals(action, SETTING_API_ACTION)) {
            new Thread(() -> {
                try {
                    Intent broadcast;
                    if (extras == null) {
                        broadcast = new Intent(SETTING_REPLY_ACTION);
                        broadcast.putExtra(ERROR, ERROR_WRONG_EXTRA);
                    } else {
                        broadcast = handleSetting(context, extras);
                    }
                    context.sendBroadcast(broadcast);
                    if (sp.getBoolean("settingApiPopup", true)) {
                        final String error = broadcast.getStringExtra(ERROR);
                        mainHandler.post(() -> {
                            if (Objects.equals(error, ERROR_PERMISSION_DENIED)) {
                                Toast.makeText(context, context.getString(R.string.setting_api_popup_deny),
                                        Toast.LENGTH_SHORT).show();
                            } else {
                                Toast.makeText(context, context.getString(R.string.setting_api_popup),
                                        Toast.LENGTH_SHORT).show();
                            }
                        });
                    }
                } finally {
                    pendingResult.finish();
                }
            }).start();
        } else {
            pendingResult.finish();
        }
    }

    private void sendDataReply(Context context, Intent broadcast, SharedPreferences sp) {
        if (broadcast != null) {
            context.sendBroadcast(broadcast);
            if (sp.getBoolean("settingApiPopup", true)) {
                final String error = broadcast.getStringExtra(ERROR);
                new Handler(Looper.getMainLooper()).post(() -> {
                    if (Objects.equals(error, ERROR_PERMISSION_DENIED)) {
                        Toast.makeText(context, context.getString(R.string.data_api_popup_deny), Toast.LENGTH_SHORT)
                                .show();
                    } else {
                        Toast.makeText(context, context.getString(R.string.data_api_popup), Toast.LENGTH_SHORT).show();
                    }
                });
            }
        }
    }

    private Intent getdataInternal(Context context, Bundle extra, HWlayer providedHwlayer) {
        Intent intent = new Intent(DATA_REPLY_ACTION);
        intent.putExtra(ERROR, ERROR_NONE);
        intent.putExtra(DATA, extra.getString(DATA));

        SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(context);

        HWlayer hwlayer = providedHwlayer;
        if (hwlayer == null) {
            hwlayer = HWlayer.getInstance(context);
        }

        if (!sp.getBoolean("settingSensorApi", false)) {
            intent.putExtra(ERROR, ERROR_PERMISSION_DENIED);
            return intent;
        }
        if (extra.getString(DATA) == null) {
            intent.putExtra(ERROR, ERROR_WRONG_EXTRA);
            return intent;
        }
        switch (Objects.requireNonNull(extra.getString(DATA))) {
            case DATA_STEP:
                if (Objects.equals(extra.getString(TYPE), TYPE_RAW)) {
                    intent.putExtra(RESULT, hwlayer.steps());
                } else if (Objects.equals(extra.getString(TYPE), TYPE_TODAY)) {
                    intent.putExtra(RESULT, HistoryUtil.readTodayStep(context));
                } else {
                    intent.putExtra(ERROR, ERROR_WRONG_EXTRA);
                }
                return intent;
            case DATA_DISTANCE:
                if (Objects.equals(extra.getString(TYPE), TYPE_RAW)) {
                    intent.putExtra(RESULT, BodyManager.getStepDistance(context, hwlayer.steps()));
                } else {
                    intent.putExtra(RESULT, BodyManager.getStepDistance(context, HistoryUtil.readTodayStep(context)));
                }
                return intent;
            case DATA_CALORIE:
                if (Objects.equals(extra.getString(TYPE), TYPE_RAW)) {
                    intent.putExtra(RESULT, BodyManager.getStepCalories(context, hwlayer.steps()));
                } else {
                    intent.putExtra(RESULT, BodyManager.getStepCalories(context, HistoryUtil.readTodayStep(context)));
                }
                return intent;
            case DATA_HR:
                if (Objects.equals(extra.getString(TYPE), TYPE_LAST)) {
                    intent.putExtra(RESULT, HistoryUtil.readLastHeart(context));
                    return intent;
                } else if (Objects.equals(extra.getString(TYPE), TYPE_AUTO)) {
                    int value = HistoryUtil.readLastHeart(context);
                    if (value != 0) {
                        intent.putExtra(RESULT, value);
                        return intent;
                    } else {
                        return measureNow(context, intent, 0, 1);
                    }
                } else if (Objects.equals(extra.getString(TYPE), TYPE_NOW)) {
                    return measureNow(context, intent, 0, 0);
                } else if (Objects.equals(extra.getString(TYPE), TYPE_IMMEDIATELY)) {
                    return measureNow(context, intent, 0, 1);
                } else {
                    intent.putExtra(ERROR, ERROR_WRONG_EXTRA);
                    return intent;
                }
            case DATA_OXYGEN:
                if (Objects.equals(extra.getString(TYPE), TYPE_LAST)) {
                    intent.putExtra(RESULT, HistoryUtil.readLastOxygen(context));
                    return intent;
                } else if (Objects.equals(extra.getString(TYPE), TYPE_AUTO)) {
                    int value = HistoryUtil.readLastOxygen(context);
                    if (value != 0) {
                        intent.putExtra(RESULT, value);
                        return intent;
                    } else {
                        return measureNow(context, intent, 1, 1);
                    }
                } else if (Objects.equals(extra.getString(TYPE), TYPE_NOW)) {
                    return measureNow(context, intent, 1, 0);
                } else if (Objects.equals(extra.getString(TYPE), TYPE_IMMEDIATELY)) {
                    return measureNow(context, intent, 1, 1);
                } else {
                    intent.putExtra(ERROR, ERROR_WRONG_EXTRA);
                    return intent;
                }
            case KEY_GOAL_STEP:
                if (Objects.equals(extra.getString(MODE), MODE_WRITE)) {
                    sp.edit().putString("settingStepTarget", String.valueOf(extra.getInt(VALUE))).apply();
                }
                intent.putExtra(VALUE, sp.getString("settingStepTarget", "10000"));
                return intent;
            default:
                intent.putExtra(ERROR, ERROR_WRONG_EXTRA);
                return intent;
        }
    }

    private Intent handleSetting(Context context, Bundle extra) {
        String key = extra.getString(KEY);
        String mode = extra.getString(MODE);
        Object value = extra.get(VALUE);
        android.util.Log.d("APIReceiver", "handleSetting: key=" + key + ", mode=" + mode + ", value=" + value + " (type=" + (value != null ? value.getClass().getSimpleName() : "null") + ")");

        SharedPreferences sp = androidx.preference.PreferenceManager.getDefaultSharedPreferences(context);

        if (!sp.getBoolean("settingSettingApi", false)) {
            android.util.Log.w("APIReceiver", "Permission Denied: settingSettingApi is false");
            Intent intent = new Intent(SETTING_REPLY_ACTION);
            intent.putExtra(ERROR, ERROR_PERMISSION_DENIED);
            intent.putExtra(KEY, key);
            intent.putExtra(MODE, mode);
            return intent;
        }
        
        if (key == null) {
            Intent intent = new Intent(SETTING_REPLY_ACTION);
            intent.putExtra(ERROR, ERROR_WRONG_EXTRA);
            return intent;
        }

        Intent intent = new Intent(SETTING_REPLY_ACTION);
        intent.putExtra(ERROR, ERROR_NONE);
        intent.putExtra(KEY, key);
        intent.putExtra(MODE, mode);

        try {
            switch (key) {
                case "settingSettingApi":
                    intent.putExtra(VALUE, sp.getBoolean("settingSettingApi", false));
                    break;
                case KEY_BACKGROUND_EN:
                    if (Objects.equals(mode, MODE_WRITE)) {
                        boolean val = extra.getBoolean(VALUE);
                        android.util.Log.d("APIReceiver", "Writing BACKGROUND: " + val);
                        sp.edit().putBoolean("settingBackgroundEnabled", val).commit();
                    }
                    intent.putExtra(VALUE, sp.getBoolean("settingBackgroundEnabled", false));
                    break;
                case KEY_TYPE:
                    if (Objects.equals(mode, MODE_WRITE)) {
                        HashSet<String> set = new HashSet<>();
                        String val = extra.getString(VALUE);
                        if (val == null) {
                            intent.putExtra(ERROR, ERROR_WRONG_EXTRA);
                            return intent;
                        }
                        android.util.Log.d("APIReceiver", "Writing TYPE: " + val);
                        if (val.contains(VALUE_STEP)) set.add("steps");
                        if (val.contains(VALUE_HR)) set.add("heartrate");
                        if (val.contains(VALUE_OXYGEN)) set.add("bloodoxygen");
                        sp.edit().putStringSet("settingLogType", set).commit();
                    }
                    StringBuilder str = new StringBuilder();
                    Set<String> set = sp.getStringSet("settingLogType",
                            new HashSet<>(java.util.Arrays.asList(context.getResources().getStringArray(R.array.log_type_default))));
                    if (set.contains("steps")) { str.append(VALUE_STEP); str.append(","); }
                    if (set.contains("heartrate")) { str.append(VALUE_HR); str.append(","); }
                    if (set.contains("bloodoxygen")) { str.append(VALUE_OXYGEN); str.append(","); }
                    intent.putExtra(VALUE, str.toString());
                    break;
                case KEY_INTERVAL:
                    if (Objects.equals(mode, MODE_WRITE)) {
                        int val = extra.getInt(VALUE);
                        android.util.Log.d("APIReceiver", "Writing INTERVAL: " + val);
                        if (val == 1 || val == 3 || val == 5 || val == 10 || val == 15 || val == 20 || val == 30 || val == 60) {
                            sp.edit().putString("settingLogInterval", String.valueOf(val)).commit();
                        } else {
                            intent.putExtra(ERROR, ERROR_WRONG_EXTRA);
                            return intent;
                        }
                    }
                    intent.putExtra(VALUE, sp.getString("settingLogInterval", "15"));
                    break;
                case KEY_HEIGHT:
                    if (Objects.equals(mode, MODE_WRITE)) {
                        int val = extra.getInt(VALUE);
                        android.util.Log.d("APIReceiver", "Writing HEIGHT: " + val);
                        sp.edit().putString("settingHeight", String.valueOf(val)).commit();
                    }
                    intent.putExtra(VALUE, sp.getString("settingHeight", "180"));
                    break;
                case KEY_WEIGHT:
                    if (Objects.equals(mode, MODE_WRITE)) {
                        int val = extra.getInt(VALUE);
                        android.util.Log.d("APIReceiver", "Writing WEIGHT: " + val);
                        sp.edit().putString("settingWeight", String.valueOf(val)).commit();
                    }
                    intent.putExtra(VALUE, sp.getString("settingWeight", "65"));
                    break;
                case KEY_AGE:
                    if (Objects.equals(mode, MODE_WRITE)) {
                        int val = extra.getInt(VALUE);
                        android.util.Log.d("APIReceiver", "Writing AGE: " + val);
                        sp.edit().putString("settingAge", String.valueOf(val)).commit();
                    }
                    intent.putExtra(VALUE, sp.getString("settingAge", "25"));
                    break;
                case KEY_GENDER:
                    if (Objects.equals(mode, MODE_WRITE)) {
                        int val = extra.getInt(VALUE);
                        android.util.Log.d("APIReceiver", "Writing GENDER: " + val);
                        if (val == 0 || val == 1 || val == 2) {
                            sp.edit().putString("settingGender", String.valueOf(val)).commit();
                        } else {
                            intent.putExtra(ERROR, ERROR_WRONG_EXTRA);
                            return intent;
                        }
                    }
                    intent.putExtra(VALUE, sp.getString("settingGender", "1"));
                    break;
                case KEY_GOAL_STEP:
                    if (Objects.equals(mode, MODE_WRITE)) {
                        int val = extra.getInt(VALUE);
                        android.util.Log.d("APIReceiver", "Writing GOAL_STEP: " + val);
                        sp.edit().putString("settingStepTarget", String.valueOf(val)).commit();
                    }
                    intent.putExtra(VALUE, sp.getString("settingStepTarget", "10000"));
                    break;
                default:
                    intent.putExtra(ERROR, ERROR_WRONG_EXTRA);
                    return intent;
            }
        } catch (Exception e) {
            android.util.Log.e("APIReceiver", "Error in handleSetting: " + e.getMessage(), e);
            intent.putExtra(ERROR, "INTERNAL_ERROR: " + e.getMessage());
        }
        
        android.util.Log.d("APIReceiver", "handleSetting returning: key=" + key + ", value=" + intent.getExtras().get(VALUE));
        return intent;
    }

        private Intent measureNow(Context context, Intent intent, int type, int urgency) {
        Intent i = intent;
        SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(context);
        if (HWlayer.getInstance(context).isBusy()) {
            if (SensorService.isRunning()) {
                if (urgency == 0) {
                    if (type == 0) {
                        i.putExtra(RESULT, HistoryUtil.readLastHeart(context));
                    } else if (type == 1) {
                        i.putExtra(RESULT, HistoryUtil.readLastOxygen(context));
                    }
                    return i;
                } else {
                    Intent stopIntent = new Intent(context, SensorService.class);
                    stopIntent.putExtra("intentional_stop", true);
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                        context.startForegroundService(stopIntent);
                    } else {
                        context.startService(stopIntent);
                    }
                    sp.edit().putInt("apiMeasureType", type).apply();
                    sp.edit().putBoolean("apiResumeLogger", true).apply();
                    ServiceUtil.startForegroundServiceCompat(context, new Intent(context, APIService.class));
                    return null;
                }
            } else {
                i.putExtra(ERROR, ERROR_BUSY);
                return i;
            }
        } else {
            sp.edit().putInt("apiMeasureType", type).apply();
            ServiceUtil.startForegroundServiceCompat(context, new Intent(context, APIService.class));
            return null;
        }
    }
}
