package com.ailife.betterhealth;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.util.Log;

import androidx.core.content.FileProvider;
import androidx.preference.PreferenceManager;

import com.ailife.betterhealth.database.HealthDatabase;
import com.ailife.betterhealth.database.HealthRecord;
import com.ailife.betterhealth.healthConnect.HealthConnectManager;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;

import java.lang.String;

public class Logger {
    private static Logger logger;
    private static final String TAG = Logger.class.getSimpleName();
    private HealthDatabase database;

    public void createFile(Context context) {
        // Initialize database instead of creating JSON file
        if (database == null) {
            database = HealthDatabase.getInstance(context.getApplicationContext());
        }
        // Legacy method - no longer creates JSON file
        Log.d(TAG, "Database initialized");
    }

    private void LogDatabase(Context context, int steps, int hr, int oxygen) {
        // Write to database on background thread
        new Thread(() -> {
            try {
                if (database == null) {
                    database = HealthDatabase.getInstance(context.getApplicationContext());
                }

                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
                long unixtime = System.currentTimeMillis() / 1000L;

                HealthRecord record = new HealthRecord(
                        0, // id (auto-generated)
                        sdf.format(new Date()),
                        steps,
                        hr,
                        oxygen,
                        unixtime
                );

                long id = database.healthRecordDao().insert(record);
                Log.d(TAG, "Logged data to database, record ID: " + id);

            } catch (Exception e) {
                Log.e(TAG, "Failed to log to database", e);
            }
        }).start();
    }


    public void Log(Context context, int steps, int hr, int oxygen) {
        // Write to database (no longer writes to JSON)
        LogDatabase(context, steps, hr, oxygen);

        // HealthConnect sync (unchanged)
        SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(context);
        if(sp.getBoolean("settingHealthConnect", false)){
            if(steps!=0) {
                HealthConnectManager.insertSteps(context, steps);
            }
            if(hr!=0) {
                HealthConnectManager.insertHeartRate(context, hr);
            }
            if(oxygen!=0) {
                HealthConnectManager.insertBloodOxygen(context, oxygen);
            }
        }
    }

    public static Logger getInstance(Context context) {
        if (logger == null) {
            synchronized (Logger.class) {
                if (logger == null) {
                    logger = new Logger();
                    logger.database = HealthDatabase.getInstance(context.getApplicationContext());
                }
            }
        }
        return logger;
    }

    public static String getStringFromFile(String filePath) throws Exception {
        File fl = new File(filePath);
        FileInputStream fin = new FileInputStream(fl);
        String ret = convertStreamToString(fin);
        //Make sure you close all streams.
        fin.close();
        return ret;
    }

    public static String convertStreamToString(InputStream is) throws Exception {
        BufferedReader reader = new BufferedReader(new InputStreamReader(is));
        StringBuilder sb = new StringBuilder();
        String line = null;
        while ((line = reader.readLine()) != null) {
            sb.append(line).append("\n");
        }
        return sb.toString();
    }

    public static void writeJsonFile(File file, String json) {
        BufferedWriter bufferedWriter = null;
        try {

            if (!file.exists()) {
                Log.e("App", "file not exist");
                file.createNewFile();
            }

            FileWriter fileWriter = new FileWriter(file);
            bufferedWriter = new BufferedWriter(fileWriter);
            bufferedWriter.write(json);

        } catch (IOException e) {
            e.printStackTrace();
        } finally {
            try {
                if (bufferedWriter != null) {
                    bufferedWriter.close();
                }
            } catch (IOException ex) {
                ex.printStackTrace();
            }
        }
    }

    public ArrayList<JSONObject> readLog(Context context, long start, long end){
        // Read from database (no longer reads from JSON)
        ArrayList<JSONObject> arraylist = new ArrayList<JSONObject>();

        try {
            if (database == null) {
                database = HealthDatabase.getInstance(context.getApplicationContext());
            }

            List<HealthRecord> records = database.healthRecordDao().getRecordsByTimeRange(start, end);

            for (HealthRecord record : records) {
                JSONObject obj = new JSONObject();
                try {
                    obj.put("time", record.getTime());
                    obj.put("steps", record.getSteps());
                    obj.put("heartrate", record.getHeartrate());
                    obj.put("bloodoxygen", record.getBloodoxygen());
                    obj.put("unix", record.getUnix());
                    arraylist.add(obj);
                } catch (JSONException e) {
                    e.printStackTrace();
                }
            }

            Log.d(TAG, "Read " + arraylist.size() + " records from database");

        } catch (Exception e) {
            Log.e(TAG, "Failed to read from database", e);
        }

        return arraylist;
    }


    public void OpenFile(Context context){
        // Export database to JSON first, then open
        try {
            com.ailife.betterhealth.database.DataExporter exporter =
                new com.ailife.betterhealth.database.DataExporter(context);
            File file = exporter.exportToJson();

            if (file != null && file.exists()) {
                Intent intent = new Intent(Intent.ACTION_VIEW);
                Uri uri = FileProvider.getUriForFile(context,
                    context.getApplicationContext().getPackageName() + ".provider", file);
                intent.setDataAndType(uri, "text/plain");
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                context.startActivity(intent);
                Log.d(TAG, "Exported file opened: " + file.getAbsolutePath());
            } else {
                Log.e(TAG, "Failed to export database");
            }
        } catch (Exception e) {
            Log.e(TAG, "Error opening file", e);
        }
    }


}