package com.ailife.betterhealth;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import android.app.job.JobScheduler;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.hardware.Sensor;
import android.hardware.SensorManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import android.Manifest;
import com.smart.cc.stepcounter.PEDOMETERALG;

import java.util.List;

public class MainActivity extends AppCompatActivity {

    Button btoxygen;
    Button bthr;
    Button btpressure;
    Button btpedometer;
    Button btstop;
    Button btok;
    Button btmode;
    TextView textview;
    EditText editText;
    private static final String TAG = MainActivity.class.getSimpleName();
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        SensorManager sensorManager = (SensorManager) this.getSystemService(Context.SENSOR_SERVICE);
        btoxygen = (Button) findViewById(R.id.oxygenbutton);
        bthr = (Button) findViewById(R.id.hrbutton);
        btpressure = (Button) findViewById(R.id.pressurebutton);
        btpedometer = (Button) findViewById(R.id.pedometerbutton);
        btstop = (Button) findViewById(R.id.stopbutton);
        btok = (Button) findViewById(R.id.okbutton);
        btmode = (Button) findViewById(R.id.modebutton);
        textview = (TextView) findViewById(R.id.textView);
        editText = (EditText) findViewById(R.id.editText);
        List<Sensor> stepSensor2 = sensorManager.getSensorList(Sensor.TYPE_ALL);
        textview.setText("sensor list:"+ stepSensor2);
        if(!(PEDOMETERALG.enable()>0)){
            Toast.makeText(getApplicationContext(), "pedometer unavailable", Toast.LENGTH_LONG).show();
        }
        RequestPermission();
        Logger.getInstance().createFile(this);
        restoreUI();

        btoxygen.setOnClickListener(new View.OnClickListener() {
            @Override

            public void onClick(View view) {
                Toast.makeText(getApplicationContext(), "test blood oxygen", Toast.LENGTH_SHORT).show();
                OpticalSensorManager.getInstance().start(getApplicationContext(),MeasureType.Measure_BloodOxygen, new HealthMeasureListener() {
                    @Override
                    public void onError(int i) {
                        if (i == 1) {
                            btoxygen.setText("error");
                        } else {
                            btoxygen.setText("measuring");
                        }
                    }

                    @Override
                    public void onHealthMeasure(int i, int j) {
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
                OpticalSensorManager.getInstance().start(getApplicationContext(),MeasureType.Measure_HeartRate, new HealthMeasureListener() {
                    @Override
                    public void onError(int i) {
                        if(i == 1) {
                            bthr.setText("error");
                        }else{
                            bthr.setText("measuring");
                        }
                    }

                    @Override
                    public void onHealthMeasure(int i, int j) {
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
        btpressure.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Toast.makeText(getApplicationContext(), "test blood pressure", Toast.LENGTH_SHORT).show();
                OpticalSensorManager.getInstance().start(getApplicationContext(),MeasureType.Measure_BloodPressure, new HealthMeasureListener() {
                    @Override
                    public void onError(int i) {
                        if(i == 1) {
                            btpressure.setText("error");
                        }else{
                            btpressure.setText("measuring");
                        }
                    }

                    @Override
                    public void onHealthMeasure(int i, int j) {
                        btpressure.setText(i+"/"+j);

                    }

                    @Override
                    public void onstart() {

                    }

                    @Override
                    public void onstop() {
                        btpressure.setText("blood pressure");
                    }
                })
                ;}
        });
        btpedometer.setOnClickListener(new View.OnClickListener() {
            @Override

            public void onClick(View view) {
                btpedometer.setText(PEDOMETERALG.getSteps()+"step");
                ;}
        });
        btstop.setOnClickListener(new View.OnClickListener() {
            @Override

            public void onClick(View view) {
                OpticalSensorManager.getInstance().stop();
                ;}
        });
        btok.setOnClickListener(new View.OnClickListener() {
            @Override

            public void onClick(View view) {
                String text= editText.getText().toString();
                if(text.isEmpty()){
                    text="0";
                }
                int interval = Integer.parseInt(text);
                if(interval<=0){
                    com.ailife.betterhealth.Settings.getInstance().setBackgroundEnable(false);
                }else{
                    com.ailife.betterhealth.Settings.getInstance().setBackgroundEnable(true);
                    com.ailife.betterhealth.Settings.getInstance().setInterval(interval);
                }
                com.ailife.betterhealth.Settings.getInstance().saveSettings(getApplicationContext());

                ;}
        });
        btmode.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                int mode= com.ailife.betterhealth.Settings.getInstance().getMode();
                if(mode>=3){
                    mode=1;
                }else{
                    mode++;
                }
                switch (mode){
                    case 1:
                        btmode.setText("step");
                        break;
                    case 2:
                        btmode.setText("step+hr");
                        break;
                    case 3:
                        btmode.setText("step+hr+oxygen");
                        break;
                }
                com.ailife.betterhealth.Settings.getInstance().setMode(mode);
                com.ailife.betterhealth.Settings.getInstance().saveSettings(getApplicationContext());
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
    private void restoreUI(){
        com.ailife.betterhealth.Settings.getInstance().restoreSettings(this);
        if(com.ailife.betterhealth.Settings.getInstance().getBackgroundEnable()) {
            editText.setText(com.ailife.betterhealth.Settings.getInstance().getInterval()+"");
        }else{
            editText.setText("0");
        }
        switch (com.ailife.betterhealth.Settings.getInstance().getMode()){
            case 1:
                btmode.setText("step");
                break;
            case 2:
                btmode.setText("step+hr");
                break;
            case 3:
                btmode.setText("step+hr+oxygen");
                break;
        }
    }


    @Override
    public void onResume() {
        super.onResume();
        stopService(new Intent(this, SensorService.class));
    }
    @Override
    public void onPause() {
        if(com.ailife.betterhealth.Settings.getInstance().getBackgroundEnable()) {
            startService(new Intent(this, SensorService.class));
        }
        super.onPause();
    }
}
