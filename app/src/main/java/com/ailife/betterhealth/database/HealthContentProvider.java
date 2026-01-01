package com.ailife.betterhealth.database;

import android.content.ContentProvider;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.UriMatcher;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.util.Log;

import androidx.preference.PreferenceManager;

import com.ailife.betterhealth.TimeUtil;

import java.util.List;

public class HealthContentProvider extends ContentProvider {

    private static final String TAG = "HealthContentProvider";
    public static final String AUTHORITY = "com.ailife.betterhealth.healthprovider";

    // URI codes
    private static final int RECORDS = 1;
    private static final int RECORDS_ID = 2;
    private static final int RECORDS_RANGE = 3;
    private static final int TODAY_STEPS = 4;
    private static final int LAST_HEARTRATE = 5;
    private static final int LAST_OXYGEN = 6;

    // URI matcher
    private static final UriMatcher uriMatcher = new UriMatcher(UriMatcher.NO_MATCH);

    static {
        uriMatcher.addURI(AUTHORITY, "records", RECORDS);
        uriMatcher.addURI(AUTHORITY, "records/#", RECORDS_ID);
        uriMatcher.addURI(AUTHORITY, "records/range/*/*", RECORDS_RANGE);
        uriMatcher.addURI(AUTHORITY, "today/steps", TODAY_STEPS);
        uriMatcher.addURI(AUTHORITY, "last/heartrate", LAST_HEARTRATE);
        uriMatcher.addURI(AUTHORITY, "last/oxygen", LAST_OXYGEN);
    }

    // Public URIs for external access
    public static final Uri CONTENT_URI = Uri.parse("content://" + AUTHORITY + "/records");
    public static final Uri TODAY_STEPS_URI = Uri.parse("content://" + AUTHORITY + "/today/steps");
    public static final Uri LAST_HR_URI = Uri.parse("content://" + AUTHORITY + "/last/heartrate");
    public static final Uri LAST_OXYGEN_URI = Uri.parse("content://" + AUTHORITY + "/last/oxygen");

    private HealthDatabase database;
    private SharedPreferences prefs;

    @Override
    public boolean onCreate() {
        Context context = getContext();
        if (context != null) {
            database = HealthDatabase.getInstance(context);
            prefs = PreferenceManager.getDefaultSharedPreferences(context);
            return true;
        }
        return false;
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection,
                        String[] selectionArgs, String sortOrder) {

        // Check if ContentProvider is enabled
        if (!prefs.getBoolean("settingContentProviderEnabled", false)) {
            Log.w(TAG, "ContentProvider access denied - disabled in settings");
            return null;
        }

        int match = uriMatcher.match(uri);
        Log.d(TAG, "Query URI: " + uri + ", match: " + match);

        switch (match) {
            case RECORDS_RANGE:
                return queryRecordsByRange(uri);

            case TODAY_STEPS:
                return queryTodaySteps();

            case LAST_HEARTRATE:
                return queryLastHeartRate();

            case LAST_OXYGEN:
                return queryLastOxygen();

            default:
                Log.w(TAG, "Unknown URI: " + uri);
                return null;
        }
    }

    /**
     * Query records by time range
     * URI format: content://com.ailife.betterhealth.provider/records/range/{start}/{end}
     */
    private Cursor queryRecordsByRange(Uri uri) {
        List<String> pathSegments = uri.getPathSegments();
        if (pathSegments.size() < 4) {
            Log.e(TAG, "Invalid range URI, expected 4 segments: " + uri);
            return null;
        }

        try {
            long start = Long.parseLong(pathSegments.get(2));
            long end = Long.parseLong(pathSegments.get(3));

            Log.d(TAG, "Querying range: " + start + " to " + end);

            List<HealthRecord> records = database.healthRecordDao().getRecordsByTimeRange(start, end);

            MatrixCursor cursor = new MatrixCursor(
                    new String[]{"id", "time", "steps", "heartrate", "bloodoxygen", "unix"}
            );

            for (HealthRecord record : records) {
                cursor.addRow(new Object[]{
                        record.getId(),
                        record.getTime(),
                        record.getSteps(),
                        record.getHeartrate(),
                        record.getBloodoxygen(),
                        record.getUnix()
                });
            }

            Log.d(TAG, "Returned " + records.size() + " records");
            return cursor;

        } catch (NumberFormatException e) {
            Log.e(TAG, "Invalid timestamp format in URI", e);
            return null;
        }
    }

