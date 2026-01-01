package com.ailife.betterhealth.database;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import androidx.preference.PreferenceManager;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

public class JsonDatabaseMigrator {

    private static final String TAG = "JsonDatabaseMigrator";

    // SharedPreferences keys
    public static final String PREF_MIGRATION_STATUS = "database_migration_status";
    public static final String PREF_MIGRATION_TIMESTAMP = "database_migration_timestamp";
    public static final String PREF_MIGRATION_RECORD_COUNT = "database_migration_record_count";

    // Migration status values
    public static final String STATUS_NOT_STARTED = "not_started";
    public static final String STATUS_IN_PROGRESS = "in_progress";
    public static final String STATUS_COMPLETED = "completed";
    public static final String STATUS_FAILED = "failed";

    private final Context context;
    private final SharedPreferences prefs;
    private final HealthDatabase database;

    public JsonDatabaseMigrator(Context context) {
        this.context = context.getApplicationContext();
        this.prefs = PreferenceManager.getDefaultSharedPreferences(this.context);
        this.database = HealthDatabase.getInstance(this.context);
    }

    /**
     * Check if migration is needed
     * 
     * @return true if migration has not been completed yet
     */
    public boolean isMigrationNeeded() {
        String status = prefs.getString(PREF_MIGRATION_STATUS, STATUS_NOT_STARTED);
        if (STATUS_COMPLETED.equals(status)) {
            return false;
        }

        // Check if JSON file exists
        File jsonFile = new File(context.getExternalFilesDir(null), "log.json");
        return jsonFile.exists();
    }

    /**
     * Get current migration status
     * 
     * @return MigrationStatus object with status, timestamp, and record count
     */
    public MigrationStatus getMigrationStatus() {
        return new MigrationStatus(
                prefs.getString(PREF_MIGRATION_STATUS, STATUS_NOT_STARTED),
                prefs.getLong(PREF_MIGRATION_TIMESTAMP, 0),
                prefs.getInt(PREF_MIGRATION_RECORD_COUNT, 0));
    }

    /**
     * Perform the migration from JSON file to database
     * This runs synchronously and should be called from a background thread
     * 
     * @return true if successful, false otherwise
     */
    public boolean migrate() {
        Log.d(TAG, "Starting migration from JSON to database");

        // Set status to in progress
        prefs.edit().putString(PREF_MIGRATION_STATUS, STATUS_IN_PROGRESS).apply();

        try {
            // Get JSON file path
            File jsonFile = new File(context.getExternalFilesDir(null), "log.json");

            // Check if file exists
            if (!jsonFile.exists()) {
                Log.w(TAG, "JSON file does not exist, treating as empty migration");
                completeMigration(0);
                return true;
            }

            // Read JSON file content
            String jsonContent = readFileToString(jsonFile);
            if (jsonContent == null || jsonContent.isEmpty()) {
                Log.w(TAG, "JSON file is empty");
                completeMigration(0);
                return true;
            }

            // Parse JSON array
            JSONArray jsonArray = new JSONArray(jsonContent);
            int totalRecords = jsonArray.length();
            Log.d(TAG, "Found " + totalRecords + " records to migrate");

            // Convert JSON to HealthRecord objects
            List<HealthRecord> records = new ArrayList<>();
            int successCount = 0;
            int errorCount = 0;

            for (int i = 0; i < totalRecords; i++) {
                try {
                    JSONObject jsonObj = jsonArray.getJSONObject(i);

                    HealthRecord record = new HealthRecord(
                            0, // id (auto-generated)
                            jsonObj.optString("time", ""),
                            jsonObj.optInt("steps", 0),
                            jsonObj.optInt("heartrate", 0),
                            jsonObj.optInt("bloodoxygen", 0),
                            jsonObj.optLong("unix", 0));

                    records.add(record);
                    successCount++;

                } catch (JSONException e) {
                    Log.e(TAG, "Error parsing JSON record at index " + i, e);
                    errorCount++;
                    // Continue with next record
                }
            }

            Log.d(TAG, "Successfully parsed " + successCount + " records, " + errorCount + " errors");

            // Insert all records into database
            if (!records.isEmpty()) {
                database.healthRecordDao().insertAll(records);
                Log.d(TAG, "Inserted " + records.size() + " records into database");
            }

            // Verify migration
            int dbCount = database.healthRecordDao().getRecordCount();
            Log.d(TAG, "Database now contains " + dbCount + " records");

            // Create backup of JSON file
            createJsonBackup(jsonFile);

            // Complete migration
            completeMigration(dbCount);

            return true;

        } catch (Exception e) {
            Log.e(TAG, "Migration failed", e);
            prefs.edit().putString(PREF_MIGRATION_STATUS, STATUS_FAILED).apply();
            return false;
        }
    }

    /**
     * Read file content to string
     * 
     * @param file File to read
     * @return File content as string, or null if error
     */
    private String readFileToString(File file) {
        try {
            FileInputStream fis = new FileInputStream(file);
            byte[] data = new byte[(int) file.length()];
            fis.read(data);
            fis.close();
            return new String(data, "UTF-8");
        } catch (IOException e) {
            Log.e(TAG, "Error reading file", e);
            return null;
        }
    }

    /**
     * Create backup of JSON file
     * 
     * @param jsonFile Original JSON file
     */
    private void createJsonBackup(File jsonFile) {
        try {
            File backupFile = new File(jsonFile.getParent(), "log.json.backup");
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                Files.copy(jsonFile.toPath(), backupFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
            } else {
                // Fallback for older Android versions
                copyFile(jsonFile, backupFile);
            }
            Log.d(TAG, "JSON backup created: " + backupFile.getAbsolutePath());
        } catch (Exception e) {
            Log.e(TAG, "Failed to create JSON backup", e);
        }
    }

    /**
     * Copy file (for Android API < 26)
     */
    private void copyFile(File source, File dest) throws IOException {
        FileInputStream fis = new FileInputStream(source);
        java.io.FileOutputStream fos = new java.io.FileOutputStream(dest);
        byte[] buffer = new byte[1024];
        int length;
        while ((length = fis.read(buffer)) > 0) {
            fos.write(buffer, 0, length);
        }
        fis.close();
        fos.close();
    }

    /**
     * Mark migration as completed
     * 
     * @param recordCount Number of records migrated
     */
    private void completeMigration(int recordCount) {
        prefs.edit()
                .putString(PREF_MIGRATION_STATUS, STATUS_COMPLETED)
                .putLong(PREF_MIGRATION_TIMESTAMP, System.currentTimeMillis())
                .putInt(PREF_MIGRATION_RECORD_COUNT, recordCount)
                .apply();
        Log.d(TAG, "Migration completed successfully with " + recordCount + " records");
    }

    /**
     * Data class to hold migration status information
     */
    public static class MigrationStatus {
        public final String status;
        public final long timestamp;
        public final int recordCount;

        public MigrationStatus(String status, long timestamp, int recordCount) {
            this.status = status;
            this.timestamp = timestamp;
            this.recordCount = recordCount;
        }
    }
}
