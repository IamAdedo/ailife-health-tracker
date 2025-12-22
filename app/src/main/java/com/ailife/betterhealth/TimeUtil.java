package com.ailife.betterhealth;

import android.os.Build;

import java.time.LocalDateTime;
import java.util.Calendar;
import java.util.TimeZone;

public class TimeUtil {
    public static long getStartOfDayTimestamp() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            LocalDateTime startdate = LocalDateTime.of(LocalDateTime.now().getYear(), LocalDateTime.now().getMonth(),
                    LocalDateTime.now().getDayOfMonth(), 0, 0, 0);
            return startdate.atZone(TimeZone.getDefault().toZoneId()).toEpochSecond();
        } else {
            Calendar calendar = Calendar.getInstance();
            calendar.set(Calendar.HOUR_OF_DAY, 0);
            calendar.set(Calendar.MINUTE, 0);
            calendar.set(Calendar.SECOND, 0);
            calendar.set(Calendar.MILLISECOND, 0);
            return calendar.getTimeInMillis() / 1000L;
        }
    }
}