    /**
     * Query today's total steps
     * URI: content://com.ailife.betterhealth.provider/today/steps
     */
    private Cursor queryTodaySteps() {
        long start = TimeUtil.getStartOfDayTimestamp();
        long end = System.currentTimeMillis() / 1000L;

        Integer total = database.healthRecordDao().getTotalSteps(start, end);
        int totalSteps = (total != null) ? total : 0;

        Log.d(TAG, "Today's total steps: " + totalSteps);

        MatrixCursor cursor = new MatrixCursor(new String[]{"total_steps"});
        cursor.addRow(new Object[]{totalSteps});
        return cursor;
    }

    /**
     * Query last heart rate measurement for today
     * URI: content://com.ailife.betterhealth.provider/last/heartrate
     */
    private Cursor queryLastHeartRate() {
        long start = TimeUtil.getStartOfDayTimestamp();
        long end = System.currentTimeMillis() / 1000L;

        HealthRecord record = database.healthRecordDao().getLastHeartRate(start, end);

        MatrixCursor cursor = new MatrixCursor(new String[]{"heartrate", "unix"});
        if (record != null) {
            cursor.addRow(new Object[]{record.getHeartrate(), record.getUnix()});
            Log.d(TAG, "Last heart rate: " + record.getHeartrate());
        } else {
            cursor.addRow(new Object[]{0, 0});
            Log.d(TAG, "No heart rate data found");
        }
        return cursor;
    }

    /**
     * Query last blood oxygen measurement for today
     * URI: content://com.ailife.betterhealth.provider/last/oxygen
     */
    private Cursor queryLastOxygen() {
        long start = TimeUtil.getStartOfDayTimestamp();
        long end = System.currentTimeMillis() / 1000L;

        HealthRecord record = database.healthRecordDao().getLastBloodOxygen(start, end);

        MatrixCursor cursor = new MatrixCursor(new String[]{"bloodoxygen", "unix"});
        if (record != null) {
            cursor.addRow(new Object[]{record.getBloodoxygen(), record.getUnix()});
            Log.d(TAG, "Last blood oxygen: " + record.getBloodoxygen());
        } else {
            cursor.addRow(new Object[]{0, 0});
            Log.d(TAG, "No blood oxygen data found");
        }
        return cursor;
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        // Check if write is enabled
        if (!prefs.getBoolean("settingContentProviderWriteEnabled", false)) {
            Log.w(TAG, "ContentProvider write access denied");
            return null;
        }

        if (values == null) {
            return null;
        }

        HealthRecord record = new HealthRecord(
                0, // id (auto-generated)
                values.getAsString("time"),
                values.getAsInteger("steps"),
                values.getAsInteger("heartrate"),
                values.getAsInteger("bloodoxygen"),
                values.getAsLong("unix")
        );

        long id = database.healthRecordDao().insert(record);

        if (getContext() != null) {
            getContext().getContentResolver().notifyChange(uri, null);
        }

        return ContentUris.withAppendedId(CONTENT_URI, id);
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        // Health records are immutable - no updates allowed
        Log.w(TAG, "Update operation not supported");
        return 0;
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        // Delete operation not supported for security
        Log.w(TAG, "Delete operation not supported");
        return 0;
    }

    @Override
    public String getType(Uri uri) {
        int match = uriMatcher.match(uri);
        switch (match) {
            case RECORDS:
            case RECORDS_RANGE:
                return "vnd.android.cursor.dir/vnd." + AUTHORITY + ".records";
            case RECORDS_ID:
                return "vnd.android.cursor.item/vnd." + AUTHORITY + ".record";
            case TODAY_STEPS:
            case LAST_HEARTRATE:
            case LAST_OXYGEN:
                return "vnd.android.cursor.item/vnd." + AUTHORITY + ".stat";
            default:
                return null;
        }
    }
}
