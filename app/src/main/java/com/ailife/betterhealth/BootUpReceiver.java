package com.ailife.betterhealth;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Handler;
import android.util.Log;
import android.widget.Toast;

import androidx.core.content.ContextCompat;
import androidx.preference.PreferenceManager;

import java.util.Objects;
import java.util.Random;

public class BootUpReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (Objects.requireNonNull(intent.getAction()).equalsIgnoreCase("android.intent.action.BOOT_COMPLETED")) {
            SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(context);
            if (sp.getBoolean("settingStartOnBoot", false)) {
                if (sp.getBoolean("settingBackgroundEnabled", false)) {
                    ContextCompat.startForegroundService(context, new Intent(context, SensorService.class));
                }
                if (sp.getString("settingStepSensor", HWlayer.HSYSTEMASSIST).equals(HWlayer.FAKESTEP)) {
                    if (!PedometerService.isRunning) {
                        ContextCompat.startForegroundService(context, new Intent(context, PedometerService.class));
                    }
                }
                Toast.makeText(context, context.getText(R.string.autostart), Toast.LENGTH_SHORT).show();
            }
            if (sp.getBoolean("settingResetSensor", false)) {
                AlarmReceiver.scheduleDailyAlarm(context);
            }
        }
    }
}
