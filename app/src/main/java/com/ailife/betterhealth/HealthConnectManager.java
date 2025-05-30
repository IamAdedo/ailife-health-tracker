package com.ailife.betterhealth;

import static androidx.activity.result.ActivityResultCallerKt.registerForActivityResult;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.Toast;

import androidx.activity.ComponentActivity;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.health.connect.client.HealthConnectClient;

import java.lang.reflect.Array;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import androidx.health.connect.client.HealthConnectClient;
import androidx.health.connect.client.PermissionController;
import androidx.health.connect.client.permission.HealthPermission;
import androidx.health.connect.client.records.HeartRateRecord;
import androidx.health.connect.client.records.StepsRecord;
import androidx.health.connect.client.records.OxygenSaturationRecord;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import static kotlin.jvm.JvmClassMappingKt.getKotlinClass;

import kotlin.coroutines.Continuation;
import kotlin.coroutines.CoroutineContext;
import kotlin.coroutines.EmptyCoroutineContext;
import kotlinx.coroutines.BuildersKt;
import kotlinx.coroutines.Dispatchers;
import androidx.activity.result.contract.ActivityResultContract;
import androidx.health.connect.client.records.metadata.DataOrigin;
import androidx.health.connect.client.records.metadata.Device;
import androidx.health.connect.client.records.metadata.Metadata;
import androidx.health.connect.client.response.InsertRecordsResponse;
import androidx.health.connect.client.units.Percentage;
import androidx.preference.PreferenceManager;


public class HealthConnectManager {

    private ComponentActivity activity;
    Handler handler;
    Runnable runnable;

