package com.ailife.betterhealth;

import android.content.Context;
import android.util.Log;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.text.SimpleDateFormat;
import java.util.Date;

public class Logger {
    private static Logger logger;
    private static final String TAG = Logger.class.getSimpleName();

    public void createFile(Context context){
        File file = new File(context.getExternalFilesDir(null).getAbsolutePath()+"/log.txt");
        if (!file.exists()) {
            try {
                file.createNewFile();
            } catch (IOException ioe) {
                ioe.printStackTrace();
            }
        }
    }
    public void Log(Context context, String data){
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        /*
        FileOutputStream fOut = null;
        File file = new File(context.getExternalFilesDir(null).getAbsolutePath()+"/log.txt");
        try {
            fOut = new FileOutputStream(file);
        } catch (FileNotFoundException e) {
            e.printStackTrace();
        }
        OutputStreamWriter osw = new OutputStreamWriter(fOut);
        try {
            osw.append("\nheart rate:"+data+", time:"+sdf.format(new Date()));
            osw.flush();
            osw.close();
            fOut.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
        */
        try{
            FileWriter fileWriter = new FileWriter(context.getExternalFilesDir(null).getAbsolutePath()+"/log.txt", true);
            fileWriter.write("\nheart rate:"+data+", time:"+sdf.format(new Date()));
            fileWriter.close();
        }catch(IOException e){
            e.printStackTrace();
        }
        Log.d(TAG, "logged data");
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
}
