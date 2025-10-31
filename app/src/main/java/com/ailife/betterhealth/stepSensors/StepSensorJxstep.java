package com.ailife.betterhealth.stepSensors;

import android.content.Context;
import android.util.Log;

import com.ailife.betterhealth.SysFsUtil;

import java.io.File;

public class StepSensorJxstep extends StepSensor {
    private static final String TAG = "StepSensorJxstep";
    private static final String STEP_COUNT_PATH = "/sys/sensor_data/step_counts";
    private static final String STEP_RESET_PATH = "/sys/sensor_data/steprest";

    private boolean isInitialized = false;
    private Context mContext;

    @Override
    public boolean init(Context context) {
        Log.d(TAG, "Initializing StepSensorJxstep");
        mContext = context;

        // Check if the step count file exists
        File stepCountFile = new File(STEP_COUNT_PATH);
        if (!stepCountFile.exists()) {
            Log.e(TAG, "Step count file does not exist: " + STEP_COUNT_PATH);
            return false;
        }

        // Try to read the step count to verify it's accessible
        try {
            int testRead = readStepCount();
            if (testRead >= 0) {
                isInitialized = true;
                Log.d(TAG, "StepSensorJxstep initialized successfully, current steps: " + testRead);
                return true;
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed to initialize StepSensorJxstep", e);
        }

        isInitialized = false;
        return false;
    }

    @Override
    public boolean isWorking(Context context) {
        return isInitialized;
    }

    @Override
    public int getStep(Context context) {
        if (!isInitialized) {
            Log.w(TAG, "Sensor not initialized");
            return -1;
        }

        try {
            return readStepCount();
        } catch (Exception e) {
            Log.e(TAG, "Failed to read step count", e);
            return -1;
        }
    }

    @Override
    public void reset(Context context) {
        Log.d(TAG, "Resetting step count");

        // Check if the step reset file exists
        File resetFile = new File(STEP_RESET_PATH);
        if (!resetFile.exists()) {
            Log.e(TAG, "Step reset file does not exist: " + STEP_RESET_PATH);
            return;
        }

        // Write "1" to the step reset file using SysFsUtil
        boolean success = SysFsUtil.writeFile(context, STEP_RESET_PATH, "1");
        if (success) {
            Log.d(TAG, "Step count reset successfully");
        } else {
            Log.e(TAG, "Failed to reset step count");
        }
    }

    @Override
    public void destroy(Context context) {
        Log.d(TAG, "Destroying StepSensorJxstep");
        isInitialized = false;
        mContext = null;
    }

    /**
     * Reads the step count from the sysfs file using SysFsUtil
     * @return the step count, or -1 on error
     */
    private int readStepCount() {
        try {
            String result = SysFsUtil.readFile(mContext, STEP_COUNT_PATH);
            if (result != null && !result.isEmpty()) {
                int stepCount = Integer.parseInt(result);
                Log.d(TAG, "Read step count: " + stepCount);
                return stepCount;
            }
        } catch (NumberFormatException e) {
            Log.e(TAG, "Invalid step count format", e);
        } catch (Exception e) {
            Log.e(TAG, "Error reading step count", e);
        }

        return -1;
    }
}