    public static void insertSteps(Context context, int steps) {
        HealthConnectClient healthConnectClient = HealthConnectClient.getOrCreate(context);
        SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(context);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Instant endTime = Instant.now();
            Instant startTime = endTime.minus(Duration.ofMinutes(Integer.parseInt(sp.getString("settingLogInterval", "15"))));
            try {
                StepsRecord stepsRecord = new StepsRecord(
                        startTime,
                        ZoneOffset.UTC,
                        endTime,
                        ZoneOffset.UTC,
                        steps,
                        getMetadata()
                );

                healthConnectClient.insertRecords(List.of(stepsRecord), new Continuation<InsertRecordsResponse>() {
                    @NonNull
                    @Override
                    public CoroutineContext getContext() {
                        return EmptyCoroutineContext.INSTANCE;
                    }

                    @Override
                    public void resumeWith(@NonNull Object o) {

                    }
                });
            } catch (Exception e) {
                // Run error handling here
            }
        }
    }

    public static void insertHeartRate(Context context, int heartRate) {
        HealthConnectClient healthConnectClient = HealthConnectClient.getOrCreate(context);
        SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(context);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Instant endTime = Instant.now();
            Instant startTime = endTime.minus(Duration.ofMinutes(Integer.parseInt(sp.getString("settingLogInterval", "15"))));
            try {
                HeartRateRecord heartRateRecord = new HeartRateRecord(
                        startTime,
                        ZoneOffset.UTC,
                        endTime,
                        ZoneOffset.UTC,
                        List.of(new HeartRateRecord.Sample(endTime, heartRate)),
                        getMetadata()
                );

                healthConnectClient.insertRecords(List.of(heartRateRecord), new Continuation<InsertRecordsResponse>() {
                    @NonNull
                    @Override
                    public CoroutineContext getContext() {
                        return EmptyCoroutineContext.INSTANCE;
                    }

                    @Override
                    public void resumeWith(@NonNull Object o) {

                    }
                });
            } catch (Exception e) {
                // Run error handling here
            }
        }
    }

    public static void insertBloodOxygen(Context context, int bloodOxygen) {
        HealthConnectClient healthConnectClient = HealthConnectClient.getOrCreate(context);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Instant startTime = Instant.now();
            try {
                OxygenSaturationRecord oxygenSaturationRecord = new OxygenSaturationRecord(
                        startTime,
                        ZoneOffset.UTC,
                        new Percentage(bloodOxygen),
                        getMetadata()
                );

                healthConnectClient.insertRecords(List.of(oxygenSaturationRecord), new Continuation<InsertRecordsResponse>() {
                    @NonNull
                    @Override
                    public CoroutineContext getContext() {
                        return EmptyCoroutineContext.INSTANCE;
                    }

                    @Override
                    public void resumeWith(@NonNull Object o) {

                    }
                });
            } catch (Exception e) {
                // Run error handling here
            }
        }
    }


    public static void openSetting(Context context){
        if(Build.VERSION.SDK_INT>=Build.VERSION_CODES.P && HealthConnectClient.getSdkStatus(context) != HealthConnectClient.SDK_UNAVAILABLE) {
            Intent intent = HealthConnectClient.getHealthConnectManageDataIntent(context);
            context.startActivity(intent);
        }else{
            Toast.makeText(context, context.getString(R.string.error_android_version_low), Toast.LENGTH_SHORT).show();
        }

    }

    public void requestPermission(Context context){
        context.startActivity(new Intent(context, HealthPermissionRequestActivity.class));
        /*
        //requestPermission.launch(permissions);
        ActivityResultContract<Set<String>, Set<String>> contract =
                PermissionController.createRequestPermissionResultContract();

        // 2. Create the intent
        Intent intent = contract.createIntent(
                context,
                permissions()
        );
        Log.d("HealthConnect", "Requesting permissions " + intent.toString());
        activity.startActivityForResult(intent,0);

         */
    }

    public void getPermission(ComponentActivity activity, HealthPermissionCallback callback){
        this.activity = activity;
        if(checkHealthConnectStatus(activity)){
            HealthConnectClient healthConnectClient = HealthConnectClient.getOrCreate(activity);
            checkHealthConnectPermission(activity, callback);
        }
    }

    public boolean checkHealthConnectStatus(Context context) {

        int availabilityStatus = HealthConnectClient.getSdkStatus(context);
        if (Build.VERSION.SDK_INT<Build.VERSION_CODES.P || availabilityStatus == HealthConnectClient.SDK_UNAVAILABLE) {
            Toast.makeText(context, context.getString(R.string.error_android_version_low), Toast.LENGTH_SHORT).show();
            return false;
        } else if (availabilityStatus == HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED) {
            Toast.makeText(context, context.getString(R.string.error_update_required), Toast.LENGTH_SHORT).show();
            return false;
        } else if (availabilityStatus == HealthConnectClient.SDK_AVAILABLE) {
            Log.d("HealthConnect", "Health Connect is available");
            return true;
        }
        return false;
    }

    public void checkHealthConnectPermission(Context context, HealthPermissionCallback callback){
        Log.d("HealthConnect", "Checking permissions");
        if(handler==null){
            handler = new Handler();
        }
        if(runnable!=null){
            handler.removeCallbacks(runnable);
        }
        runnable = new Runnable() {
            @Override
            public void run() {
                AlertDialog.Builder builder = new AlertDialog.Builder(context, R.style.AppCompatAlert);
                builder.setTitle(R.string.health_connect_dialog_a14)
                        .setMessage(R.string.health_connect_dialog_a14_dec)
                        .setCancelable(true)
                        .setPositiveButton(R.string.health_connect_dialog_grant, new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                requestPermission(context);
                            }
                        }).setNegativeButton(R.string.health_connect_dialog_already, new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                callback.onGranted();
                            }
                        }).setNeutralButton(R.string.health_connect_dialog_cancel, new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {

                            }
                        }).show();
            }
        };
        handler.postDelayed(runnable, 1000);

        HealthConnectClient healthConnectClient = HealthConnectClient.getOrCreate(context);
        healthConnectClient.getPermissionController().getGrantedPermissions(
                new Continuation<Set<String>>() {
                    @Override
                    public CoroutineContext getContext() {
                        return Dispatchers.getMain();
                        //return EmptyCoroutineContext.INSTANCE;
                    }

                    @Override
                    public void resumeWith(@NonNull Object result) {
                        if (result instanceof Throwable) {
                            Log.e("HealthConnect", "Error getting permissions", (Throwable) result);
                        } else {
                            Set<String> granted = (Set<String>) result;
                            Log.d("HealthConnect", "Permissions granted: " + granted);
                            if(runnable!=null){
                                handler.removeCallbacks(runnable);
                            }
                            if(granted.containsAll(permissions())){
                                callback.onGranted();
                            }else {
                                requestPermission(context);
                            }
                        }
                    }
                }
        );
    }

    public static Set<String> permissions (){
        Set<String> permissions = new HashSet<>();
        permissions.add(HealthPermission.getWritePermission(getKotlinClass(StepsRecord.class)));
        permissions.add(HealthPermission.getWritePermission(getKotlinClass(HeartRateRecord.class)));
        permissions.add(HealthPermission.getWritePermission(getKotlinClass(OxygenSaturationRecord.class)));
        return permissions;
    }

    private static Metadata getMetadata(){
        Device device = new Device(
                Device.TYPE_WATCH,
                "Better Health Tracker",
                "Better Health Tracker");
        return Metadata.autoRecorded(device);
    }



}

