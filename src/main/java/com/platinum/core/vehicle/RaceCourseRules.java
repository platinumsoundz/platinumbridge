package com.platinum.core.vehicle;

/** Pure checkpoint ordering rules shared by the vehicle event handler and tests. */
public final class RaceCourseRules {
    private RaceCourseRules() { }

    public enum Stage { IDLE, STARTED, CHECKPOINT_PASSED }
    public enum Marker { START, CHECKPOINT, FINISH }

    public static Stage advance(Stage current, Marker marker) {
        if (current == null || marker == null) throw new IllegalArgumentException("Race stage and marker are required.");
        return switch (marker) {
            case START -> Stage.STARTED;
            case CHECKPOINT -> current == Stage.STARTED ? Stage.CHECKPOINT_PASSED : current;
            case FINISH -> current == Stage.CHECKPOINT_PASSED ? Stage.IDLE : current;
        };
    }

    public static boolean canFinish(Stage stage) {
        return stage == Stage.CHECKPOINT_PASSED;
    }
}
