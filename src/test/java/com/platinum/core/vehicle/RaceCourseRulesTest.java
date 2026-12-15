package com.platinum.core.vehicle;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RaceCourseRulesTest {
    @Test
    void checkpointCannotStartOrCompleteRace() {
        assertEquals(RaceCourseRules.Stage.IDLE,
                RaceCourseRules.advance(RaceCourseRules.Stage.IDLE, RaceCourseRules.Marker.CHECKPOINT));
        assertFalse(RaceCourseRules.canFinish(RaceCourseRules.Stage.IDLE));
    }

    @Test
    void finishRequiresStartAndCheckpointInOrder() {
        RaceCourseRules.Stage started = RaceCourseRules.advance(
                RaceCourseRules.Stage.IDLE, RaceCourseRules.Marker.START);
        assertEquals(RaceCourseRules.Stage.STARTED, started);
        assertFalse(RaceCourseRules.canFinish(started));

        RaceCourseRules.Stage checkpoint = RaceCourseRules.advance(started, RaceCourseRules.Marker.CHECKPOINT);
        assertEquals(RaceCourseRules.Stage.CHECKPOINT_PASSED, checkpoint);
        assertTrue(RaceCourseRules.canFinish(checkpoint));
        assertEquals(RaceCourseRules.Stage.IDLE,
                RaceCourseRules.advance(checkpoint, RaceCourseRules.Marker.FINISH));
    }

    @Test
    void startingAgainResetsAnIncompleteCourse() {
        RaceCourseRules.Stage started = RaceCourseRules.advance(
                RaceCourseRules.Stage.STARTED, RaceCourseRules.Marker.START);
        assertEquals(RaceCourseRules.Stage.STARTED, started);
        assertFalse(RaceCourseRules.canFinish(started));
    }
}
