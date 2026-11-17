package com.platinum.core.survival;

import com.platinum.core.setup.TestModeStorageScope;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class EventDirectorScopedStorageTest {
    @TempDir Path directory;

    @Test
    void eventScheduleAndRewardClaimsStayWithinTheirCapturedScope() throws Exception {
        TestModeStorageScope firstScope = TestModeStorageScope.test(UUID.randomUUID());
        TestModeStorageScope secondScope = TestModeStorageScope.test(UUID.randomUUID());

        EventDirectorStore live = new EventDirectorStore(directory);
        EventDirectorStore first = new EventDirectorStore(directory, firstScope);
        EventDirectorStore second = new EventDirectorStore(directory, secondScope);
        first.save(new EventDirectorService());

        assertFalse(live.loadInto(new EventDirectorService()));
        assertTrue(first.loadInto(new EventDirectorService()));
        assertFalse(second.loadInto(new EventDirectorService()));
        assertTrue(Files.exists(directory.resolve(firstScope.namespaceSegment())
                .resolve("events/director.yml")));
    }
}
