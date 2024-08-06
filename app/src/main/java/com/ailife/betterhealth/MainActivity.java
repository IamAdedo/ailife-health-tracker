package com.ailife.betterhealth;

import androidx.appcompat.app.AppCompatActivity;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import com.smart.cc.stepcounter.PEDOMETERALG;

import java.util.List;


public class MainActivity extends AppCompatActivity {

    Button btoxygen;
    Button bthr;
    Button btpedometer;
    Button btstop;
    TextView textview;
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
        btoxygen.setOnClickListener(new View.OnClickListener() {
            @Override

            public void onClick(View view) {
                Toast.makeText(getApplicationContext(), "test blood oxygen", Toast.LENGTH_SHORT).show();
                OxygenManager.getInstance().start(getApplicationContext(),false, new HealthMeasureListener() {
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
                OxygenManager.getInstance().start(getApplicationContext(),true, new HealthMeasureListener() {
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
                ;}
        });
        btstop.setOnClickListener(new View.OnClickListener() {
            @Override

            public void onClick(View view) {
                OxygenManager.getInstance().stop();
                ;}
        });
    }
}
