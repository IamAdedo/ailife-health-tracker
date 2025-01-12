package com.ailife.betterhealth;


import android.content.SharedPreferences;
import android.os.Bundle;

import androidx.fragment.app.Fragment;
import androidx.preference.PreferenceManager;


import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.Toast;

import com.smart.cc.stepcounter.PEDOMETERALG;



public class SensorFragment extends Fragment {
    Button btoxygen;
    Button bthr;
    Button btpressure;
    Button btpedometer;
    Button btstop;



    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);



    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View rootView = inflater.inflate(R.layout.fragment_sensor, container, false);
        // Inflate the layout for this fragment
        btoxygen = (Button) rootView.findViewById(R.id.oxygenbutton);
        bthr = (Button) rootView.findViewById(R.id.hrbutton);
        btpressure = (Button) rootView.findViewById(R.id.pressurebutton);
        btpedometer = (Button) rootView.findViewById(R.id.pedometerbutton);
        btstop = (Button) rootView.findViewById(R.id.stopbutton);

        SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(getContext());

        btoxygen.setOnClickListener(new View.OnClickListener() {
            @Override

            public void onClick(View view) {
                OpticalSensorManager.getInstance().stop();
                if(!sp.getBoolean("settingDwHeart",true)){
                    Toast.makeText(getContext(), getText(R.string.compatibility_not_supported), Toast.LENGTH_SHORT).show();
                    return;
                }
                Toast.makeText(getContext(), getText(R.string.test_blood_oxygen), Toast.LENGTH_SHORT).show();
                OpticalSensorManager.getInstance().start(getContext(),MeasureType.Measure_BloodOxygen, new HealthMeasureListener() {
                    @Override
                    public void onError(int i) {
                        if (i == 1) {
                            btoxygen.setText(getText(R.string.button_error));
                        } else {
                            btoxygen.setText(getText(R.string.button_measuring));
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
                        //btoxygen.setText(getText(R.string.button_oxygen));
                    }
                })
                ;}
        });
        bthr.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                OpticalSensorManager.getInstance().stop();
                Toast.makeText(getContext(), getText(R.string.test_hear_rate), Toast.LENGTH_SHORT).show();
                OpticalSensorManager.getInstance().start(getContext(), sp.getBoolean("settingDwHeart",true) ? MeasureType.Measure_HeartRate : MeasureType.Measure_HeartRate_Compatibility, new HealthMeasureListener() {
                    @Override
                    public void onError(int i) {
                        if(i == 1) {
                            bthr.setText(getText(R.string.button_error));
                        }else{
                            bthr.setText(getText(R.string.button_measuring));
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
                        //bthr.setText(getText(R.string.button_hr));
                    }
                })
                ;}
        });
        btpressure.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                OpticalSensorManager.getInstance().stop();
                if(!sp.getBoolean("settingDwHeart",true)){
                    Toast.makeText(getContext(), getText(R.string.compatibility_not_supported), Toast.LENGTH_SHORT).show();
                    return;
                }
                Toast.makeText(getContext(), getText(R.string.test_blood_pressure), Toast.LENGTH_SHORT).show();
                OpticalSensorManager.getInstance().start(getContext(),MeasureType.Measure_BloodPressure, new HealthMeasureListener() {
                    @Override
                    public void onError(int i) {
                        if(i == 1) {
                            btpressure.setText(getText(R.string.button_error));
                        }else{
                            btpressure.setText(getText(R.string.button_measuring));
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
                        //btpressure.setText(getText(R.string.button_blood_pressure));
                    }
                })
                ;}
        });
        btpedometer.setOnClickListener(new View.OnClickListener() {
            @Override

            public void onClick(View view) {
                btpedometer.setText(PEDOMETERALG.getSteps(getContext())+" step");
                ;}
        });
        btstop.setOnClickListener(new View.OnClickListener() {
            @Override

            public void onClick(View view) {
                OpticalSensorManager.getInstance().stop();
                ;}
        });

        return rootView;
    }


}