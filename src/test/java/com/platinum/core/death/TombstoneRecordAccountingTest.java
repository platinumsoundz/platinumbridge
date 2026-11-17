package com.platinum.core.death;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TombstoneRecordAccountingTest {

    @Test
    void countsPrimaryAndBackupAsOneRecordAndIncludesBackupOnlyRecords() {
        Set<String> ids = TombstoneService.storedRecordIds(List.of(
                Path.of("one.yml"),
                Path.of("one.yml.bak"),
                Path.of("two.yml.bak"),
                Path.of("three.yml"),
                Path.of("four.yml.corrupt-archive")));

        assertEquals(Set.of("one", "two", "three"), ids);
    }

    @Test
    void ignoresTemporaryAndCorruptArchivesWhenCountingActiveRecords() {
        Set<String> ids = TombstoneService.storedRecordIds(List.of(
                Path.of("one.yml.tmp"),
                Path.of("two.yml.bak.tmp"),
                Path.of("three.yml.corrupt-123")));

        assertEquals(Set.of(), ids);
    }
}
