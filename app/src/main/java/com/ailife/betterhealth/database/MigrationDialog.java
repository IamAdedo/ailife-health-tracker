package com.ailife.betterhealth.database;

import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.ailife.betterhealth.R;

public class MigrationDialog {

    private final Context context;
    private AlertDialog dialog;
    private TextView statusText;
    private ProgressBar progressBar;
    private Button retryButton;
    private final Handler mainHandler;

    public interface MigrationCallback {
        void onMigrationComplete();
        void onMigrationFailed();
    }

    public MigrationDialog(Context context) {
        this.context = context;
        this.mainHandler = new Handler(Looper.getMainLooper());
    }

    /**
     * Show the migration dialog and start migration
     * @param callback Callback for migration completion or failure
     */
    public void showAndMigrate(final MigrationCallback callback) {
        mainHandler.post(() -> {
            // Create dialog
            AlertDialog.Builder builder = new AlertDialog.Builder(context);
            builder.setTitle(context.getString(com.ailife.betterhealth.R.string.migration_title));
            builder.setMessage(context.getString(com.ailife.betterhealth.R.string.migration_message));
            builder.setCancelable(false); // Cannot be dismissed

            View customView = createCustomView();
            builder.setView(customView);

            dialog = builder.create();
            dialog.setCanceledOnTouchOutside(false);
            dialog.show();

            // Disable back button
            dialog.setOnKeyListener((dialogInterface, keyCode, keyEvent) -> {
                // Block back button
                return keyCode == android.view.KeyEvent.KEYCODE_BACK;
            });

            // Start migration on background thread
            startMigration(callback);
        });
    }

    /**
     * Create custom view for the dialog
     */
    private View createCustomView() {
        // Create layout programmatically since we don't have XML layout
        android.widget.LinearLayout layout = new android.widget.LinearLayout(context);
        layout.setOrientation(android.widget.LinearLayout.VERTICAL);
        layout.setPadding(50, 50, 50, 50);

        // Status text
        statusText = new TextView(context);
        statusText.setText(context.getString(com.ailife.betterhealth.R.string.migration_in_progress));
        statusText.setTextSize(16);
        statusText.setPadding(0, 20, 0, 20);
        layout.addView(statusText);

        // Progress bar
        progressBar = new ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setIndeterminate(true);
        progressBar.setPadding(0, 20, 0, 20);
        layout.addView(progressBar);

        // Retry button (hidden by default)
        retryButton = new Button(context);
        retryButton.setText(context.getString(com.ailife.betterhealth.R.string.migration_retry));
        retryButton.setVisibility(View.GONE);
        layout.addView(retryButton);

        return layout;
    }

    /**
     * Start the migration process on a background thread
     */
    private void startMigration(final MigrationCallback callback) {
        new Thread(() -> {
            try {
                JsonDatabaseMigrator migrator = new JsonDatabaseMigrator(context);
                boolean success = migrator.migrate();

                if (success) {
                    // Migration successful
                    mainHandler.post(() -> {
                        statusText.setText(context.getString(com.ailife.betterhealth.R.string.migration_completed));
                        progressBar.setIndeterminate(false);
                        progressBar.setProgress(100);

                        // Dismiss dialog after a short delay
                        mainHandler.postDelayed(() -> {
                            if (dialog != null && dialog.isShowing()) {
                                dialog.dismiss();
                            }
                            callback.onMigrationComplete();
                        }, 1000);
                    });
                } else {
                    // Migration failed
                    showError(callback);
                }
            } catch (Exception e) {
                e.printStackTrace();
                showError(callback);
            }
        }).start();
    }

    /**
     * Show error state with retry button
     */
    private void showError(final MigrationCallback callback) {
        mainHandler.post(() -> {
            statusText.setText(context.getString(com.ailife.betterhealth.R.string.migration_failed));
            progressBar.setVisibility(View.GONE);
            retryButton.setVisibility(View.VISIBLE);

            retryButton.setOnClickListener(v -> {
                // Reset UI
                statusText.setText(context.getString(com.ailife.betterhealth.R.string.migration_in_progress));
                progressBar.setVisibility(View.VISIBLE);
                progressBar.setIndeterminate(true);
                retryButton.setVisibility(View.GONE);

                // Retry migration
                startMigration(callback);
            });
        });
    }

    /**
     * Dismiss the dialog
     */
    public void dismiss() {
        if (dialog != null && dialog.isShowing()) {
            dialog.dismiss();
        }
    }
}
