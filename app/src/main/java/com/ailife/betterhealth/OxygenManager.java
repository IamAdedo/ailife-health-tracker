package com.ailife.betterhealth;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Message;
import android.os.PowerManager;
import android.util.Log;
import android.os.Handler;
import android.os.Looper;

/* loaded from: classes.dex */

enum MeasureType {
    Measure_HeartRate,
    Measure_BloodOxygen,
    Measure_BloodPressure
}



public class OxygenManager  {
    private static final long DELAY_TIME = 30000;
    private static final String TAG = "OxygenManager";
    private  static OxygenManager bloodPressureManager;
    private Context context;
    private HealthMeasureListener healthMeasureListener;
    private Sensor mSensor;
    private SensorManager mSensorManager;
    private PowerManager.WakeLock wakeLock;
    private int heartValue = 0;
    private boolean isMeasuring = false;
    private MeasureType measureType = MeasureType.Measure_HeartRate;
    private final Handler mHandler = new Handler(Looper.getMainLooper(), new Handler.Callback() { // from class: com.dw.oxygen.OxygenManager$$ExternalSyntheticLambda0
        @Override // android.os.Handler.Callback
        public final boolean handleMessage(Message message) {
            return true;
        }
    });
    private final SensorEventListener mDataListener = new SensorEventListener() { // from class: com.dw.oxygen.OxygenManager.1
        @Override // android.hardware.SensorEventListener
        public void onAccuracyChanged(Sensor sensor, int i) {
        }

        @Override // android.hardware.SensorEventListener
        public void onSensorChanged(SensorEvent sensorEvent) {
            if (sensorEvent == null || sensorEvent.values == null || sensorEvent.values.length <= 0) {
                return;
            }
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < sensorEvent.values.length; i++) {
                sb.append("values[" + i + "] = " + sensorEvent.values[i] + "    ");
            }
            Log.d(OxygenManager.TAG, sb.toString());
            int i2 = (int) sensorEvent.values[0];
            float f;
            if(OxygenManager.this.measureType == MeasureType.Measure_HeartRate){
                f = sensorEvent.values[1];
            }else{
                f = sensorEvent.values[2];
            }
            
            if (i2 == 0) {
                OxygenManager.this.mHandler.removeMessages(0);
                OxygenManager.this.healthMeasureListener.onError(1);
                OxygenManager.this.isMeasuring = false;
                return;
            }
            OxygenManager.this.healthMeasureListener.onError(0);
            if (!OxygenManager.this.isMeasuring) {
                OxygenManager.this.healthMeasureListener.onstart();
                OxygenManager.this.isMeasuring = true;
                OxygenManager.this.mHandler.removeMessages(0);
                OxygenManager.this.mHandler.sendEmptyMessageDelayed(0, OxygenManager.DELAY_TIME);
            }
            if (f > 0.0f) {
                OxygenManager.this.heartValue = (int) f;
                OxygenManager.this.healthMeasureListener.onHealthMeasure(OxygenManager.this.heartValue);
            }
        }
    };


    public void start(Context context, MeasureType measureWhat, HealthMeasureListener healthMeausureListener) {
        Log.d(TAG, "manager start");
        this.context = context;
        this.isMeasuring = false;
        this.healthMeasureListener = healthMeausureListener;
        this.measureType = measureWhat;
        PowerManager powerManager = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
        if (powerManager != null) {
            PowerManager.WakeLock newWakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "betterHealth::oxygenSensor");
            this.wakeLock = newWakeLock;
            newWakeLock.acquire();
        }
        if (this.mSensorManager == null) {
            SensorManager sensorManager = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
            this.mSensorManager = sensorManager;
            if(OxygenManager.this.measureType == MeasureType.Measure_HeartRate) {
                this.mSensor = sensorManager.getDefaultSensor(65599);
                //this.mSensor = sensorManager.getDefaultSensor(65598);
            }else {
                this.mSensor = sensorManager.getDefaultSensor(65596);
                //this.mSensor = sensorManager.getDefaultSensor(65600);
            }
            Log.d(TAG, "mSensor = " + this.mSensor + " port = 65596");
            this.mSensorManager.registerListener(this.mDataListener, this.mSensor, 3);
        }
        this.mHandler.removeMessages(1);
        this.mHandler.sendEmptyMessageDelayed(1, 2000L);
    }


    public void stop() {
        this.mHandler.removeMessages(1);
        this.mHandler.removeMessages(0);
        Log.d(TAG, "manager stop");
        PowerManager.WakeLock wakeLock = this.wakeLock;
        if (wakeLock != null && wakeLock.isHeld()) {
            this.wakeLock.release();
        }
        SensorManager sensorManager = this.mSensorManager;
        if (sensorManager != null) {
            sensorManager.unregisterListener(this.mDataListener);
        }
        this.isMeasuring = false;
        HealthMeasureListener healthMeasureListener = this.healthMeasureListener;
        this.mSensorManager = null;
        if (healthMeasureListener != null) {
            healthMeasureListener.onstop();
        }
    }
    public static OxygenManager getInstance() {
        if (bloodPressureManager == null) {
            synchronized (OxygenManager.class) {
                if (bloodPressureManager == null) {
                    bloodPressureManager = new OxygenManager();
                }
            }
        }
        return bloodPressureManager;
    }


}