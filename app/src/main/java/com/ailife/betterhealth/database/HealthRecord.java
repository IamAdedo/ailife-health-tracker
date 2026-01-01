package com.ailife.betterhealth.database;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
    tableName = "health_records",
    indices = {
        @Index(value = {"unix"}),
        @Index(value = {"unix", "steps"}),
        @Index(value = {"unix", "heartrate"}),
        @Index(value = {"unix", "bloodoxygen"})
    }
)
public class HealthRecord {

    @PrimaryKey(autoGenerate = true)
    private long id;

    @ColumnInfo(name = "time")
    private String time;

    @ColumnInfo(name = "steps")
    private int steps;

    @ColumnInfo(name = "heartrate")
    private int heartrate;

    @ColumnInfo(name = "bloodoxygen")
    private int bloodoxygen;

    @ColumnInfo(name = "unix")
    private long unix;

    // Constructor
    public HealthRecord(long id, String time, int steps, int heartrate, int bloodoxygen, long unix) {
        this.id = id;
        this.time = time;
        this.steps = steps;
        this.heartrate = heartrate;
        this.bloodoxygen = bloodoxygen;
        this.unix = unix;
    }

    // Getters and Setters
    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getTime() {
        return time;
    }

    public void setTime(String time) {
        this.time = time;
    }

    public int getSteps() {
        return steps;
    }

    public void setSteps(int steps) {
        this.steps = steps;
    }

    public int getHeartrate() {
        return heartrate;
    }

    public void setHeartrate(int heartrate) {
        this.heartrate = heartrate;
    }

    public int getBloodoxygen() {
        return bloodoxygen;
    }

    public void setBloodoxygen(int bloodoxygen) {
        this.bloodoxygen = bloodoxygen;
    }

    public long getUnix() {
        return unix;
    }

    public void setUnix(long unix) {
        this.unix = unix;
    }
}
