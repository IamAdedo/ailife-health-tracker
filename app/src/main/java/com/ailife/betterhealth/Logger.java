package com.ailife.betterhealth;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.util.Log;

import androidx.core.content.FileProvider;
import androidx.preference.PreferenceManager;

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

import java.lang.String;

public class Logger {
    private static Logger logger;
    private static final String TAG = Logger.class.getSimpleName();

    public void createFile(Context context) {
        File file = new File(context.getExternalFilesDir(null).getAbsolutePath() + "/log.json");
        if (!file.exists()) {
            try {
                file.createNewFile();
            } catch (IOException ioe) {
                ioe.printStackTrace();
            }
        }
    }

    private void LogFile(Context context, int steps, int hr, int oxygen) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        /*
        try{
            FileWriter fileWriter = new FileWriter(context.getExternalFilesDir(null).getAbsolutePath()+"/log.txt", true);
            fileWriter.write("\n"+data+", time:"+sdf.format(new Date()));
            fileWriter.close();
        }catch(IOException e){
            e.printStackTrace();
        }

         */
        File fileJson = new File(context.getExternalFilesDir(null).getAbsolutePath()+"/log.json");

        String strFileJson = null;
        try {
            strFileJson = getStringFromFile(fileJson.toString());
        } catch (Exception e) {
            e.printStackTrace();
        }
        if(strFileJson.isEmpty()){
            strFileJson=new JSONArray().toString();
        }
        JSONArray jsonarr = null;
        try {
            jsonarr = new JSONArray(strFileJson);
        } catch (JSONException e) {
            e.printStackTrace();
        }
        JSONObject newlog = new JSONObject();
        long unixtime = System.currentTimeMillis() / 1000L;
        try {
            newlog.put("time",sdf.format(new Date()));
            newlog.put("steps",steps);
            newlog.put("heartrate",hr);
            newlog.put("bloodoxygen",oxygen);
            newlog.put("unix", unixtime);
        } catch (JSONException e) {
            e.printStackTrace();
        }
        if (jsonarr != null) {
            jsonarr.put(newlog);
        }
        try {
            writeJsonFile(fileJson, jsonarr.toString(4));
        } catch (JSONException e) {
            e.printStackTrace();
        }
        Log.d(TAG, "logged data");
    }


    public void Log(Context context, int steps, int hr, int oxygen) {
        LogFile(context, steps, hr, oxygen);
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

    public static Logger getInstance() {
        if (logger == null) {
            synchronized (Logger.class) {
                if (logger == null) {
                    logger = new Logger();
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
        ArrayList<JSONObject> arraylist = new ArrayList<JSONObject>();

        File fileJson = new File(context.getExternalFilesDir(null).getAbsolutePath()+"/log.json");
        String strFileJson = null;
        try {
            strFileJson = getStringFromFile(fileJson.toString());
        } catch (Exception e) {
            e.printStackTrace();
        }
        if(strFileJson.isEmpty()){
            strFileJson=new JSONArray().toString();
        }
        JSONArray jsonarr = null;
        try {
            jsonarr = new JSONArray(strFileJson);
        } catch (JSONException e) {
            e.printStackTrace();
        }
        if(jsonarr == null||jsonarr.length()==0){
            return new ArrayList<JSONObject>();
        }
        for (int i=jsonarr.length()-1;i>=0;i--){
            JSONObject workingobj = null;
            try {
                workingobj = jsonarr.getJSONObject(i);
            } catch (JSONException e) {
                e.printStackTrace();
            }
            if(workingobj.optLong("unix")>end){
                continue;
            }
            if(workingobj.optLong("unix")<start){
                break;
            }
            arraylist.add(workingobj);
        }

        Collections.reverse(arraylist);
        return arraylist;

    }


    public void OpenFile(Context context){
        File file = new File(context.getExternalFilesDir(null).getAbsolutePath() + "/log.json");
        Intent intent = new Intent(Intent.ACTION_VIEW);
        Uri uri = FileProvider.getUriForFile(context, context.getApplicationContext().getPackageName() + ".provider", file);
        intent.setDataAndType(uri, "text/plain");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        context.startActivity(intent);
        Log.d(TAG, "file opened");
    }


}