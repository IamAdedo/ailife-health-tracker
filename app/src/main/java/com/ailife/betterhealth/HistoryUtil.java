package com.ailife.betterhealth;

import android.content.Context;

import com.ailife.betterhealth.database.HealthDatabase;
import com.ailife.betterhealth.database.HealthRecord;

public class HistoryUtil {

    /**
     * Read total steps for today
     * Optimized: Uses direct database SUM query instead of iterating through records
     */
    public static int readTodayStep(Context context) {
        long startTimestamp = TimeUtil.getStartOfDayTimestamp();
        long endTimestamp = System.currentTimeMillis() / 1000L;

        HealthDatabase db = HealthDatabase.getInstance(context);
        Integer total = db.healthRecordDao().getTotalSteps(startTimestamp, endTimestamp);
        return (total != null) ? total : 0;
    }

    /**
     * Read last heart rate measurement for today
     * Optimized: Uses direct database query with ORDER BY DESC LIMIT 1
     */
    public static int readLastHeart(Context context) {
        long startTimestamp = TimeUtil.getStartOfDayTimestamp();
        long endTimestamp = System.currentTimeMillis() / 1000L;

        HealthDatabase db = HealthDatabase.getInstance(context);
        HealthRecord record = db.healthRecordDao().getLastHeartRate(startTimestamp, endTimestamp);
        return (record != null) ? record.getHeartrate() : 0;
    }

    /**
     * Read timestamp of last heart rate measurement for today
     * Optimized: Uses direct database query with ORDER BY DESC LIMIT 1
     */
    public static long readLastHeartTime(Context context) {
        long startTimestamp = TimeUtil.getStartOfDayTimestamp();
        long endTimestamp = System.currentTimeMillis() / 1000L;

        HealthDatabase db = HealthDatabase.getInstance(context);
        HealthRecord record = db.healthRecordDao().getLastHeartRate(startTimestamp, endTimestamp);
        return (record != null) ? record.getUnix() : 0;
    }

    /**
     * Read last blood oxygen measurement for today
     * Optimized: Uses direct database query with ORDER BY DESC LIMIT 1
     */
    public static int readLastOxygen(Context context) {
        long startTimestamp = TimeUtil.getStartOfDayTimestamp();
        long endTimestamp = System.currentTimeMillis() / 1000L;

        HealthDatabase db = HealthDatabase.getInstance(context);
        HealthRecord record = db.healthRecordDao().getLastBloodOxygen(startTimestamp, endTimestamp);
        return (record != null) ? record.getBloodoxygen() : 0;
    }

    /**
     * Read timestamp of last blood oxygen measurement for today
     * Optimized: Uses direct database query with ORDER BY DESC LIMIT 1
     */
    public static long readLastOxygenTime(Context context) {
        long startTimestamp = TimeUtil.getStartOfDayTimestamp();
        long endTimestamp = System.currentTimeMillis() / 1000L;

        HealthDatabase db = HealthDatabase.getInstance(context);
        HealthRecord record = db.healthRecordDao().getLastBloodOxygen(startTimestamp, endTimestamp);
        return (record != null) ? record.getUnix() : 0;
    }
}
