package com.platinum.core.profile;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PlayerOnboardingServiceTest {

    @Test
    void onboardingIsOptionalPlayerLedAndTracksStepsIdempotently() {
        PlayerOnboardingService service = new PlayerOnboardingService();
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());

        assertEquals(6, service.steps().size());
        assertFalse(service.isComplete(profile));
        assertEquals("profile.review", service.nextStep(profile).orElseThrow().id());

        assertTrue(service.complete(profile, "profile.review", 1_700_000_000_000L));
        assertFalse(service.complete(profile, "profile.review", 1_700_000_000_001L));
        assertEquals("controls.review", service.nextStep(profile).orElseThrow().id());
        assertEquals(1, profile.onboardingVersion());
    }

    @Test
    void snapshotRestoresOnlyOnboardingProgressAfterFailedSave() {
        PlayerOnboardingService service = new PlayerOnboardingService();
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        service.complete(profile, "profile.review", 1_700_000_000_000L);
        var before = service.snapshot(profile);

        service.complete(profile, "controls.review", 1_700_000_000_001L);
        service.skip(profile, 1_700_000_000_002L);
        service.restore(profile, before);

        assertTrue(profile.isOnboardingStepComplete("guide.profile.review"));
        assertFalse(profile.isOnboardingStepComplete("guide.controls.review"));
        assertFalse(service.isSkipped(profile));
        assertEquals(1, profile.onboardingVersion());
    }

    @Test
    void skipIsAnExplicitPersistedChoiceAndDoesNotInventCompletedSteps() {
        PlayerOnboardingService service = new PlayerOnboardingService();
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());

        assertTrue(service.skip(profile, 1_700_000_000_000L));
        assertTrue(service.isSkipped(profile));
        assertTrue(service.isComplete(profile));
        assertTrue(service.nextStep(profile).isEmpty());
        assertTrue(service.progress(profile).stream().noneMatch(PlayerOnboardingService.Progress::complete));
    }

    @Test
    void aPlayerCanResumeAfterSkippingWithoutLosingOtherProgress() {
        PlayerOnboardingService service = new PlayerOnboardingService();
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        service.complete(profile, "profile.review", 1_700_000_000_000L);
        service.skip(profile, 1_700_000_000_001L);

        assertTrue(service.resume(profile));
        assertFalse(service.isSkipped(profile));
        assertTrue(profile.isOnboardingStepComplete("guide.profile.review"));
        assertEquals("controls.review", service.nextStep(profile).orElseThrow().id());
    }

    @Test
    void unknownStepsAndInvalidTimestampsAreRejected() {
        PlayerOnboardingService service = new PlayerOnboardingService();
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());

        assertThrows(IllegalArgumentException.class,
                () -> service.complete(profile, "not-a-step", 1_700_000_000_000L));
        assertThrows(IllegalArgumentException.class,
                () -> service.complete(profile, "profile.review", 0L));
        assertThrows(IllegalArgumentException.class,
                () -> service.skip(profile, -1L));
    }
}
