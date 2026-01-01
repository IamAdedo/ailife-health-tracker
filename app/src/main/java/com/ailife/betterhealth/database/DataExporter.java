package com.ailife.betterhealth.database;

import android.content.Context;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class DataExporter {

    private static final String TAG = "DataExporter";
    private final Context context;
    private final HealthDatabase database;

    public DataExporter(Context context) {
        this.context = context.getApplicationContext();
        this.database = HealthDatabase.getInstance(this.context);
    }

    /**
     * Export all database records to JSON file
     * @return File object pointing to the exported JSON file, or null if failed
     */
    public File exportToJson() {
        Log.d(TAG, "Starting database export to JSON");

        try {
            // Get all records from database
            long start = 0;
            long end = System.currentTimeMillis() / 1000L;
            List<HealthRecord> records = database.healthRecordDao().getRecordsByTimeRange(start, end);

            Log.d(TAG, "Exporting " + records.size() + " records");

            // Convert to JSON array
            JSONArray jsonArray = new JSONArray();
            for (HealthRecord record : records) {
                JSONObject jsonObj = new JSONObject();
                jsonObj.put("time", record.getTime());
                jsonObj.put("steps", record.getSteps());
                jsonObj.put("heartrate", record.getHeartrate());
                jsonObj.put("bloodoxygen", record.getBloodoxygen());
                jsonObj.put("unix", record.getUnix());
                jsonArray.put(jsonObj);
            }

            // Write to file
            File exportFile = new File(context.getExternalFilesDir(null), "exported_data.json");
            writeJsonToFile(exportFile, jsonArray.toString(4));

            Log.d(TAG, "Export completed: " + exportFile.getAbsolutePath());
            return exportFile;

        } catch (Exception e) {
            Log.e(TAG, "Export failed", e);
            return null;
        }
    }

    /**
     * Import records from JSON file into database
     * @param jsonFile JSON file to import
     * @return ImportResult with success status, count of imported records, and any errors
     */
    public ImportResult importFromJson(File jsonFile) {
        Log.d(TAG, "Starting JSON import from: " + jsonFile.getAbsolutePath());

        if (!jsonFile.exists()) {
            Log.e(TAG, "Import file does not exist");
            return new ImportResult(false, 0, 0, 0,
                context.getString(com.ailife.betterhealth.R.string.import_file_not_exist));
        }

        try {
            // Read JSON file
            String jsonContent = readFileToString(jsonFile);
            if (jsonContent == null || jsonContent.isEmpty()) {
                return new ImportResult(false, 0, 0, 0,
                    context.getString(com.ailife.betterhealth.R.string.import_file_empty));
            }

            // Parse JSON array
            JSONArray jsonArray = new JSONArray(jsonContent);
            int totalRecords = jsonArray.length();
            Log.d(TAG, "Found " + totalRecords + " records in JSON file");

            // Convert and import records
            List<HealthRecord> recordsToImport = new ArrayList<>();
            int importedCount = 0;
            int skippedCount = 0;
            int errorCount = 0;

            for (int i = 0; i < totalRecords; i++) {
                try {
                    JSONObject jsonObj = jsonArray.getJSONObject(i);

                    long unix = jsonObj.optLong("unix", 0);

                    // Check if record already exists (duplicate detection)
                    if (database.healthRecordDao().existsByUnixTimestamp(unix)) {
                        skippedCount++;
                        Log.d(TAG, "Skipping duplicate record at unix: " + unix);
                        continue;
                    }

                    HealthRecord record = new HealthRecord(
                            0, // id (auto-generated)
                            jsonObj.optString("time", ""),
                            jsonObj.optInt("steps", 0),
                            jsonObj.optInt("heartrate", 0),
                            jsonObj.optInt("bloodoxygen", 0),
                            unix
                    );

                    recordsToImport.add(record);
                    importedCount++;

                } catch (JSONException e) {
                    Log.e(TAG, "Error parsing JSON record at index " + i, e);
                    errorCount++;
                }
            }

            // Insert all new records
            if (!recordsToImport.isEmpty()) {
                database.healthRecordDao().insertAll(recordsToImport);
                Log.d(TAG, "Inserted " + importedCount + " new records");
            }

            String message = context.getString(com.ailife.betterhealth.R.string.import_result,
                importedCount, skippedCount, errorCount);
            Log.d(TAG, "Import completed: " + message);

            return new ImportResult(true, importedCount, skippedCount, errorCount, message);

        } catch (Exception e) {
            Log.e(TAG, "Import failed", e);
            return new ImportResult(false, 0, 0, 0,
                context.getString(com.ailife.betterhealth.R.string.import_failed, e.getMessage()));
        }
    }

    /**
     * Read file content to string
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
     * Write JSON string to file
     */
    private void writeJsonToFile(File file, String json) throws IOException {
        BufferedWriter bufferedWriter = null;
        try {
            if (!file.exists()) {
                file.createNewFile();
            }

            FileWriter fileWriter = new FileWriter(file);
            bufferedWriter = new BufferedWriter(fileWriter);
            bufferedWriter.write(json);

        } finally {
            if (bufferedWriter != null) {
                try {
                    bufferedWriter.close();
                } catch (IOException ex) {
                    Log.e(TAG, "Error closing writer", ex);
                }
            }
        }
    }

    /**
     * Result class for import operations
     */
    public static class ImportResult {
        public final boolean success;
        public final int importedCount;
        public final int skippedCount;
        public final int errorCount;
        public final String message;

        public ImportResult(boolean success, int importedCount, int skippedCount,
                          int errorCount, String message) {
            this.success = success;
            this.importedCount = importedCount;
            this.skippedCount = skippedCount;
            this.errorCount = errorCount;
            this.message = message;
        }
    }
}
