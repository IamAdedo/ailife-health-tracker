package com.ailife.betterhealth.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Transaction;

import java.util.List;

@Dao
public interface HealthRecordDao {

    /**
     * Insert a single health record
     * @param record The record to insert
     * @return The ID of the inserted record
     */
    @Insert
    long insert(HealthRecord record);

    /**
     * Insert multiple health records at once
     * @param records List of records to insert
     */
    @Insert
    void insertAll(List<HealthRecord> records);

    /**
     * Get all health records within a time range, ordered by time (oldest first)
     * @param start Start timestamp (unix seconds)
     * @param end End timestamp (unix seconds)
     * @return List of health records in the time range
     */
    @Query("SELECT * FROM health_records WHERE unix >= :start AND unix <= :end ORDER BY unix ASC")
    List<HealthRecord> getRecordsByTimeRange(long start, long end);

    /**
     * Get total steps within a time range
     * @param start Start timestamp (unix seconds)
     * @param end End timestamp (unix seconds)
     * @return Total steps, or null if no records
     */
    @Query("SELECT SUM(steps) FROM health_records WHERE unix >= :start AND unix <= :end")
    Integer getTotalSteps(long start, long end);

    /**
     * Get the last non-zero heart rate measurement within a time range
     * @param start Start timestamp (unix seconds)
     * @param end End timestamp (unix seconds)
     * @return The last record with non-zero heart rate, or null if none found
     */
    @Query("SELECT * FROM health_records WHERE unix >= :start AND unix <= :end AND heartrate != 0 ORDER BY unix DESC LIMIT 1")
    HealthRecord getLastHeartRate(long start, long end);

    /**
     * Get the last non-zero blood oxygen measurement within a time range
     * @param start Start timestamp (unix seconds)
     * @param end End timestamp (unix seconds)
     * @return The last record with non-zero blood oxygen, or null if none found
     */
    @Query("SELECT * FROM health_records WHERE unix >= :start AND unix <= :end AND bloodoxygen != 0 ORDER BY unix DESC LIMIT 1")
    HealthRecord getLastBloodOxygen(long start, long end);

    /**
     * Get total number of records in the database
     * @return Count of all records
     */
    @Query("SELECT COUNT(*) FROM health_records")
    int getRecordCount();

    /**
     * Delete all records (for testing/reset purposes)
     */
    @Query("DELETE FROM health_records")
    void deleteAll();

    /**
     * Delete old records before a specific timestamp
     * @param beforeTimestamp Unix timestamp - records before this will be deleted
     * @return Number of records deleted
     */
    @Query("DELETE FROM health_records WHERE unix < :beforeTimestamp")
    int deleteOldRecords(long beforeTimestamp);

    /**
     * Check if a record with a specific unix timestamp already exists
     * Used for duplicate detection during import
     * @param unix Unix timestamp to check
     * @return True if exists, false otherwise
     */
    @Query("SELECT EXISTS(SELECT 1 FROM health_records WHERE unix = :unix LIMIT 1)")
    boolean existsByUnixTimestamp(long unix);
}
