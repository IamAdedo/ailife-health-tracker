package com.ailife.betterhealth;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.activity.EdgeToEdge;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.smart.cc.stepcounter.PEDOMETERALG;

import java.util.Objects;

public class AutoConfigActivity extends AppCompatActivity {
    TextView textView;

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
        SensorManager sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        StringBuilder output = new StringBuilder();
        output.append(getString(R.string.scan_step_sensor));
        output.append("\n");
        output.append(getString(R.string.scan_smartcc_step_sensor));
        output.append(PEDOMETERALG.enable()>0 ? getString(R.string.auto_config_pass) : getString(R.string.auto_config_fail));
        output.append("\n");
        output.append(getString(R.string.scan_hsc_step_sensor));
        output.append(hscstep.init(this) ? getString(R.string.auto_config_pass) : getString(R.string.auto_config_fail));
        output.append("\n");
        Sensor sensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER);
        output.append(getString(R.string.scan_sensor_19));
        output.append(sensor != null ? getString(R.string.auto_config_pass) : getString(R.string.auto_config_fail));
        output.append("\n");
        Sensor sensor2 = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR);
        output.append(getString(R.string.scan_sensor_18));
        output.append(sensor2 != null ? getString(R.string.auto_config_pass) : getString(R.string.auto_config_fail));
        output.append("\n");
        Sensor sensor3 = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        output.append(getString(R.string.scan_sensor_1));
        output.append(sensor3 != null ? getString(R.string.auto_config_pass) : getString(R.string.auto_config_fail));
        output.append("\n");
        Sensor sensor4 = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE);
        output.append(getString(R.string.scan_sensor_4));
        output.append(sensor4 != null ? getString(R.string.auto_config_pass) : getString(R.string.auto_config_fail));
        output.append("\n\n");
        output.append(getString(R.string.scan_heart_sensor));
        output.append("\n");
        Sensor sensor5 = sensorManager.getDefaultSensor(Sensor.TYPE_HEART_RATE);
        output.append(getString(R.string.scan_sensor_21));
        output.append(sensor5 != null ? getString(R.string.auto_config_pass) : getString(R.string.auto_config_fail));
        output.append("\n");
        Sensor sensor6 = sensorManager.getDefaultSensor(65599);
        output.append(getString(R.string.scan_sensor_65599));
        output.append(sensor6 != null ? getString(R.string.auto_config_pass) : getString(R.string.auto_config_fail));
        output.append("\n");
        Sensor sensor7 = sensorManager.getDefaultSensor(65596);
        output.append(getString(R.string.scan_sensor_65596));
        output.append(sensor7 != null ? getString(R.string.auto_config_pass) : getString(R.string.auto_config_fail));
        output.append("\n");
        Sensor sensor8 = sensorManager.getDefaultSensor(65598);
        output.append(getString(R.string.scan_sensor_65598));
        output.append(sensor8 != null ? getString(R.string.auto_config_pass) : getString(R.string.auto_config_fail));
        output.append("\n\n");
        output.append(getString(R.string.scan_system_signature));
        output.append("\n");
        String model = SystemProperties.get("heartraue.model.name", "");
        output.append(getString(R.string.scan_sensor_bd6122));
        output.append(SystemProperties.getBoolean("heartraue.bd6122", false) ? getString(R.string.auto_config_pass) : getString(R.string.auto_config_fail));
        output.append("\n");
        output.append(getString(R.string.scan_sensor_gh3018));
        output.append(SystemProperties.getBoolean("heartraue.gh3018", false) || model.contains("3018") ? getString(R.string.auto_config_pass) : getString(R.string.auto_config_fail));
        output.append("\n");
        output.append(getString(R.string.scan_sensor_8009));
        output.append(SystemProperties.getBoolean("persist.sys.heartraue.8009", false) ? getString(R.string.auto_config_pass) : getString(R.string.auto_config_fail));
        output.append("\n");
        output.append(getString(R.string.scan_sensor_3300));
        output.append(SystemProperties.getBoolean("heartraue.3300", false) || model.contains("3300") ? getString(R.string.auto_config_pass) : getString(R.string.auto_config_fail));
        output.append("\n");
        output.append(getString(R.string.scan_sensor_bd1820));
        output.append(model.contains("1820") ? getString(R.string.auto_config_pass) : getString(R.string.auto_config_fail));
        output.append("\n");
        output.append(getString(R.string.scan_sensor_hx3602));
        output.append(model.contains("3602") ? getString(R.string.auto_config_pass) : getString(R.string.auto_config_fail));
        output.append("\n");
        output.append(getString(R.string.scan_sensor_1662));
        output.append(model.contains("1662") ? getString(R.string.auto_config_pass) : getString(R.string.auto_config_fail));
        output.append("\n");
        output.append(getString(R.string.scan_sensor_fake));
        output.append(SystemProperties.getBoolean("persist.sys.heartraue.fake", false) ? getString(R.string.auto_config_pass) : getString(R.string.auto_config_fail));
        output.append("\n");
        output.append(getString(R.string.scan_sensor_generic));
        output.append(model.contains("NORMAL") || model.contains("3602") ? getString(R.string.auto_config_pass) : getString(R.string.auto_config_fail));
        output.append("\n");
        output.append(getString(R.string.scan_sensor_generic2));
        output.append(Objects.equals(SystemProperties.get("persist.sys.heartrate_test_mode", "0"), "1") ? getString(R.string.auto_config_pass) : getString(R.string.auto_config_fail));
        output.append("\n\n");
        output.append(getString(R.string.auto_config_reminder));


        textView.setText(output.toString());


    }
}