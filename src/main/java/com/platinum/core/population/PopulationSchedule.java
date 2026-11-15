package com.platinum.core.population;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Validated Minecraft-day routine schedule for inhabitants and future service
 * NPCs. Times use world ticks (0..23999), not server wall-clock time.
 * Schedules are immutable value objects and compare by action/window content.
 */
public final class PopulationSchedule {
    public static final int TICKS_PER_DAY = 24_000;

    public enum Action {
        IDLE,
        ROAM,
        PATROL,
        GUARD,
        GATHER,
        TRADE,
        ASSIST,
        REST,
        RETURN_HOME
    }

    public record Window(int startInclusive, int endExclusive, Action action,
                         int routeIndex) {
        public Window {
            if (startInclusive < 0 || endExclusive > TICKS_PER_DAY
                    || startInclusive >= endExclusive) {
                throw new IllegalArgumentException("Schedule windows must be inside one Minecraft day.");
            }
            Objects.requireNonNull(action, "action");
            if (routeIndex < -1 || routeIndex > 31) {
                throw new IllegalArgumentException("Schedule route index must be -1..31.");
            }
        }

        public boolean contains(int worldTime) {
            int time = Math.floorMod(worldTime, TICKS_PER_DAY);
            return time >= startInclusive && time < endExclusive;
        }
    }

    private final Action defaultAction;
    private final List<Window> windows;

    public PopulationSchedule(Action defaultAction, List<Window> windows) {
        this.defaultAction = Objects.requireNonNull(defaultAction, "defaultAction");
        Objects.requireNonNull(windows, "windows");
        if (windows.size() > 24) {
            throw new IllegalArgumentException("A daily routine may contain at most 24 windows.");
        }
        List<Window> sorted = new ArrayList<>(windows);
        sorted.sort(Comparator.comparingInt(Window::startInclusive));
        int previousEnd = -1;
        for (Window window : sorted) {
            Objects.requireNonNull(window, "window");
            if (window.startInclusive() < previousEnd) {
                throw new IllegalArgumentException("Daily routine windows cannot overlap.");
            }
            previousEnd = window.endExclusive();
        }
        this.windows = List.copyOf(sorted);
    }

    public Action defaultAction() { return defaultAction; }
    public List<Window> windows() { return windows; }

    public Window windowAt(int worldTime) {
        int time = Math.floorMod(worldTime, TICKS_PER_DAY);
        return windows.stream().filter(window -> window.contains(time)).findFirst().orElse(null);
    }

    public Action actionAt(int worldTime) {
        Window window = windowAt(worldTime);
        return window == null ? defaultAction : window.action();
    }

    public Optional<Integer> routeIndexAt(int worldTime) {
        Window window = windowAt(worldTime);
        return window == null || window.routeIndex() < 0
                ? Optional.empty() : Optional.of(window.routeIndex());
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof PopulationSchedule schedule)) return false;
        return defaultAction == schedule.defaultAction && windows.equals(schedule.windows);
    }

    @Override
    public int hashCode() {
        return Objects.hash(defaultAction, windows);
    }
}
