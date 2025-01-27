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

import java.util.Objects;

/* loaded from: classes.dex */

enum MeasureType {
    Measure_HeartRate,
    Measure_BloodOxygen,
    Measure_BloodPressure,
    Measure_HeartRate_HSC_NORMAL,
    Measure_BloodOxygen_HSC_NORMAL,
    Measure_HeartRate_Compatibility
}



public class OpticalSensorManager {
    private static final long DELAY_TIME = 30000;
    private static final String TAG = "OpticalSensorManager";
    private  static OpticalSensorManager opticalSensorManager;
    private Context context;
    private HealthMeasureListener healthMeasureListener;
    private Sensor mSensor;
    private SensorManager mSensorManager;
    private PowerManager.WakeLock wakeLock;
    private int firstValue = 0;
    private int secondValue = 0;
    private boolean isMeasuring = false;
    private boolean isStarted = false;
    private MeasureType measureType = MeasureType.Measure_HeartRate;
    private final Handler mHandler = new Handler(Looper.getMainLooper(), new Handler.Callback() { // from class: com.dw.oxygen.OpticalSensorManager$$ExternalSyntheticLambda0
        @Override // android.os.Handler.Callback
        public final boolean handleMessage(Message message) {
            return true;
        }
    });
    private final SensorEventListener mDataListener = new SensorEventListener() { // from class: com.dw.oxygen.OpticalSensorManager.1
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
            sb.append("accuracy:  " + sensorEvent.accuracy);
            Log.d(OpticalSensorManager.TAG, sb.toString());

            int worn = 0;
            if(OpticalSensorManager.this.measureType == MeasureType.Measure_HeartRate_Compatibility){
                worn = sensorEvent.values[0]>=254 ? 1 : 0;
            }else if(OpticalSensorManager.this.measureType == MeasureType.Measure_HeartRate_HSC_NORMAL){
                /*
                if (sensorEvent.values[7] == 1.0f || sensorEvent.values[7] == 3.0f) {
                    worn = 0;
                }else if (sensorEvent.values[7] == 2.0f) {
                    worn = 1;
                }

                 */
                worn=1;
            }else if(OpticalSensorManager.this.measureType == MeasureType.Measure_BloodOxygen_HSC_NORMAL){
                /*
                if (sensorEvent.values[7] == 1.0f || sensorEvent.values[7] == 3.0f) {
                    worn = 0;
                }else if (sensorEvent.values[7] == 2.0f) {
                    worn = 1;
                }

                 */
                worn=1;
            }else{
                worn = (int) sensorEvent.values[0];
            }
            float firstValue = 0;
            if(OpticalSensorManager.this.measureType == MeasureType.Measure_HeartRate) {
                firstValue = sensorEvent.values[1];
                OpticalSensorManager.this.secondValue = 0;
            }else if(OpticalSensorManager.this.measureType == MeasureType.Measure_BloodOxygen){
                firstValue = sensorEvent.values[2];
                OpticalSensorManager.this.secondValue = 0;
            }else if(OpticalSensorManager.this.measureType == MeasureType.Measure_BloodPressure){
                firstValue = sensorEvent.values[3];
                OpticalSensorManager.this.secondValue = (int)sensorEvent.values[4];
            } else if (OpticalSensorManager.this.measureType == MeasureType.Measure_HeartRate_HSC_NORMAL) {
                firstValue = sensorEvent.values[0];
                OpticalSensorManager.this.secondValue = 0;
            } else if (OpticalSensorManager.this.measureType == MeasureType.Measure_BloodOxygen_HSC_NORMAL) {
                //firstValue = sensorEvent.values[1];
                firstValue = sensorEvent.values[0];
                OpticalSensorManager.this.secondValue = 0;
            } else if (OpticalSensorManager.this.measureType == MeasureType.Measure_HeartRate_Compatibility) {
                firstValue = sensorEvent.values[0];
                OpticalSensorManager.this.secondValue = 0;
            }

            if (worn == 0) {
                OpticalSensorManager.this.healthMeasureListener.onError(1);
                OpticalSensorManager.this.isMeasuring = false;
                return;
            }
            OpticalSensorManager.this.healthMeasureListener.onError(0);
            if (!OpticalSensorManager.this.isMeasuring) {
                OpticalSensorManager.this.healthMeasureListener.onstart();
                OpticalSensorManager.this.isMeasuring = true;
            }
            if (firstValue > 0.0f) {
                OpticalSensorManager.this.firstValue = (int) firstValue;
                OpticalSensorManager.this.healthMeasureListener.onHealthMeasure(OpticalSensorManager.this.firstValue,OpticalSensorManager.this.secondValue);
            }
        }
    };


    public void start(Context context, MeasureType measureWhat, HealthMeasureListener healthMeausureListener) {
        if(this.isMeasuring){
            this.stop();
        }
        Log.d(TAG, "manager start");
        this.isStarted = true;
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
            if(OpticalSensorManager.this.measureType == MeasureType.Measure_HeartRate) {
                this.mSensor = sensorManager.getDefaultSensor(65599);
            }else if(OpticalSensorManager.this.measureType == MeasureType.Measure_BloodOxygen){
                this.mSensor = sensorManager.getDefaultSensor(65596);
            }else if(OpticalSensorManager.this.measureType == MeasureType.Measure_BloodPressure){
                this.mSensor = sensorManager.getDefaultSensor(65598);
            } else if (OpticalSensorManager.this.measureType == MeasureType.Measure_HeartRate_HSC_NORMAL) {
                HSCMode("1");
                this.mSensor = sensorManager.getDefaultSensor(Sensor.TYPE_HEART_RATE);
            } else if (OpticalSensorManager.this.measureType == MeasureType.Measure_BloodOxygen_HSC_NORMAL) {
                HSCMode("2");
                this.mSensor = sensorManager.getDefaultSensor(Sensor.TYPE_HEART_RATE);
            } else if (OpticalSensorManager.this.measureType == MeasureType.Measure_HeartRate_Compatibility) {
                this.mSensor = sensorManager.getDefaultSensor(Sensor.TYPE_HEART_RATE);
            }
            Log.d(TAG, "mSensor = " + this.mSensor );
            this.mSensorManager.registerListener(this.mDataListener, this.mSensor, 3);
        }
    }


    public void stop() {
        Log.d(TAG, "manager stop");
        if (OpticalSensorManager.this.measureType == MeasureType.Measure_BloodOxygen_HSC_NORMAL) {
            HSCMode("1");
        }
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
        this.healthMeasureListener = null;
    }

    public static OpticalSensorManager getInstance() {
        if (opticalSensorManager == null) {
            synchronized (OpticalSensorManager.class) {
                if (opticalSensorManager == null) {
                    opticalSensorManager = new OpticalSensorManager();
                }
            }
        }
        return opticalSensorManager;
    }

    private void HSCMode(String mode){
        if(!Objects.equals(SystemProperties.get("persist.sys.heartrate_test_mode", "0"), mode)) {
            SystemProperties.setWroot("persist.sys.heartrate_test_mode", mode);
        }
    }


}