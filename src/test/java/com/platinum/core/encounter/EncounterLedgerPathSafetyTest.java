package com.platinum.core.encounter;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class EncounterLedgerPathSafetyTest {
    @TempDir
    Path directory;

    @Test
    void acceptsMissingAndRegularLedgerPaths() throws Exception {
        Path missing = directory.resolve("ledger.yml");
        assertTrue(EncounterDirector.isSafeLedgerPath(missing));

        Path regular = directory.resolve("regular.yml");
        Files.writeString(regular, "encounters: {}\\n");
        assertTrue(EncounterDirector.isSafeLedgerPath(regular));
    }

    @Test
    void rejectsSymbolicLinkLedgerPaths() throws Exception {
        Path target = directory.resolve("target.yml");
        Files.writeString(target, "encounters: {}\\n");
        Path link = directory.resolve("ledger.yml");
        Files.createSymbolicLink(link, target.getFileName());

        assertFalse(EncounterDirector.isSafeLedgerPath(link));
    }


    @Test
    void rejectsLedgerPathsInsideSymbolicLinkDirectories() throws Exception {
        Path realDirectory = directory.resolve("real");
        Files.createDirectory(realDirectory);
        Path linkDirectory = directory.resolve("linked");
        Files.createSymbolicLink(linkDirectory, realDirectory.getFileName());

        assertFalse(EncounterDirector.isSafeLedgerPath(linkDirectory.resolve("ledger.yml")));
    }

    @Test
    void rejectsDirectoriesAsLedgerFiles() throws Exception {
        Path directoryPath = directory.resolve("ledger.yml");
        Files.createDirectory(directoryPath);

        assertFalse(EncounterDirector.isSafeLedgerPath(directoryPath));
    }
}
