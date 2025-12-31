package com.ailife.betterhealth;

import static androidx.core.app.ActivityCompat.recreate;

import android.Manifest;
import android.app.AlarmManager;
import android.content.ActivityNotFoundException;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.hardware.Sensor;
import android.hardware.SensorManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.SwitchPreferenceCompat;

import com.ailife.betterhealth.api.APIReceiver;
import com.ailife.betterhealth.healthConnect.HealthConnectManager;
import com.ailife.betterhealth.healthConnect.HealthPermissionCallback;

import java.util.List;

public class SettingsFragment extends PreferenceFragmentCompat {

    private BroadcastReceiver receiver;

    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        setPreferencesFromResource(R.xml.root_preferences, rootKey);
        PackageInfo pInfo = null;
        try {
            pInfo = getContext().getPackageManager().getPackageInfo(getContext().getPackageName(), 0);
        } catch (PackageManager.NameNotFoundException e) {
            e.printStackTrace();
        }
        Preference pref = findPreference("version");
        pref.setSummary(pInfo.versionName);

        final Preference theme = findPreference("settingTheme");
        if (theme != null) {
            theme.setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
                @Override
                public boolean onPreferenceChange(Preference preference, Object newVal) {
                    final String value = (String) newVal;
                    if (value.equals("1")) {
                        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
                    } else if (value.equals("2")) {
                        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
                    } else if (value.equals("3")) {
                        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_AUTO_BATTERY);
                    } else {
                        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
                    }
                    recreate(getActivity());
                    return true;
                }
            });
        }

        final Preference reset = findPreference("settingResetSensor");
        if (reset != null) {
            reset.setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
                @Override
                public boolean onPreferenceChange(Preference preference, Object newVal) {
                    final boolean value = (boolean) newVal;
                    if (value) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            AlarmManager alarmManager = (AlarmManager) getContext()
                                    .getSystemService(Context.ALARM_SERVICE);
                            if (!alarmManager.canScheduleExactAlarms()) {
                                startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM));
                                return false;
                            }
                        }
                        AlarmReceiver.scheduleDailyAlarm(getContext());
                        return true;
                    }
                    return true;
                }
            });
        }

        final Preference pedometer = findPreference("settingStepSensor");
        if (pedometer != null) {
            pedometer.setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
                @Override
                public boolean onPreferenceChange(Preference preference, Object newVal) {
                    final String value = (String) newVal;
                    if (value.equals(HWlayer.FAKESTEP)) {
                        if (noBatteryOptimization()) {
                            if (!PedometerService.isRunning) {
                                getContext().startService(new Intent(getContext(), PedometerService.class));
                            }
                            return true;
                        } else {
                            return false;
                        }
                    } else {
                        if (PedometerService.isRunning) {
                            getContext().stopService(new Intent(getContext(), PedometerService.class));
                        }
                    }
                    return true;
                }
            });
        }

        final Preference logger = findPreference("settingBackgroundEnabled");
        if (logger != null) {
            logger.setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
                @Override
                public boolean onPreferenceChange(Preference preference, Object newVal) {
                    final boolean value = (boolean) newVal;
                    if (value) {
                        return noBatteryOptimization() && postNotification(getContext());
                    }
                    return true;
                }
            });
        }
        final Preference autostart = findPreference("settingStartOnBoot");
        if (autostart != null) {
            autostart.setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
                @Override
                public boolean onPreferenceChange(Preference preference, Object newVal) {
                    final boolean value = (boolean) newVal;
                    if (value) {
                        return noBatteryOptimization();
                    }
                    return true;
                }

            });
        }
        final Preference api = findPreference("settingSensorApi");
        if (api != null) {
            api.setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
                @Override
                public boolean onPreferenceChange(Preference preference, Object newVal) {
                    final boolean value = (boolean) newVal;
                    if (value) {
                        return noBatteryOptimization();
                    }
                    return true;
                }

            });
        }
        final Preference healthConnect = findPreference("settingHealthConnect");
        if (healthConnect != null) {
            healthConnect.setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
                @Override
                public boolean onPreferenceChange(Preference preference, Object newVal) {
                    final boolean value = (boolean) newVal;
                    if (value) {
                        HealthConnectManager healthConnectManager = new HealthConnectManager();
                        healthConnectManager.getPermission(getActivity(), new HealthPermissionCallback() {
                            @Override
                            public void onGranted() {
                                getActivity().runOnUiThread(new Runnable() {
                                    @Override
                                    public void run() {
                                        SwitchPreferenceCompat spc = (SwitchPreferenceCompat) findPreference(
                                                "settingHealthConnect");
                                        spc.setChecked(true);
                                    }
                                });
                            }
                        });
                        return false;
                    }
                    return true;
                }

            });
        }
        final Preference overlay = findPreference("settingOverlayTypes");
        if (overlay != null) {
            overlay.setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
                @Override
                public boolean onPreferenceChange(Preference preference, Object newVal) {
                    final java.util.Set<String> values = (java.util.Set<String>) newVal;
                    if (!values.isEmpty()) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                            if (!Settings.canDrawOverlays(getContext())) {
                                Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                        Uri.parse("package:" + getContext().getPackageName()));
                                startActivity(intent);
                                return false;
                            }
                        }
                    }
                    return true;
                }
            });
        }
        IntentFilter filter = new IntentFilter();
        filter.addAction(APIReceiver.SETTING_REPLY_ACTION);

        receiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                setPreferenceScreen(null);
                addPreferencesFromResource(R.xml.root_preferences);

            }
        };
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            getContext().registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED);
        }

    }

    @Override
    public boolean onPreferenceTreeClick(@NonNull Preference preference) {
        super.onPreferenceTreeClick(preference);
        String key = preference.getKey();

        switch (key) {
            case "checkUpdateNow":
                OTAManager2 otaManager = new OTAManager2(getContext());
                otaManager.checkUpdate(true);
                return true;
            case "aboutdev":
                try {
                    Intent myIntent = new Intent(Intent.ACTION_VIEW,
                            Uri.parse(getContext().getString(R.string.dev_link)));
                    startActivity(myIntent);
                } catch (ActivityNotFoundException e) {
                    e.printStackTrace();
                }
                return true;
            case "copysensorlist":
                SensorManager sensorManager = (SensorManager) getContext().getSystemService(Context.SENSOR_SERVICE);
                List<Sensor> sensorlist = sensorManager.getSensorList(Sensor.TYPE_ALL);
                android.content.ClipboardManager clipboard = (android.content.ClipboardManager) getContext()
                        .getSystemService(Context.CLIPBOARD_SERVICE);
                android.content.ClipData clip = android.content.ClipData.newPlainText("label",
                        "sensor list:  " + sensorlist);
                clipboard.setPrimaryClip(clip);
                Toast.makeText(getContext(), getContext().getString(R.string.clipboard), Toast.LENGTH_SHORT).show();

                return true;
            case "openlogfile":
                Logger.getInstance().OpenFile(getContext());

                return true;
            case "openAutoConfig":
                Intent intent = new Intent(getContext(), AutoConfigActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(intent);

                return true;
            case "healthConnectSetting":
                HealthConnectManager.openSetting(getContext());

                return true;
            case "openSensorTester":
                Intent testerIntent = new Intent(getContext(), SensorTesterActivity.class);
                testerIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(testerIntent);

                return true;
            case "resetSensor":
                HWlayer hWlayer = HWlayer.getInstance(getContext());
                hWlayer.resetSteps();
                Toast.makeText(getContext(), getString(R.string.sensor_reset), Toast.LENGTH_SHORT).show();
                return true;
            default:
                return false;

        }
    }

    @Override
    public void onStop() {
        super.onStop();

        if (receiver != null) {
            getContext().unregisterReceiver(receiver);
            receiver = null;
        }
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getActivity().getTheme().applyStyle(R.style.AppTheme, true);
    }

    private boolean noBatteryOptimization() {
        Intent intent = new Intent();
        String packageName = getContext().getPackageName();
        PowerManager pm = (PowerManager) getContext().getSystemService(Context.POWER_SERVICE);
        if (!pm.isIgnoringBatteryOptimizations(packageName)) {
            intent.setAction(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
            intent.setData(Uri.parse("package:" + packageName));
            startActivity(intent);
            return false;
        } else {
            return true;
        }
    }

    public boolean postNotification(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return true;
        }
        if (ContextCompat.checkSelfPermission(context,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(getActivity(), new String[] { Manifest.permission.POST_NOTIFICATIONS },
                    2);
            return false;
        }
        return true;
    }
}