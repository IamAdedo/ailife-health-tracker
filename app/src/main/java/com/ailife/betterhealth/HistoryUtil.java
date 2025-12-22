package com.ailife.betterhealth;

import android.content.Context;
import android.os.Build;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;

public class HistoryUtil {
    public static int readTodayStep(Context context) {
        int totalsteps = 0;
        long startTimestamp = TimeUtil.getStartOfDayTimestamp();
        ArrayList<JSONObject> arraylist = Logger.getInstance().readLog(context, startTimestamp,
                System.currentTimeMillis() / 1000L);
        for (JSONObject jsonobj : arraylist) {
            try {
                totalsteps += jsonobj.getInt("steps");
            } catch (JSONException e) {
                e.printStackTrace();
            }
        }
        return totalsteps;
    }

    public static int readLastHeart(Context context) {
        int val = 0;
        long startTimestamp = TimeUtil.getStartOfDayTimestamp();
        ArrayList<JSONObject> arraylist = Logger.getInstance().readLog(context, startTimestamp,
                System.currentTimeMillis() / 1000L);
        for (int i = arraylist.size() - 1; i >= 0; i--) {
            try {
                val = arraylist.get(i).getInt("heartrate");
                if (val != 0) {
                    break;
                }
            } catch (JSONException e) {
                e.printStackTrace();
            }
        }
        return val;
    }

    public static long readLastHeartTime(Context context) {
        long val = 0;
        long startTimestamp = TimeUtil.getStartOfDayTimestamp();
        ArrayList<JSONObject> arraylist = Logger.getInstance().readLog(context, startTimestamp,
                System.currentTimeMillis() / 1000L);
        for (int i = arraylist.size() - 1; i >= 0; i--) {
            try {
                if (arraylist.get(i).getInt("heartrate") != 0) {
                    val = arraylist.get(i).getLong("unix");
                    break;
                }
            } catch (JSONException e) {
                e.printStackTrace();
            }
        }
        return val;
    }

    public static int readLastOxygen(Context context) {
        int val = 0;
        long startTimestamp = TimeUtil.getStartOfDayTimestamp();
        ArrayList<JSONObject> arraylist = Logger.getInstance().readLog(context, startTimestamp,
                System.currentTimeMillis() / 1000L);
        for (int i = arraylist.size() - 1; i >= 0; i--) {
            try {
                val = arraylist.get(i).getInt("bloodoxygen");
                if (val != 0) {
                    break;
                }
            } catch (JSONException e) {
                e.printStackTrace();
            }
        }
        return val;
    }

    public static long readLastOxygenTime(Context context) {
        long val = 0;
        long startTimestamp = TimeUtil.getStartOfDayTimestamp();
        ArrayList<JSONObject> arraylist = Logger.getInstance().readLog(context, startTimestamp,
                System.currentTimeMillis() / 1000L);
        for (int i = arraylist.size() - 1; i >= 0; i--) {
            try {
                if (arraylist.get(i).getInt("bloodoxygen") != 0) {
                    val = arraylist.get(i).getLong("unix");
                    break;
                }
            } catch (JSONException e) {
                e.printStackTrace();
            }
        }
        return val;
    }

}
