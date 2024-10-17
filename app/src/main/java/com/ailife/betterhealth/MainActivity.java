package com.ailife.betterhealth;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.widget.ViewPager2;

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
import android.widget.TableLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.Manifest;

import com.google.android.material.tabs.TabLayout;
import com.smart.cc.stepcounter.PEDOMETERALG;

import java.util.List;

public class MainActivity extends AppCompatActivity {


    ViewPager2 viewpager;
    TabLayout tabLayout;
    MyViewPagerAdapter myViewPagerAdapter;
    private static final String TAG = MainActivity.class.getSimpleName();
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        viewpager = findViewById(R.id.viewpager);
        tabLayout = findViewById(R.id.tab);
        myViewPagerAdapter = new MyViewPagerAdapter(this);
        viewpager.setAdapter(myViewPagerAdapter);

        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener(){


            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                viewpager.setCurrentItem(tab.getPosition());
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {

            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {

            }
        });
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
