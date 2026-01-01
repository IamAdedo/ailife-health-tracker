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
import com.ailife.betterhealth.database.JsonDatabaseMigrator;
import com.ailife.betterhealth.database.MigrationDialog;

public class MainActivity extends AppCompatActivity {

    ViewPager2 viewpager;
    TabLayout tabLayout;
    MyViewPagerAdapter myViewPagerAdapter;
    private static final String TAG = MainActivity.class.getSimpleName();
    private static long lastServiceStartTime = 0;
    private static final long SERVICE_START_COOLDOWN = 1000; // 1 second
    private android.os.Handler serviceHandler = new android.os.Handler();
    private Runnable stopServiceRunnable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Check if migration is needed and show blocking dialog
        JsonDatabaseMigrator migrator = new JsonDatabaseMigrator(this);
        if (migrator.isMigrationNeeded()) {
            // Show migration dialog - this will block until migration completes
            MigrationDialog migrationDialog = new MigrationDialog(this);
            migrationDialog.showAndMigrate(new MigrationDialog.MigrationCallback() {
                @Override
                public void onMigrationComplete() {
                    // Migration successful, continue with app initialization
                    initializeApp();
                }

                @Override
                public void onMigrationFailed() {
                    // Migration failed - user will see retry button in dialog
                    // Do nothing here, dialog handles retry
                }
            });
            return; // Don't continue initialization until migration completes
        }

        // No migration needed, proceed normally
        initializeApp();
    }

    private void initializeApp() {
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
        OTAManager2 otaManager = new OTAManager2(this);
        otaManager.checkUpdate(false);

        RequestPermission();
        HWlayer hwlayer = HWlayer.getInstance(this);
        hwlayer.showAutoConfigDialog(this);

        Logger.getInstance(getApplicationContext()).createFile(getApplicationContext());
    }

    @Override
    public void onResume() {
        super.onResume();

        SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(this);
        long abnormalStopTime = sp.getLong("service_abnormal_stop_time", 0);
        if (abnormalStopTime > 0) {
            java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss",
                    java.util.Locale.getDefault());
            String dateString = sdf.format(new java.util.Date(abnormalStopTime));
            String message = getString(R.string.service_stopped_abnormally, dateString);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                message += getExitReason();
            }

            new android.app.AlertDialog.Builder(this)
                    .setTitle(getString(R.string.warning_title))
                    .setMessage(message)
                    .setPositiveButton(getString(R.string.dialog_ok), null)
                    .show();

            android.util.Log.w(TAG, "Showing abnormal stop warning: " + dateString);
            sp.edit().remove("service_abnormal_stop_time").apply();
            sp.edit().remove("service_last_alive_time").apply(); // Clear heartbeat too
        } else {
            // Check for force kill / crash using heartbeat
            long lastAliveTime = sp.getLong("service_last_alive_time", 0);
            if (lastAliveTime > 0 && !SensorService.isRunning()) {
                java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss",
                        java.util.Locale.getDefault());
                String dateString = sdf.format(new java.util.Date(lastAliveTime));
                String message = getString(R.string.service_crashed_warning, dateString);

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    message += getExitReason();
                }

                new android.app.AlertDialog.Builder(this)
                        .setTitle(getString(R.string.warning_title))
                        .setMessage(message)
                        .setPositiveButton(getString(R.string.dialog_ok), null)
                        .show();
                android.util.Log.w(TAG, "Showing crash warning (heartbeat detection): " + dateString);
                sp.edit().remove("service_last_alive_time").apply();
            }
        }

        // Delay stopping the service to avoid RemoteServiceException
        // if it was just started in onPause and hasn't called startForeground yet
        stopServiceRunnable = new Runnable() {
            @Override
            public void run() {
                Intent stopIntent = new Intent(MainActivity.this, SensorService.class);
                stopIntent.putExtra("intentional_stop", true);
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    startForegroundService(stopIntent);
                } else {
                    startService(stopIntent);
                }
            }
        };
        serviceHandler.postDelayed(stopServiceRunnable, 2000);
    }

    @Override
    public void onPause() {
        super.onPause();
        if (serviceHandler != null && stopServiceRunnable != null) {
            serviceHandler.removeCallbacks(stopServiceRunnable);
        }
    }

    @Override
    public void onStop() {
        SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(this);
        long currentTime = System.currentTimeMillis();
        if (sp.getBoolean("settingBackgroundEnabled", false) &&
                !SensorService.isRunning() &&
                (currentTime - lastServiceStartTime) > SERVICE_START_COOLDOWN) {
            lastServiceStartTime = currentTime;
            ServiceUtil.startForegroundServiceCompat(MainActivity.this,
                    new Intent(MainActivity.this, SensorService.class));
        }
        super.onStop();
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

    private String getExitReason() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            android.app.ActivityManager am = (android.app.ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
            java.util.List<android.app.ApplicationExitInfo> exitReasons = am.getHistoricalProcessExitReasons(
                    getPackageName(), 0, 1);
            if (!exitReasons.isEmpty()) {
                android.app.ApplicationExitInfo info = exitReasons.get(0);
                java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss",
                        java.util.Locale.getDefault());
                return getString(R.string.service_exit_info,
                        info.getReason(),
                        info.getDescription() != null ? info.getDescription() : "N/A",
                        sdf.format(new java.util.Date(info.getTimestamp())));
            }
        }
        return "";
    }
}
