package com.ailife.betterhealth.database;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

@Database(entities = {HealthRecord.class}, version = 1, exportSchema = false)
public abstract class HealthDatabase extends RoomDatabase {

    private static final String DATABASE_NAME = "health_tracker.db";
    private static volatile HealthDatabase INSTANCE;

    /**
     * Get the DAO for health records
     * @return HealthRecordDao instance
     */
    public abstract HealthRecordDao healthRecordDao();

    /**
     * Get singleton instance of the database
     * Thread-safe using double-checked locking pattern
     * @param context Application context
     * @return HealthDatabase instance
     */
    public static HealthDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (HealthDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                            context.getApplicationContext(),
                            HealthDatabase.class,
                            DATABASE_NAME
                    )
                    .fallbackToDestructiveMigration() // For version 1, safe to use
                    .build();
                }
            }
        }
        return INSTANCE;
    }

    /**
     * Reset instance (for testing purposes only)
     */
    public static void resetInstance() {
        if (INSTANCE != null) {
            INSTANCE.close();
            INSTANCE = null;
        }
    }
}
