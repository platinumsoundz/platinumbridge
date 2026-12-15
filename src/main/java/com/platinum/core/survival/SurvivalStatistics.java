package com.platinum.core.survival;

import com.platinum.core.profile.PlayerProfile;

/** Durable counters for personal survival history; values are elapsed seconds or event counts. */
public final class SurvivalStatistics {
    public static final String TIME_SURVIVED = "survival.stats.time-survived-seconds";
    public static final String DEHYDRATED_TIME = "survival.stats.dehydrated-seconds";
    public static final String TEMPERATURE_STRESS_TIME = "survival.stats.temperature-stress-seconds";
    public static final String INFECTION_TIME = "survival.stats.infection-seconds";
    public static final String INJURED_TIME = "survival.stats.injured-seconds";
    public static final String MEDICAL_TREATMENTS = "survival.stats.medical-treatments";
    public static final String FOOD_ILLNESSES = "survival.stats.food-illnesses";
    public static final String HYDRATION_RESTORED = "survival.stats.hydration-restored";
    public static final String EVENTS_SURVIVED = "survival.stats.events-survived";

    private SurvivalStatistics() { }

    public static void recordTick(PlayerProfile profile, long elapsedSeconds,
                                  boolean dehydrated, boolean temperatureStress,
                                  boolean infected, boolean injured) {
        if (elapsedSeconds < 0L || elapsedSeconds > 300L) {
            throw new IllegalArgumentException("Survival statistics tick must be between 0 and 300 seconds.");
        }
        profile.addLongStatistic(TIME_SURVIVED, elapsedSeconds);
        if (dehydrated) profile.addLongStatistic(DEHYDRATED_TIME, elapsedSeconds);
        if (temperatureStress) profile.addLongStatistic(TEMPERATURE_STRESS_TIME, elapsedSeconds);
        if (infected) profile.addLongStatistic(INFECTION_TIME, elapsedSeconds);
        if (injured) profile.addLongStatistic(INJURED_TIME, elapsedSeconds);
    }

    public static void recordMedicalTreatment(PlayerProfile profile) {
        profile.addLongStatistic(MEDICAL_TREATMENTS, 1L);
    }

    public static void recordFoodIllness(PlayerProfile profile) {
        profile.addLongStatistic(FOOD_ILLNESSES, 1L);
    }

    public static void recordEventSurvived(PlayerProfile profile) {
        profile.addLongStatistic(EVENTS_SURVIVED, 1L);
    }

    public static void recordHydration(PlayerProfile profile, long points) {
        if (points < 0L || points > 100L) throw new IllegalArgumentException("Hydration record must be 0–100.");
        profile.addLongStatistic(HYDRATION_RESTORED, points);
    }
}
