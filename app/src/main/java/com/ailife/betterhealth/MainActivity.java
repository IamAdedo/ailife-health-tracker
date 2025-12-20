package com.ailife.betterhealth;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.preference.PreferenceManager;
import androidx.viewpager.widget.ViewPager;
import androidx.viewpager2.widget.ViewPager2;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.view.View;
import android.widget.Toast;

import com.google.android.material.tabs.TabLayout;
import com.smart.cc.stepcounter.PEDOMETERALG;

public class MainActivity extends AppCompatActivity {

    ViewPager2 viewpager;
    TabLayout tabLayout;
    MyViewPagerAdapter myViewPagerAdapter;
    private static final String TAG = MainActivity.class.getSimpleName();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(this);
        viewpager = findViewById(R.id.viewpager);
        tabLayout = findViewById(R.id.tab);
        myViewPagerAdapter = new MyViewPagerAdapter(this);
        viewpager.setAdapter(myViewPagerAdapter);

        if (sp.getString("settingTheme", "0").equals("1")) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        } else if (sp.getString("settingTheme", "0").equals("2")) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        } else if (sp.getString("settingTheme", "0").equals("3")) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_AUTO_BATTERY);
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
        }

        viewpager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                tabLayout.getTabAt(position).select();
            }
        });

        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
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
        if (sp.getBoolean("settingAutoUpdateEnabled", false)) {
            OTAManager otaManager = new OTAManager(this);
            otaManager.checkUpdate(false);
        }

        RequestPermission();
        HWlayer hwlayer = HWlayer.getInstance(this);
        hwlayer.showAutoConfigDialog(this);

        Logger.getInstance().createFile(getApplicationContext());
    }

    @Override
    public void onResume() {
        super.onResume();
        stopService(new Intent(this, SensorService.class));
    }

    @Override
    public void onPause() {
        SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(this);
        if (sp.getBoolean("settingBackgroundEnabled", false)) {
            startService(new Intent(this, SensorService.class));
        }
        super.onPause();
    }

    public void RequestPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            if (ContextCompat.checkSelfPermission(this,
                    android.Manifest.permission.BODY_SENSORS) != PackageManager.PERMISSION_GRANTED ||
                    ContextCompat.checkSelfPermission(this,
                            android.Manifest.permission.ACTIVITY_RECOGNITION) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                        new String[] { Manifest.permission.BODY_SENSORS, Manifest.permission.ACTIVITY_RECOGNITION }, 1);
            }
        } else {
            if (ContextCompat.checkSelfPermission(this,
                    android.Manifest.permission.BODY_SENSORS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[] { Manifest.permission.BODY_SENSORS }, 1);
            }
        }
    }
}
