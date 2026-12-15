package com.platinum.core.quest;

import java.time.LocalDate;
import java.time.temporal.WeekFields;
import java.util.Locale;

/** Stable UTC calendar keys for rotating challenges. */
public final class ChallengePeriods {
    private ChallengePeriods() { }

    public static long key(LocalDate date,String period) {
        if(date==null||period==null)return 0L;
        return switch(period.toLowerCase(Locale.ROOT)) {
            case "daily" -> date.toEpochDay();
            case "weekly" -> (long)WeekFields.ISO.weekBasedYear().getFrom(date)*100L
                    +WeekFields.ISO.weekOfWeekBasedYear().getFrom(date);
            case "monthly" -> (long)date.getYear()*100L+date.getMonthValue();
            default -> 0L;
        };
    }
}
