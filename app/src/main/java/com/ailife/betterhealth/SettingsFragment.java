package com.ailife.betterhealth;

import static androidx.core.app.ActivityCompat.recreate;

import android.content.ActivityNotFoundException;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.hardware.Sensor;
import android.hardware.SensorManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.widget.BaseAdapter;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceManager;
import androidx.preference.PreferenceScreen;

import java.util.List;
import java.util.Objects;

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
        if(theme != null) {
            theme.setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
                @Override
                public boolean onPreferenceChange(Preference preference, Object newVal) {
                    final String value = (String) newVal;
                    if(value.equals("1")) {
                        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
                    }else if(value.equals("2")){
                        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
                    }else if(value.equals("3")){
                        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_AUTO_BATTERY);
                    }else{
                        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
                    }
                    recreate(getActivity());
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
        if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            getContext().registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED);
        }

    }

    @Override
    public boolean onPreferenceTreeClick(@NonNull Preference preference) {
        super.onPreferenceTreeClick(preference);
        String key = preference.getKey();

        switch (key) {
            case "checkUpdateNow":
                OTAManager otaManager = new OTAManager(getContext());
                otaManager.checkUpdate(true);
                return true;
            case "aboutdev":
                try {
                    Intent myIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(getContext().getString(R.string.dev_link)));
                    startActivity(myIntent);
                } catch (ActivityNotFoundException e) {
                    e.printStackTrace();
                }
                return true;
            case "copysensorlist":
                SensorManager sensorManager = (SensorManager) getContext().getSystemService(Context.SENSOR_SERVICE);
                List<Sensor> sensorlist = sensorManager.getSensorList(Sensor.TYPE_ALL);
                android.content.ClipboardManager clipboard = (android.content.ClipboardManager) getContext().getSystemService(Context.CLIPBOARD_SERVICE);
                android.content.ClipData clip = android.content.ClipData.newPlainText("label","sensor list:  " + sensorlist);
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
            default:
                return false;

        }
    }

    @Override
    public void onStop() {
        super.onStop();
        SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(getContext());
        if(sp.getString("settingStepSensor", HWlayer.HSYSTEMASSIST).equals(HWlayer.FAKESTEP)){
            Log.d(getTag(), "onPreferenceTreeClick: trying to start service");
            if(!PedometerService.isRunning) {
                getContext().startService(new Intent(getContext(), PedometerService.class));
            }
        }else{
            if(PedometerService.isRunning) {
                getContext().stopService(new Intent(getContext(), PedometerService.class));
            }
        }
        if(receiver != null) {
            getContext().unregisterReceiver(receiver);
            receiver = null;
        }
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getActivity().getTheme().applyStyle(R.style.AppTheme, true);
    }
}