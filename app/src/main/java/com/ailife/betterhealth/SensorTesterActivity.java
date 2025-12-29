package com.ailife.betterhealth;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class SensorTesterActivity extends AppCompatActivity implements SensorEventListener {

    private SensorManager sensorManager;
    private Spinner sensorSpinner;
    private Button btnTestToggle;
    private TextView txtSensorLog;
    private boolean isTesting = false;
    private Sensor currentSensor;
    private SimpleDateFormat sdf = new SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sensor_tester);

        setTitle(R.string.sensor_tester_title);

        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        sensorSpinner = findViewById(R.id.sensorSpinner);
        btnTestToggle = findViewById(R.id.btnTestToggle);
        txtSensorLog = findViewById(R.id.txtSensorLog);

        List<Sensor> sensorList = sensorManager.getSensorList(Sensor.TYPE_ALL);
        ArrayAdapter<Sensor> adapter = new ArrayAdapter<Sensor>(this, android.R.layout.simple_spinner_item,
                sensorList) {
            @Override
            public View getView(int position, View convertView, android.view.ViewGroup parent) {
                TextView view = (TextView) super.getView(position, convertView, parent);
                Sensor sensor = getItem(position);
                view.setText(String.format(Locale.getDefault(), "%s (%d)", sensor.getName(), sensor.getType()));
                return view;
            }

            @Override
            public View getDropDownView(int position, View convertView, android.view.ViewGroup parent) {
                TextView view = (TextView) super.getDropDownView(position, convertView, parent);
                Sensor sensor = getItem(position);
                view.setText(String.format(Locale.getDefault(), "%s (%d)", sensor.getName(), sensor.getType()));
                return view;
            }
        };
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        sensorSpinner.setAdapter(adapter);

        btnTestToggle.setOnClickListener(v -> toggleTesting());
    }

    private void toggleTesting() {
        if (isTesting) {
            stopTesting();
        } else {
            startTesting();
        }
    }

    private void startTesting() {
        currentSensor = (Sensor) sensorSpinner.getSelectedItem();
        if (currentSensor != null) {
            boolean supported = sensorManager.registerListener(this, currentSensor, SensorManager.SENSOR_DELAY_NORMAL);
            if (supported) {
                isTesting = true;
                btnTestToggle.setText(R.string.sensor_tester_stop);
                sensorSpinner.setEnabled(false);
                log("Started testing: " + currentSensor.getName());
            } else {
                Toast.makeText(this, "Failed to register listener", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void stopTesting() {
        sensorManager.unregisterListener(this);
        isTesting = false;
        btnTestToggle.setText(R.string.sensor_tester_start);
        sensorSpinner.setEnabled(true);
        log("Stopped testing");
    }

    private void log(String message) {
        runOnUiThread(() -> {
            txtSensorLog.append(message + "\n");
            // Auto scroll to bottom
            View parent = (View) txtSensorLog.getParent();
            if (parent instanceof android.widget.ScrollView) {
                ((android.widget.ScrollView) parent)
                        .post(() -> ((android.widget.ScrollView) parent).fullScroll(View.FOCUS_DOWN));
            }
        });
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        String valuesStr = Arrays.toString(event.values);
        String timestampStr = sdf.format(new Date());
        String entry = getString(R.string.sensor_tester_log_format,
                timestampStr,
                event.sensor.getName(),
                event.accuracy,
                valuesStr);
        log(entry);
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        log("Accuracy changed for " + sensor.getName() + ": " + accuracy);
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (isTesting) {
            stopTesting();
        }
    }
}
