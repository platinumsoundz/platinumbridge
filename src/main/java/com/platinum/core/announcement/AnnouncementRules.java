package com.platinum.core.announcement;

import java.util.LinkedHashMap;
import java.util.Map;

/** Bounded per-key cooldown gate for world and global announcements. */
public final class AnnouncementRules {
    public static final int MAX_TRACKED_KEYS = 256;
    public static final long MAX_COOLDOWN_MILLIS = 24L * 60L * 60L * 1_000L;

    private final Map<String, Long> lastPublishedAt = new LinkedHashMap<>();

    public synchronized boolean allow(String key, long nowMillis, long cooldownMillis) {
        if (key == null || !key.matches("[a-z0-9._:-]{1,128}")
                || nowMillis < 0L || cooldownMillis < 0L
                || cooldownMillis > MAX_COOLDOWN_MILLIS) return false;

        Long previous = lastPublishedAt.get(key);
        if (previous != null) {
            if (nowMillis < previous || nowMillis - previous < cooldownMillis) return false;
        }
        if (cooldownMillis == 0L) return true;

        lastPublishedAt.remove(key);
        lastPublishedAt.put(key, nowMillis);
        while (lastPublishedAt.size() > MAX_TRACKED_KEYS) {
            String oldest = lastPublishedAt.keySet().iterator().next();
            lastPublishedAt.remove(oldest);
        }
        return true;
    }

    public synchronized int trackedKeyCount() {
        return lastPublishedAt.size();
    }

    public synchronized void clear() {
        lastPublishedAt.clear();
    }
}
