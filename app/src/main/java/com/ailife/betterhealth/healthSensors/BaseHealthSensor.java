package com.ailife.betterhealth.healthSensors;

import android.content.Context;
import android.os.PowerManager;
import com.ailife.betterhealth.heartCallBack;
import java.util.Arrays;

public abstract class BaseHealthSensor extends HealthSensor {
    protected boolean busy = false;
    protected boolean isTimeoutMode = false;
    protected int errorcount = 0;
    protected int[] buffer = { 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0 };
    protected PowerManager.WakeLock wakeLock;
    protected long startTime = 0;
    protected Context context;
    protected android.os.Handler timeoutHandler;
    protected Runnable timeoutRunnable;

    protected void acquireWakeLock(Context context) {
        this.context = context;
        PowerManager powerManager = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
        if (powerManager != null) {
            wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "betterHealth::healthSensor");
            wakeLock.acquire();
        }
    }

    protected void releaseWakeLock() {
        if (wakeLock != null && wakeLock.isHeld()) {
            wakeLock.release();
        }
        wakeLock = null;
    }

    protected void startTimeout(heartCallBack callBack) {
        if (context == null)
            return;

        android.content.SharedPreferences sp = androidx.preference.PreferenceManager
                .getDefaultSharedPreferences(context);
        String stopCondition = sp.getString("settingSensorStopCondition", "stable");
        isTimeoutMode = "timeout".equals(stopCondition);

        if (isTimeoutMode) {
            int timeout = sp.getInt("settingSensorTimeout", 20);
            if (timeoutHandler == null) {
                timeoutHandler = new android.os.Handler(android.os.Looper.getMainLooper());
            }
            stopTimeout();
            timeoutRunnable = new Runnable() {
                @Override
                public void run() {
                    android.util.Log.d("BaseHealthSensor", "Measurement timed out, reporting value: " + buffer[0]);
                    callBack.onStableVal(buffer[0], 0);
                    stop();
                }
            };
            timeoutHandler.postDelayed(timeoutRunnable, timeout * 1000L);
        }
    }

    protected void stopTimeout() {
        if (timeoutHandler != null && timeoutRunnable != null) {
            timeoutHandler.removeCallbacks(timeoutRunnable);
        }
        timeoutRunnable = null;
    }

    protected void resetBuffer() {
        for (int j = 0; j <= 10; j++) {
            buffer[j] = 0;
        }
        errorcount = 0;
        startTime = System.currentTimeMillis();
    }

    protected boolean calculateStableValue(int newValue, heartCallBack callBack) {
        if (newValue != 0) {
            for (int x = 10; x > 0; x--) {
                buffer[x] = buffer[x - 1];
            }
            buffer[0] = newValue;
            callBack.onInstaVal(newValue, 0);

            if (isTimeoutMode) {
                return false;
            }

            if ((buffer[10] != 0)
                    && ((Arrays.stream(buffer).max().getAsInt() - Arrays.stream(buffer).min().getAsInt()) < 5)) {
                int stableval = (buffer[0] + buffer[1] + buffer[2]) / 3;
                stopTimeout();
                callBack.onStableVal(stableval, 0);
                return true;
            }
        }
        return false;
    }

    @Override
    public void stop() {
        if (!busy)
            return;
        busy = false;
        stopTimeout();
        releaseWakeLock();
    }

    @Override
    public boolean isBusy() {
        return busy;
    }
}
