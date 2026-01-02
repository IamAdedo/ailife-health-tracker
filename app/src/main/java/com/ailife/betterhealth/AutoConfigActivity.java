package com.ailife.betterhealth;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.hardware.Sensor;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.text.Html;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.activity.EdgeToEdge;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.preference.PreferenceManager;

import com.hsc.gsensor.StepControl;
import com.smart.cc.stepcounter.PEDOMETERALG;
import com.smart.cc.stepcounter.JniHall;
import com.smart.cc.heart.HeartRateGh3018;

import java.util.ArrayList;
import java.util.Objects;

public class AutoConfigActivity extends AppCompatActivity {
    TextView textView;
    Button autoConfig;
    Button copyLog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_auto_config);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        textView = (TextView) findViewById(R.id.textView);
        autoConfig = (Button) findViewById(R.id.autoConfig);
        copyLog = (Button) findViewById(R.id.copyLog);
        SensorManager sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(this);
        StringBuilder output = new StringBuilder();

        ArrayList<String> step = new ArrayList<>();
        ArrayList<String> heart = new ArrayList<>();
        boolean foundUnsupported = false;

        output.append(getString(R.string.auto_config_main_title));
        output.append("\n\n");
        output.append(getString(R.string.auto_config_device_model));
        if (Objects.equals(SystemProperties.get("ro.dw.custom.model", ""), "")) {
            output.append(SystemProperties.get("ro.product.model", ""));
        } else {
            output.append(SystemProperties.get("ro.dw.custom.model", ""));
        }
        output.append("\n");
        output.append(getString(R.string.auto_config_build_number));
        output.append(SystemProperties.get("ro.build.display.id", ""));
        output.append("\n\n");

        output.append(getString(R.string.scan_step_sensor));
        output.append("\n");
        output.append(getString(R.string.scan_smartcc_step_sensor));
        if (sp.getBoolean("crashViewed", false)) {
            output.append(getString(R.string.auto_config_fail));
        } else {
            sp.edit().putBoolean("willCrash", true).apply();
            try {
                if (PEDOMETERALG.gsensorOpen() > 0) {
                    output.append(getString(R.string.auto_config_pass));
                    step.add(HWlayer.SMARTCC);
                } else {
                    output.append(getString(R.string.auto_config_fail));
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
            sp.edit().putBoolean("willCrash", false).apply();
        }
        output.append("\n");
        output.append(getString(R.string.scan_hsc_step_sensor));
        if (new com.ailife.betterhealth.stepSensors.StepSensorHSystemAssist().init(this)) {
            output.append(getString(R.string.auto_config_pass));
            step.add(HWlayer.HSYSTEMASSIST);
        } else {
            output.append(getString(R.string.auto_config_fail));
        }
        output.append("\n");
        output.append(getString(R.string.scan_hsc_step_sensor_old));
        boolean work = false;
        try {
            work = StepControl.OpenDev() > 0;
        } catch (UnsatisfiedLinkError ignored) {
        } catch (Exception e) {
            e.printStackTrace();
        }
        if (work) {
            output.append(getString(R.string.auto_config_pass));
            step.add(HWlayer.HSCOLDAPI);
        } else {
            output.append(getString(R.string.auto_config_fail));
        }
        output.append("\n");

        output.append(getString(R.string.scan_sysfs_step_sensor));
        output.append("\n");
        try {
            java.io.File file = new java.io.File("/sys/sensor_data/step_counts");
            if (file.exists()) {
                String result = SysFsUtil.readFile(this, "/sys/sensor_data/step_counts");
                if (result != null && !result.isEmpty()) {
                    output.append(getString(R.string.auto_config_pass));
                    output.append("(");
                    output.append(result);
                    output.append(")");
                    step.add(HWlayer.JXSTEP);
                } else {
                    output.append(getString(R.string.auto_config_fail));
                }
            } else {
                output.append(getString(R.string.auto_config_fail));
            }
        } catch (Exception e) {
            output.append(getString(R.string.auto_config_fail));
        }
        output.append("\n");

        Sensor sensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER);
        output.append(getString(R.string.scan_sensor_19));
        if (sensor != null) {
            output.append(getString(R.string.auto_config_pass));
            output.append(" (");
            output.append(sensor.getVendor());
            output.append(",");
            output.append(sensor.getName());
            output.append(")");
            step.add(HWlayer.SENSOR19);
        } else {
            output.append(getString(R.string.auto_config_fail));
        }
        output.append("\n");
        Sensor sensor2 = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR);
        output.append(getString(R.string.scan_sensor_18));
        if (sensor2 != null) {
            output.append(getString(R.string.auto_config_pass));
            output.append(" (");
            output.append(sensor2.getVendor());
            output.append(",");
            output.append(sensor2.getName());
            output.append(")");
        } else {
            output.append(getString(R.string.auto_config_fail));
        }
        output.append("\n");
        Sensor sensor3 = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        output.append(getString(R.string.scan_sensor_1));
        if (sensor3 != null) {
            output.append(getString(R.string.auto_config_pass));
            output.append(" (");
            output.append(sensor3.getVendor());
            output.append(",");
            output.append(sensor3.getName());
            output.append(")");
            step.add(HWlayer.FAKESTEP);
        } else {
            output.append(getString(R.string.auto_config_fail));
        }
        output.append("\n");
        Sensor sensor4 = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE);
        output.append(getString(R.string.scan_sensor_4));
        if (sensor4 != null) {
            output.append(getString(R.string.auto_config_pass));
            output.append(" (");
            output.append(sensor4.getVendor());
            output.append(",");
            output.append(sensor4.getName());
            output.append(")");
        } else {
            output.append(getString(R.string.auto_config_fail));
        }
        output.append("\n\n");
        output.append(getString(R.string.scan_heart_sensor));
        output.append("\n");
        Sensor sensor5 = sensorManager.getDefaultSensor(Sensor.TYPE_HEART_RATE);
        output.append(getString(R.string.scan_sensor_21));
        if (sensor5 != null) {
            output.append(getString(R.string.auto_config_pass));
            output.append(" (");
            output.append(sensor5.getVendor());
            output.append(",");
            output.append(sensor5.getName());
            output.append(")");
            heart.add(HWlayer.SENSOR21);
        } else {
            output.append(getString(R.string.auto_config_fail));
        }
        output.append("\n");
        Sensor sensor31 = sensorManager.getDefaultSensor(31);
        output.append(getString(R.string.scan_sensor_31));
        if (sensor31 != null) {
            output.append(getString(R.string.auto_config_pass));
            output.append(" (");
            output.append(sensor31.getVendor());
            output.append(",");
            output.append(sensor31.getName());
            output.append(")");
            // If both sensor 21 and 31 exist, add 21+31 option
            if (sensor5 != null) {
                heart.add(HWlayer.SENSOR21_31);
            }
        } else {
            output.append(getString(R.string.auto_config_fail));
        }
        output.append("\n");
        Sensor sensor43 = sensorManager.getDefaultSensor(43);
        output.append(getString(R.string.scan_sensor_43));
        if (sensor43 != null) {
            output.append(getString(R.string.auto_config_pass));
            output.append(" (");
            output.append(sensor43.getVendor());
            output.append(",");
            output.append(sensor43.getName());
            output.append(")");
            // If both sensor 21 and 43 exist, add 21+43 option
            if (sensor5 != null) {
                heart.add(HWlayer.SENSOR21_43);
            }
        } else {
            output.append(getString(R.string.auto_config_fail));
        }
        output.append("\n");
        Sensor sensor44 = sensorManager.getDefaultSensor(44);
        output.append(getString(R.string.scan_sensor_44));
        if (sensor44 != null) {
            output.append(getString(R.string.auto_config_pass));
            output.append(" (");
            output.append(sensor44.getVendor());
            output.append(",");
            output.append(sensor44.getName());
            output.append(")");
            // If both sensor 43 and 44 exist, add ZT ASR option
            if (sensor43 != null) {
                heart.add(HWlayer.SENSOR_ZT_ASR);
            }
        } else {
            output.append(getString(R.string.auto_config_fail));
        }
        output.append("\n");
        Sensor sensor6 = sensorManager.getDefaultSensor(65599);
        output.append(getString(R.string.scan_sensor_65599));
        if (sensor6 != null) {
            output.append(getString(R.string.auto_config_pass));
            output.append(" (");
            output.append(sensor6.getVendor());
            output.append(",");
            output.append(sensor6.getName());
            output.append(")");
            heart.add(HWlayer.SENSOR65599_65596);
        } else {
            output.append(getString(R.string.auto_config_fail));
        }
        output.append("\n");
        Sensor sensor7 = sensorManager.getDefaultSensor(65596);
        output.append(getString(R.string.scan_sensor_65596));
        if (sensor7 != null) {
            output.append(getString(R.string.auto_config_pass));
            output.append(" (");
            output.append(sensor7.getVendor());
            output.append(",");
            output.append(sensor7.getName());
            output.append(")");
        } else {
            output.append(getString(R.string.auto_config_fail));
        }
        output.append("\n");
        Sensor sensor8 = sensorManager.getDefaultSensor(65598);
        output.append(getString(R.string.scan_sensor_65598));
        if (sensor8 != null) {
            output.append(getString(R.string.auto_config_pass));
            output.append(" (");
            output.append(sensor8.getVendor());
            output.append(",");
            output.append(sensor8.getName());
            output.append(")");
        } else {
            output.append(getString(R.string.auto_config_fail));
        }
        output.append("\n");
        Sensor sensor65537 = sensorManager.getDefaultSensor(65537);
        output.append(getString(R.string.scan_sensor_65537));
        if (sensor65537 != null) {
            output.append(getString(R.string.auto_config_pass));
            output.append(" (");
            output.append(sensor65537.getVendor());
            output.append(",");
            output.append(sensor65537.getName());
            output.append(")");
        } else {
            output.append(getString(R.string.auto_config_fail));
        }
        output.append("\n");
        Sensor sensor5_light = sensorManager.getDefaultSensor(5);
        output.append(getString(R.string.scan_sensor_5));
        if (sensor5_light != null) {
            output.append(getString(R.string.auto_config_pass));
            output.append(" (");
            output.append(sensor5_light.getVendor());
            output.append(",");
            output.append(sensor5_light.getName());
            output.append(")");
            heart.add(HWlayer.SENSOR_TYPE_5);
        } else {
            output.append(getString(R.string.auto_config_fail));
        }
        output.append("\n");
        output.append(getString(R.string.scan_sensor_hrs3300));
        if (new java.io.File("/sys/class/hrdrv/hrs3300/enable").exists()) {
            output.append(getString(R.string.auto_config_pass));
            heart.add(HWlayer.SENSOR_HRS3300);
        } else {
            output.append(getString(R.string.auto_config_fail));
        }
        output.append("\n");
        output.append(getString(R.string.scan_sensor_zyapp));
        if (new java.io.File("/sys/heartrate/heartrate").exists()) {
            output.append(getString(R.string.auto_config_pass));
            heart.add(HWlayer.SENSOR_ZYAPP);
        } else {
            output.append(getString(R.string.auto_config_fail));
        }
        output.append("\n");
        output.append(getString(R.string.scan_sensor_bd166x));
        if (JniHall.isLibraryLoaded()) {
            output.append(getString(R.string.auto_config_pass));
            heart.add(HWlayer.SENSOR_BD166X);
        } else {
            output.append(getString(R.string.auto_config_fail));
        }
        output.append("\n");
        output.append(getString(R.string.scan_sensor_gh3018));
        if (HeartRateGh3018.isLibraryLoaded()) {
            output.append(getString(R.string.auto_config_pass));
            heart.add(HWlayer.SENSOR_GH3018);
        } else {
            output.append(getString(R.string.auto_config_fail));
        }
        output.append("\n\n");
        output.append(getString(R.string.scan_system_signature));
        output.append("\n");
        output.append(getString(R.string.scan_sensor_sc7a22));
        if (SystemProperties.get("sys.gsensor.info", "").equals("sc7a22")) {
            output.append(getString(R.string.auto_config_pass));
            foundUnsupported = true;
        } else {
            output.append(getString(R.string.auto_config_fail));
            if (!SystemProperties.get("sys.gsensor.info", "").isEmpty()) {
                output.append(" (");
                output.append(SystemProperties.get("sys.gsensor.info", ""));
                output.append(")");
            }
        }
        output.append("\n");
        output.append(getString(R.string.scan_sensor_signature_hsystemassist));
        if (SystemProperties.get("step.counting.sensor.info", "").equals("HSystemAssist")) {
            output.append(getString(R.string.auto_config_pass));
        } else {
            output.append(getString(R.string.auto_config_fail));
        }
        output.append("\n");
        String model = SystemProperties.get("heartraue.model.name", "");
        String dwmodel = SystemProperties.get("persist.sys.dw.heart");
        output.append(getString(R.string.scan_sensor_bd6122));
        if (SystemProperties.getBoolean("heartraue.bd6122", false)) {
            output.append(getString(R.string.auto_config_pass));
            foundUnsupported = true;
        } else {
            output.append(getString(R.string.auto_config_fail));
        }
        output.append("\n");
        output.append(getString(R.string.scan_sensor_gh3018));
        if (SystemProperties.getBoolean("heartraue.gh3018", false) || model.contains("3018")) {
            output.append(getString(R.string.auto_config_pass));
        } else {
            output.append(getString(R.string.auto_config_fail));
        }
        output.append("\n");
        output.append(getString(R.string.scan_sensor_8009));
        if (SystemProperties.getBoolean("persist.sys.heartraue.8009", false)) {
            output.append(getString(R.string.auto_config_pass));
            foundUnsupported = true;
        } else {
            output.append(getString(R.string.auto_config_fail));
        }
        output.append("\n");
        output.append(getString(R.string.scan_sensor_3300));
        if (SystemProperties.getBoolean("heartraue.3300", false) || model.contains("3300")) {
            output.append(getString(R.string.auto_config_pass));
            foundUnsupported = true;
        } else {
            output.append(getString(R.string.auto_config_fail));
        }
        output.append("\n");
        output.append(getString(R.string.scan_sensor_bd1820));
        if (model.contains("1820")) {
            output.append(getString(R.string.auto_config_pass));
            foundUnsupported = true;
        } else {
            output.append(getString(R.string.auto_config_fail));
        }
        output.append("\n");
        output.append(getString(R.string.scan_sensor_hx3602));
        if (model.contains("3602")) {
            output.append(getString(R.string.auto_config_pass));
            foundUnsupported = true;
        } else {
            output.append(getString(R.string.auto_config_fail));
        }
        output.append("\n");
        output.append(getString(R.string.scan_sensor_hx3605));
        if (model.contains("3605") || SystemProperties.getBoolean("heartraue.3605", false)
                || dwmodel.equals("hx3605")) {
            output.append(getString(R.string.auto_config_pass));
            foundUnsupported = true;
        } else {
            output.append(getString(R.string.auto_config_fail));
        }
        output.append("\n");
        output.append(getString(R.string.scan_sensor_bd166x));
        if (SystemProperties.getBoolean("persist.sys.bd166x", false) || model.contains("166x")) {
            output.append(getString(R.string.auto_config_pass));
        } else {
            output.append(getString(R.string.auto_config_fail));
        }
        output.append("\n");
        output.append(getString(R.string.scan_sensor_1622));
        if (model.contains("1622") || SystemProperties.getBoolean("heartraue.bd6122", false)
                || dwmodel.equals("bd1662")) {
            output.append(getString(R.string.auto_config_pass));
            foundUnsupported = true;
        } else {
            output.append(getString(R.string.auto_config_fail));
        }
        output.append("\n");
        output.append(getString(R.string.scan_sensor_1662));
        if (model.contains("1662")) {
            output.append(getString(R.string.auto_config_pass));
            foundUnsupported = true;
        } else {
            output.append(getString(R.string.auto_config_fail));
        }
        output.append("\n");
        output.append(getString(R.string.scan_sensor_signature_65537));
        if (SystemProperties.getBoolean("bloodoxygen.65537", false)
                || SystemProperties.getBoolean("bloodoxygen.65537.yisai", false)) {
            output.append(getString(R.string.auto_config_pass));
            foundUnsupported = true;
        } else {
            output.append(getString(R.string.auto_config_fail));
        }
        output.append("\n");
        output.append(getString(R.string.scan_sensor_fake));
        if (SystemProperties.getBoolean("persist.sys.heartraue.fake", false)) {
            output.append(getString(R.string.auto_config_pass));
            heart.add(HWlayer.FAKEHEART);
        } else {
            output.append(getString(R.string.auto_config_fail));
        }
        output.append("\n");
        output.append(getString(R.string.scan_sensor_generic));
        if (model.contains("NORMAL") || model.contains("3602")) {
            output.append(getString(R.string.auto_config_pass));
        } else {
            output.append(getString(R.string.auto_config_fail));
        }
        output.append("\n");
        output.append(getString(R.string.scan_sensor_generic2));
        if (Objects.equals(SystemProperties.get("persist.sys.heartrate_test_mode", "0"), "1")) {
            output.append(getString(R.string.auto_config_pass));
            heart.add(HWlayer.SENSOR21HSC);
        } else {
            output.append(getString(R.string.auto_config_fail));
        }
        output.append("\n");
        if (SystemProperties.getBoolean("persist.sys.heartraue.light", false)) {
            output.append(getString(R.string.auto_config_pass));
            heart.add(HWlayer.SENSOR_TYPE_5);
            foundUnsupported = true;
        } else {
            output.append(getString(R.string.auto_config_fail));
        }
        output.append("\n\n");

        if (foundUnsupported) {
            output.append(getString(R.string.auto_config_found_unsupported));
        }
        output.append("\n");

        String stepSensor = null;
        String heartSensor = null;

        if (step.contains(HWlayer.HSYSTEMASSIST)) {
            stepSensor = HWlayer.HSYSTEMASSIST;
        } else if (step.contains(HWlayer.SENSOR19)) {
            stepSensor = HWlayer.SENSOR19;
        } else if (step.contains(HWlayer.SMARTCC)) {
            stepSensor = HWlayer.SMARTCC;
        } else if (step.contains(HWlayer.HSCOLDAPI)) {
            stepSensor = HWlayer.HSCOLDAPI;
        } else if (step.contains(HWlayer.JXSTEP)) {
            stepSensor = HWlayer.JXSTEP;
        } else if (step.contains(HWlayer.FAKESTEP)) {
            stepSensor = HWlayer.FAKESTEP;
        }
        if (heart.contains(HWlayer.SENSOR65599_65596)) {
            heartSensor = HWlayer.SENSOR65599_65596;
        } else if (heart.contains(HWlayer.SENSOR21_43)) {
            heartSensor = HWlayer.SENSOR21_43;
        } else if (heart.contains(HWlayer.SENSOR21_31)) {
            heartSensor = HWlayer.SENSOR21_31;
        } else if (heart.contains(HWlayer.SENSOR21)) {
            if (heart.contains(HWlayer.SENSOR21HSC)) {
                heartSensor = HWlayer.SENSOR21HSC;
            } else {
                heartSensor = HWlayer.SENSOR21;
            }
        } else if (heart.contains(HWlayer.SENSOR_TYPE_5)) {
            heartSensor = HWlayer.SENSOR_TYPE_5;
        } else if (heart.contains(HWlayer.SENSOR_HRS3300)) {
            heartSensor = HWlayer.SENSOR_HRS3300;
        } else if (heart.contains(HWlayer.SENSOR_ZYAPP)) {
            heartSensor = HWlayer.SENSOR_ZYAPP;
        } else if (heart.contains(HWlayer.SENSOR_ZT_ASR)) {
            heartSensor = HWlayer.SENSOR_ZT_ASR;
        } else if (heart.contains(HWlayer.SENSOR_BD166X)) {
            heartSensor = HWlayer.SENSOR_BD166X;
        } else if (heart.contains(HWlayer.SENSOR_GH3018)) {
            heartSensor = HWlayer.SENSOR_GH3018;
        }

        if (stepSensor == null || heartSensor == null) {
            output.append(getString(R.string.auto_config_nothing_found));
            output.append("\n");
        }

        if (stepSensor != null) {
            output.append(getString(R.string.auto_config_step_suggestion));
            switch (stepSensor) {
                case HWlayer.SMARTCC:
                    output.append(getString(R.string.step_sensor_1));
                    break;
                case HWlayer.HSYSTEMASSIST:
                    output.append(getString(R.string.step_sensor_2));
                    break;
                case HWlayer.SENSOR19:
                    output.append(getString(R.string.step_sensor_3));
                    break;
                case HWlayer.FAKESTEP:
                    output.append(getString(R.string.step_sensor_4));
                    break;
                case HWlayer.HSCOLDAPI:
                    output.append(getString(R.string.step_sensor_5));
                    break;
                case HWlayer.JXSTEP:
                    output.append(getString(R.string.step_sensor_6));
                    break;
            }
            output.append("\n");
        }

        if (heartSensor != null) {
            output.append(getString(R.string.auto_config_heart_suggestion));
            switch (heartSensor) {
                case HWlayer.SENSOR65599_65596:
                    output.append(getString(R.string.heart_sensor_1));
                    break;
                case HWlayer.SENSOR21HSC:
                    output.append(getString(R.string.heart_sensor_2));
                    break;
                case HWlayer.SENSOR21:
                    output.append(getString(R.string.heart_sensor_3));
                    break;
                case HWlayer.SENSOR21_43:
                    output.append(getString(R.string.heart_sensor_5));
                    break;
                case HWlayer.SENSOR21_31:
                    output.append(getString(R.string.heart_sensor_6));
                    break;
                case HWlayer.FAKEHEART:
                    output.append(getString(R.string.heart_sensor_4));
                    break;
                case HWlayer.SENSOR_TYPE_5:
                    output.append(getString(R.string.heart_sensor_7));
                    break;
                case HWlayer.SENSOR_HRS3300:
                    output.append(getString(R.string.heart_sensor_9));
                    break;
                case HWlayer.SENSOR_ZYAPP:
                    output.append(getString(R.string.heart_sensor_10));
                    break;
                case HWlayer.SENSOR_ZT_ASR:
                    output.append(getString(R.string.heart_sensor_11));
                    break;
                case HWlayer.SENSOR_BD166X:
                    output.append(getString(R.string.heart_sensor_12));
                    break;
                case HWlayer.SENSOR_GH3018:
                    output.append(getString(R.string.heart_sensor_13));
                    break;
            }
            output.append("\n");
        }

        if (heartSensor != null && stepSensor != null) {
            String finalStepSensor = stepSensor;
            String finalHeartSensor = heartSensor;
            autoConfig.setVisibility(View.VISIBLE);
            autoConfig.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    sp.edit().putString("settingStepSensor", finalStepSensor).apply();
                    sp.edit().putString("settingHeartSensor", finalHeartSensor).apply();
                    finish();
                }
            });
        }

        String copy = output.toString();
        copy = copy.replace(getString(R.string.auto_config_pass), "PASS");
        copy = copy.replace(getString(R.string.auto_config_fail), "FAIL");

        String finalCopy = copy;
        copyLog.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                ClipData clip = ClipData.newPlainText("log", finalCopy);
                clipboard.setPrimaryClip(clip);
                Toast.makeText(AutoConfigActivity.this, AutoConfigActivity.this.getString(R.string.clipboard),
                        Toast.LENGTH_SHORT).show();
            }
        });

        output.append("\n");
        output.append(getString(R.string.auto_config_reminder));

        String out = output.toString();
        out = out.replace("\n", "<br>");
        textView.setText(Html.fromHtml(out, Html.FROM_HTML_MODE_LEGACY));

    }
}
