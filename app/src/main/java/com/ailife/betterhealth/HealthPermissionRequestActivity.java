package com.ailife.betterhealth;

import static androidx.activity.result.ActivityResultCallerKt.registerForActivityResult;

import android.app.Activity;
import android.os.Bundle;

import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContract;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.health.connect.client.PermissionController;

import java.util.Set;

public class HealthPermissionRequestActivity extends AppCompatActivity {
    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ActivityResultLauncher<Set<String>> requestPermissions =
                registerForActivityResult(
                        PermissionController.createRequestPermissionResultContract(),
                        new ActivityResultCallback<Set<String>>() {
                            @Override
                            public void onActivityResult(Set<String> granted) {
                                finish();
                            }
                        }
                );
        requestPermissions.launch(HealthConnectManager.permissions());

    }


}
