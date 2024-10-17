package com.ailife.betterhealth;

import androidx.appcompat.app.AppCompatActivity;
import androidx.preference.PreferenceManager;
import androidx.viewpager2.widget.ViewPager2;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;

import com.google.android.material.tabs.TabLayout;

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
        if(sp.getBoolean("settingAutoUpdateEnabled", false)){
            OTAManager otaManager = new OTAManager(this);
            otaManager.checkUpdate(false);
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
