package com.ailife.betterhealth;


import android.app.Service;
import android.app.job.JobParameters;
import android.app.job.JobService;
import android.content.Intent;
import android.os.IBinder;
import android.util.Log;

import androidx.annotation.Nullable;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
public class BackgroundLoggerService extends JobService {

    private static final String TAG = BackgroundLoggerService.class.getSimpleName();
    @Override
    public boolean onStartJob(JobParameters params) {
        Log.d(TAG, "background service started");
        OxygenManager.getInstance().start(this, MeasureType.Measure_HeartRate, new HealthMeasureListener() {
            @Override
            public void onError(int i) {
                if(i>0){
                    Log.d(TAG, "on sensor error");
                }
            }

            @Override
            public void onHealthMeasure(int i) {
                if(i != 0){
                    Log.d(TAG, " got heartrate:"+i );
                    OxygenManager.getInstance().stop();
                    File file = new File(getFilesDir().getAbsolutePath());
                    try {
                        FileOutputStream fileOutputStream = new FileOutputStream(file);
                        OutputStreamWriter writer = new OutputStreamWriter(fileOutputStream);
                        SimpleDateFormat sdf = new SimpleDateFormat("HH:mm:ss");
                        writer.append("\ngot heartrate:"+i+", time:"+sdf.format(new Date()));
                        writer.close();
                        fileOutputStream.close();
                    } catch (FileNotFoundException e) {
                        e.printStackTrace();
                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                    Log.d(TAG, "background service stopped");
                    jobFinished(params, true);
                    stopSelf();
                }
            }

            @Override
            public void onstart() {

            }

            @Override
            public void onstop() {

            }
        });
        return true;
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        OxygenManager.getInstance().stop();
        Log.d(TAG, "background service stopped");
        return true;
    }


}
