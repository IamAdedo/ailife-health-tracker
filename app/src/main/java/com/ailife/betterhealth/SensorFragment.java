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
                boolean worked = HWlayer.bloodoxygen(getContext(), new heartCallBack() {
                    @Override
                    public void onError() {
                        btoxygen.setText(getText(R.string.button_error));
                    }

                    @Override
                    public void onWait() {
                        btoxygen.setText(getText(R.string.button_measuring));
                    }

                    @Override
                    public void onInstaVal(int i, int j) {
                        btoxygen.setText(getText(R.string.button_measuring_value)+""+i);
                    }

                    @Override
                    public void onStableVal(int i, int j) {
                        btoxygen.setText(getText(R.string.button_oxygen)+": "+i);
                    }

                    @Override
                    public void onStop() {
                        //btoxygen.setText(getText(R.string.button_oxygen));
                    }

                    @Override
                    public void onGiveUp() {
                        btoxygen.setText(getText(R.string.button_not_warm));
                    }
                });
                if(!worked){
                    Toast.makeText(getContext(), getText(R.string.sensor_not_support), Toast.LENGTH_SHORT).show();
                }
            ;}
        });
        bthr.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                boolean worked = HWlayer.heartrate(getContext(), new heartCallBack() {
                    @Override
                    public void onError() {
                        bthr.setText(getText(R.string.button_error));
                    }

                    @Override
                    public void onWait() {
                        bthr.setText(getText(R.string.button_measuring));
                    }

                    @Override
                    public void onInstaVal(int i, int j) {
                        bthr.setText(getText(R.string.button_measuring_value)+""+i);
                    }

                    @Override
                    public void onStableVal(int i, int j) {
                        bthr.setText(getText(R.string.button_hr)+": "+i);
                    }

                    @Override
                    public void onStop() {
                        //bthr.setText(getText(R.string.button_hr));
                    }

                    @Override
                    public void onGiveUp() {
                        bthr.setText(getText(R.string.button_not_warm));
                    }
                });
                if(!worked){
                    Toast.makeText(getContext(), getText(R.string.sensor_not_support), Toast.LENGTH_SHORT).show();
                }
            ;}
        });
        btpressure.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                boolean worked = HWlayer.bloodpressure(getContext(), new heartCallBack() {
                    @Override
                    public void onError() {
                        btpressure.setText(getText(R.string.button_error));
                    }

                    @Override
                    public void onWait() {
                        btpressure.setText(getText(R.string.button_measuring));
                    }

                    @Override
                    public void onInstaVal(int i, int j) {
                        btpressure.setText(getText(R.string.button_measuring_value)+""+i+"/"+j);
                    }

                    @Override
                    public void onStableVal(int i, int j) {
                        btpressure.setText(getText(R.string.button_blood_pressure)+": "+i+"/"+j);
                    }

                    @Override
                    public void onStop() {
                        //btpressure.setText(getText(R.string.button_blood_pressure));
                    }

                    @Override
                    public void onGiveUp() {
                        btpressure.setText(getText(R.string.button_not_warm));
                    }
                });
                if(!worked){
                    Toast.makeText(getContext(), getText(R.string.sensor_not_support), Toast.LENGTH_SHORT).show();
                }
                ;}
        });
        btpedometer.setOnClickListener(new View.OnClickListener() {
            @Override

            public void onClick(View view) {
                btpedometer.setText(HWlayer.steps(getContext())+" step");
                ;}
        });
        btstop.setOnClickListener(new View.OnClickListener() {
            @Override

            public void onClick(View view) {
                HWlayer.stop(getContext());
                ;}
        });

        return rootView;
    }

    @Override
    public void onPause() {
        super.onPause();
        HWlayer.stop(getContext());
    }


}