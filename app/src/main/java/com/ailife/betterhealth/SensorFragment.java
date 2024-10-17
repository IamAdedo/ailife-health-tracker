package com.ailife.betterhealth;

import static androidx.core.content.ContextCompat.getSystemService;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.hardware.Sensor;
import android.hardware.SensorManager;
import android.net.Uri;
import android.os.Bundle;
import android.Manifest;
import android.provider.Settings;

import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import android.os.PowerManager;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import com.smart.cc.stepcounter.PEDOMETERALG;

import java.util.List;


public class SensorFragment extends Fragment {
    Button btoxygen;
    Button bthr;
    Button btpressure;
    Button btpedometer;
    Button btstop;
    Button btok;
    Button btmode;
    TextView textview;
    EditText editText;
    Fragment fragment;



    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);



    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View rootView = inflater.inflate(R.layout.fragment_sensor, container, false);
        // Inflate the layout for this fragment
        SensorManager sensorManager = (SensorManager) getContext().getSystemService(Context.SENSOR_SERVICE);
        btoxygen = (Button) rootView.findViewById(R.id.oxygenbutton);
        bthr = (Button) rootView.findViewById(R.id.hrbutton);
        btpressure = (Button) rootView.findViewById(R.id.pressurebutton);
        btpedometer = (Button) rootView.findViewById(R.id.pedometerbutton);
        btstop = (Button) rootView.findViewById(R.id.stopbutton);
        btok = (Button) rootView.findViewById(R.id.okbutton);
        btmode = (Button) rootView.findViewById(R.id.modebutton);
        textview = (TextView) rootView.findViewById(R.id.textView);
        editText = (EditText) rootView.findViewById(R.id.editText);

        List<Sensor> stepSensor2 = sensorManager.getSensorList(Sensor.TYPE_ALL);
        textview.setText("sensor list:"+ stepSensor2);
        if(!(PEDOMETERALG.enable()>0)){
            Toast.makeText(getContext(), "pedometer unavailable", Toast.LENGTH_LONG).show();
        }
        RequestPermission();
        Logger.getInstance().createFile(getContext());
        restoreUI();

        btoxygen.setOnClickListener(new View.OnClickListener() {
            @Override

            public void onClick(View view) {
                Toast.makeText(getContext(), "test blood oxygen", Toast.LENGTH_SHORT).show();
                OpticalSensorManager.getInstance().start(getContext(),MeasureType.Measure_BloodOxygen, new HealthMeasureListener() {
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
                Toast.makeText(getContext(), "test heart rate", Toast.LENGTH_SHORT).show();
                OpticalSensorManager.getInstance().start(getContext(),MeasureType.Measure_HeartRate, new HealthMeasureListener() {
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
                Toast.makeText(getContext(), "test blood pressure", Toast.LENGTH_SHORT).show();
                OpticalSensorManager.getInstance().start(getContext(),MeasureType.Measure_BloodPressure, new HealthMeasureListener() {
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
                com.ailife.betterhealth.Settings.getInstance().saveSettings(getContext());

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
                com.ailife.betterhealth.Settings.getInstance().saveSettings(getContext());
                ;}
        });

        return rootView;
    }
    public void RequestPermission(){
        if (ContextCompat.checkSelfPermission(getContext(), Manifest.permission.BODY_SENSORS) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(getActivity(), new String[]{Manifest.permission.BODY_SENSORS}, 1);
        }
        Intent intent = new Intent();
        String packageName = getActivity().getPackageName();
        PowerManager pm = (PowerManager) getContext().getSystemService(Context.POWER_SERVICE);
        if (!pm.isIgnoringBatteryOptimizations(packageName)) {
            intent.setAction(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
            intent.setData(Uri.parse("package:" + packageName));
            startActivity(intent);
        }
    }
    private void restoreUI(){
        com.ailife.betterhealth.Settings.getInstance().restoreSettings(getContext());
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
}