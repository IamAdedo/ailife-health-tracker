package com.ailife.betterhealth;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

public class LoggingAlarmReceiver extends BroadcastReceiver {
    private static final String TAG = "LoggingAlarmReceiver";
    public static final String ACTION_TRIGGER_LOGGING = "com.ailife.betterhealth.TRIGGER_LOGGING";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (ACTION_TRIGGER_LOGGING.equals(intent.getAction())) {
            Log.d(TAG, "Logging alarm triggered, starting measurement...");
            Intent serviceIntent = new Intent(context, SensorService.class);
            serviceIntent.putExtra("trigger_measurement", true);
            ServiceUtil.startForegroundServiceCompat(context, serviceIntent);
        }
    }
}
