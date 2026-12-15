package com.platinum.core.survival;

import com.platinum.core.profile.PlayerProfile;
import org.junit.jupiter.api.Test;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class SurvivalStatisticsTest {
    @Test
    void recordsSurvivalAndExposureTimeSeparately() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        SurvivalStatistics.recordTick(profile, 10L, true, false, true, true);
        SurvivalStatistics.recordTick(profile, 10L, false, true, false, false);
        assertEquals(20L, profile.longStatistic(SurvivalStatistics.TIME_SURVIVED));
        assertEquals(10L, profile.longStatistic(SurvivalStatistics.DEHYDRATED_TIME));
        assertEquals(10L, profile.longStatistic(SurvivalStatistics.TEMPERATURE_STRESS_TIME));
        assertEquals(10L, profile.longStatistic(SurvivalStatistics.INFECTION_TIME));
        assertEquals(10L, profile.longStatistic(SurvivalStatistics.INJURED_TIME));
    }

    @Test
    void recordsTreatmentIllnessAndHydrationCounters() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        SurvivalStatistics.recordMedicalTreatment(profile);
        SurvivalStatistics.recordMedicalTreatment(profile);
        SurvivalStatistics.recordFoodIllness(profile);
        SurvivalStatistics.recordEventSurvived(profile);
        SurvivalStatistics.recordHydration(profile, 30L);
        assertEquals(2L, profile.longStatistic(SurvivalStatistics.MEDICAL_TREATMENTS));
        assertEquals(1L, profile.longStatistic(SurvivalStatistics.FOOD_ILLNESSES));
        assertEquals(1L, profile.longStatistic(SurvivalStatistics.EVENTS_SURVIVED));
        assertEquals(30L, profile.longStatistic(SurvivalStatistics.HYDRATION_RESTORED));
    }

    @Test
    void rejectsInvalidElapsedTimeAndHydrationValues() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        assertThrows(IllegalArgumentException.class,
                () -> SurvivalStatistics.recordTick(profile, 301L, false, false, false, false));
        assertThrows(IllegalArgumentException.class,
                () -> SurvivalStatistics.recordHydration(profile, 101L));
    }
}
