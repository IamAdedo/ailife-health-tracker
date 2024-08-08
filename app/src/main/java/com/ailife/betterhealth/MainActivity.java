package com.ailife.betterhealth;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.hardware.Sensor;
import android.hardware.SensorManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import android.Manifest;
import com.smart.cc.stepcounter.PEDOMETERALG;

import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.io.File;

public class MainActivity extends AppCompatActivity {

    Button btoxygen;
    Button bthr;
    Button btpedometer;
    Button btstop;
    TextView textview;
    private static final String TAG = MainActivity.class.getSimpleName();
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        SensorManager sensorManager = (SensorManager) this.getSystemService(Context.SENSOR_SERVICE);
        btoxygen = (Button) findViewById(R.id.oxygenbutton);
        bthr = (Button) findViewById(R.id.hrbutton);
        btpedometer = (Button) findViewById(R.id.pedometerbutton);
        btstop = (Button) findViewById(R.id.stopbutton);
        textview = (TextView) findViewById(R.id.textView);
        Sensor stepSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER);
        List<Sensor> stepSensor2 = sensorManager.getSensorList(Sensor.TYPE_ALL);
        Sensor hrSensor = sensorManager.getDefaultSensor(65599);
        Sensor oxygenSensor = sensorManager.getDefaultSensor(65596);
        textview.setText("default step sensor:"+ stepSensor+"\n DW sensor list:"+ stepSensor2+"\n heart rate sensor:"+ hrSensor+"\n blood oxygen sensor:"+ oxygenSensor);
        if(!(PEDOMETERALG.enable()>0)){
            Toast.makeText(getApplicationContext(), "pedometer unavailable", Toast.LENGTH_LONG).show();
        }
        RequestPermission();
        StartBackgroundLogger(5216,1);
        File file = new File(getExternalFilesDir(null).getAbsolutePath()+"/log.txt");
        if (!file.exists()) {
            try {
                file.createNewFile();
            } catch (IOException ioe) {
                ioe.printStackTrace();
            }
        }
        try {
            FileOutputStream fileOutputStream = new FileOutputStream(file);
            OutputStreamWriter writer = new OutputStreamWriter(fileOutputStream);
            writer.append("start app");
            writer.close();
            fileOutputStream.close();
        } catch (FileNotFoundException e) {
            e.printStackTrace();
        } catch (IOException e) {
            e.printStackTrace();
        }


        btoxygen.setOnClickListener(new View.OnClickListener() {
            @Override

            public void onClick(View view) {
                Toast.makeText(getApplicationContext(), "test blood oxygen", Toast.LENGTH_SHORT).show();
                OxygenManager.getInstance().start(getApplicationContext(),MeasureType.Measure_BloodOxygen, new HealthMeasureListener() {
                    @Override
                    public void onError(int i) {
                        if (i == 1) {
                            btoxygen.setText("error");
                        } else {
                            btoxygen.setText("measuring");
                        }
                    }

                    @Override
                    public void onHealthMeasure(int i) {
                        btoxygen.setText(i+"");

                    }

                    @Override
                    public void onstart() {

                    }

                    @Override
                    public void onstop() {
                        btoxygen.setText("blood oxygen");
                    }
                })
            ;}
        });
        bthr.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Toast.makeText(getApplicationContext(), "test heart rate", Toast.LENGTH_SHORT).show();
                OxygenManager.getInstance().start(getApplicationContext(),MeasureType.Measure_HeartRate, new HealthMeasureListener() {
                    @Override
                    public void onError(int i) {
                        if(i == 1) {
                            bthr.setText("error");
                        }else{
                            bthr.setText("measuring");
                        }
                    }

                    @Override
                    public void onHealthMeasure(int i) {
                        bthr.setText(i+"");

                    }

                    @Override
                    public void onstart() {

                    }

                    @Override
                    public void onstop() {
                        bthr.setText("heart rate");
                    }
                })
                ;}
        });
        btpedometer.setOnClickListener(new View.OnClickListener() {
            @Override

            public void onClick(View view) {
                btpedometer.setText(PEDOMETERALG.getSteps()+"step");
                getApplicationContext().startService(new Intent(getApplicationContext(), BackgroundLoggerService.class));
                ;}
        });
        btstop.setOnClickListener(new View.OnClickListener() {
            @Override

            public void onClick(View view) {
                OxygenManager.getInstance().stop();
                ;}
        });
    }
    public void RequestPermission(){
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.BODY_SENSORS) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.BODY_SENSORS}, 1);
        }
        Intent intent = new Intent();
        String packageName = getPackageName();
        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        if (!pm.isIgnoringBatteryOptimizations(packageName)) {
            intent.setAction(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
            intent.setData(Uri.parse("package:" + packageName));
            startActivity(intent);
        }
    }
    public void StartBackgroundLogger(int id, int interval){
        final JobScheduler jobScheduler = (JobScheduler) getSystemService(
                Context.JOB_SCHEDULER_SERVICE);
        final ComponentName name = new ComponentName(this, BackgroundLoggerService.class);
        final JobInfo jobInfo = new JobInfo.Builder(id, name)
                .setPeriodic(TimeUnit.MINUTES.toMillis(interval),30000)
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setPersisted(true)
                .build();
        final int result = jobScheduler.schedule(jobInfo);
        if (result == JobScheduler.RESULT_SUCCESS) {
            Log.d(TAG, "Scheduled job successfully!");
        }
    }
    public void StopBackgroundLogger(){
        final JobScheduler jobScheduler = (JobScheduler) getSystemService(
                Context.JOB_SCHEDULER_SERVICE);
        jobScheduler.cancel(5216);
    }
}
