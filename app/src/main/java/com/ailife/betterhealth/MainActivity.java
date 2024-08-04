package com.ailife.betterhealth;

import androidx.appcompat.app.AppCompatActivity;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

public class MainActivity extends AppCompatActivity {

    Button btoxygen;
    Button bthr;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        btoxygen = (Button) findViewById(R.id.oxygenbutton);
        bthr = (Button) findViewById(R.id.hrbutton);
        btoxygen.setOnClickListener(new View.OnClickListener() {
            @Override

            public void onClick(View view) {
                Toast.makeText(getApplicationContext(), "test blood oxygen", Toast.LENGTH_LONG).show();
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

                    }
                })
            ;}
        });
        bthr.setOnClickListener(new View.OnClickListener() {
            @Override

            public void onClick(View view) {
                Toast.makeText(getApplicationContext(), "test heart rate", Toast.LENGTH_LONG).show();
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

                    }
                })
                ;}
        });

    }
}
