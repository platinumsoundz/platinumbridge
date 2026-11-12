package com.platinum.core.community;

/** Pure wall-clock cooldown policy for persisted player report submissions. */
public final class ReportCooldownRules {
    private ReportCooldownRules() { }

    public static boolean isActive(long lastSubmissionAt, long now, long cooldownMillis) {
        if (lastSubmissionAt <= 0L || cooldownMillis <= 0L) return false;
        if (now < lastSubmissionAt) return true;
        return now - lastSubmissionAt < cooldownMillis;
    }
}
