package com.platinum.core.quest;

import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class ChallengePeriodsTest {
    @Test void dailyKeyChangesAtUtcDateBoundary() {
        assertNotEquals(ChallengePeriods.key(LocalDate.of(2026,11,10),"daily"),
                ChallengePeriods.key(LocalDate.of(2026,11,11),"daily"));
    }

    @Test void weeklyKeyUsesIsoWeekYearAcrossNewYear() {
        assertEquals(ChallengePeriods.key(LocalDate.of(2026,12,31),"weekly"),
                ChallengePeriods.key(LocalDate.of(2027,1,1),"weekly"));
        assertNotEquals(ChallengePeriods.key(LocalDate.of(2027,1,1),"weekly"),
                ChallengePeriods.key(LocalDate.of(2027,1,4),"weekly"));
    }

    @Test void monthlyKeyChangesOnlyAtMonthBoundary() {
        assertEquals(ChallengePeriods.key(LocalDate.of(2026,11,1),"monthly"),
                ChallengePeriods.key(LocalDate.of(2026,11,30),"monthly"));
        assertNotEquals(ChallengePeriods.key(LocalDate.of(2026,11,30),"monthly"),
                ChallengePeriods.key(LocalDate.of(2026,12,1),"monthly"));
    }

    @Test void unknownPeriodIsStableZero() {
        assertEquals(0,ChallengePeriods.key(LocalDate.of(2026,11,10),"seasonal"));
    }
}
