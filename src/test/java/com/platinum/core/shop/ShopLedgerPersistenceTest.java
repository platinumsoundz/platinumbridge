package com.platinum.core.shop;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ShopLedgerPersistenceTest {

    @TempDir
    Path temporaryDirectory;

    private ShopLedgerPersistence store(String name) {
        return new ShopLedgerPersistence(temporaryDirectory.resolve(name + ".yml"), name);
    }

    private static YamlConfiguration yaml(String state) {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("state", state);
        return yaml;
    }


    @Test
    void recoversFromSymlinkedPrimaryAndRejectsSymlinkedBackup() throws Exception {
        Path primary = temporaryDirectory.resolve("orders.yml");
        Path backup = temporaryDirectory.resolve("orders.yml.bak");
        Path outside = temporaryDirectory.resolve("outside.yml");
        Files.writeString(backup, yaml("known-good").saveToString());
        Files.writeString(outside, "external target remains untouched");
        ShopLedgerPersistence persistence = store("orders");
        try {
            Files.createSymbolicLink(primary, outside);
        } catch (UnsupportedOperationException | SecurityException | java.io.IOException unsupported) {
            Assumptions.assumeTrue(false, "Symbolic links are not supported in this test environment.");
            return;
        }
        assertEquals("known-good", persistence.load().getString("state"));
        persistence.save(yaml("updated"));
        assertEquals("external target remains untouched", Files.readString(outside));
        assertEquals("updated", YamlConfiguration.loadConfiguration(primary.toFile()).getString("state"));
        assertEquals("known-good", YamlConfiguration.loadConfiguration(backup.toFile()).getString("state"));

        Files.delete(backup);
        Files.createSymbolicLink(backup, outside);
        assertThrows(java.io.IOException.class, () -> store("orders").save(yaml("blocked")));
    }

    @Test
    void rejectsSymlinkedLedgerParentDirectory() throws Exception {
        Path real = temporaryDirectory.resolve("real");
        Files.createDirectory(real);
        Path linked = temporaryDirectory.resolve("linked");
        try {
            Files.createSymbolicLink(linked, real.getFileName());
        } catch (UnsupportedOperationException | SecurityException | java.io.IOException unsupported) {
            Assumptions.assumeTrue(false, "Symbolic links are not supported in this test environment.");
            return;
        }
        assertThrows(java.io.IOException.class, () -> new ShopLedgerPersistence(
                linked.resolve("orders.yml"), "orders").load());
        assertFalse(Files.exists(real.resolve("orders.yml")));
    }

    @Test
    void missingPrimaryLoadsBackup() throws Exception {
        Files.writeString(temporaryDirectory.resolve("orders.yml.bak"), yaml("known-good").saveToString());
        assertEquals("known-good", store("orders").load().getString("state"));
    }

    @Test
    void malformedPrimaryRecoversAndKeepsOriginalUntilSave() throws Exception {
        Path primary = temporaryDirectory.resolve("sales.yml");
        Path backup = temporaryDirectory.resolve("sales.yml.bak");
        Files.writeString(primary, "state: [broken");
        String damaged = Files.readString(primary);
        Files.writeString(backup, yaml("known-good").saveToString());

        assertEquals("known-good", store("sales").load().getString("state"));
        assertEquals(damaged, Files.readString(primary));
    }

    @Test
    void recoveredSaveArchivesCorruptPrimaryAndPreservesGoodBackup() throws Exception {
        Path primary = temporaryDirectory.resolve("sales.yml");
        Path backup = temporaryDirectory.resolve("sales.yml.bak");
        String damaged = "state: [broken";
        Files.writeString(primary, damaged);
        Files.writeString(backup, yaml("known-good").saveToString());

        ShopLedgerPersistence store = store("sales");
        store.load();
        store.save(yaml("updated"));

        assertEquals("updated", YamlConfiguration.loadConfiguration(primary.toFile()).getString("state"));
        assertEquals("known-good", YamlConfiguration.loadConfiguration(backup.toFile()).getString("state"));
        try (var files = Files.list(temporaryDirectory)) {
            Path archive = files.filter(path -> path.getFileName().toString()
                    .startsWith("sales.yml.corrupt-")).findFirst().orElseThrow();
            assertEquals(damaged, Files.readString(archive));
        }
    }


    @Test
    void semanticPrimaryCorruptionRecoversOnlyFromSemanticallyValidBackup() throws Exception {
        Path primary = temporaryDirectory.resolve("semantic.yml");
        Path backup = temporaryDirectory.resolve("semantic.yml.bak");
        String damaged = "state: invalid-schema\\n";
        Files.writeString(primary, damaged);
        Files.writeString(backup, yaml("known-good").saveToString());
        ShopLedgerPersistence persistence = store("semantic");
        ShopLedgerPersistence.Validator validator = candidate -> {
            if (!"known-good".equals(candidate.getString("state"))
                    && !"updated".equals(candidate.getString("state"))) {
                throw new java.io.IOException("semantic schema invalid");
            }
        };

        assertEquals("known-good", persistence.load(validator).getString("state"));
        persistence.save(yaml("updated"), validator);

        assertEquals("updated", YamlConfiguration.loadConfiguration(primary.toFile()).getString("state"));
        assertEquals("known-good", YamlConfiguration.loadConfiguration(backup.toFile()).getString("state"));
        try (var files = Files.list(temporaryDirectory)) {
            Path archive = files.filter(path -> path.getFileName().toString()
                    .startsWith("semantic.yml.corrupt-")).findFirst().orElseThrow();
            assertEquals(damaged, Files.readString(archive));
        }
    }

    @Test
    void rejectsSemanticallyInvalidReplacementWithoutChangingPrimaryOrBackup() throws Exception {
        Path primary = temporaryDirectory.resolve("guarded.yml");
        Path backup = temporaryDirectory.resolve("guarded.yml.bak");
        Files.writeString(primary, yaml("known-good").saveToString());
        Files.writeString(backup, yaml("older-good").saveToString());
        String originalPrimary = Files.readString(primary);
        String originalBackup = Files.readString(backup);
        ShopLedgerPersistence persistence = store("guarded");
        ShopLedgerPersistence.Validator validator = candidate -> {
            if (!"known-good".equals(candidate.getString("state"))) {
                throw new java.io.IOException("semantic schema invalid");
            }
        };

        assertThrows(java.io.IOException.class, () -> persistence.save(yaml("invalid"), validator));
        assertEquals(originalPrimary, Files.readString(primary));
        assertEquals(originalBackup, Files.readString(backup));
    }


    @Test
    void rejectsSemanticallyInvalidBackupWhenPrimaryIsAlsoInvalid() throws Exception {
        Path primary = temporaryDirectory.resolve("both.yml");
        Path backup = temporaryDirectory.resolve("both.yml.bak");
        Files.writeString(primary, yaml("bad-primary").saveToString());
        Files.writeString(backup, yaml("bad-backup").saveToString());
        ShopLedgerPersistence.Validator validator = candidate -> {
            if (!"known-good".equals(candidate.getString("state"))) {
                throw new java.io.IOException("semantic schema invalid");
            }
        };

        assertThrows(java.io.IOException.class, () -> store("both").load(validator));
        assertEquals("bad-primary", YamlConfiguration.loadConfiguration(primary.toFile()).getString("state"));
        assertEquals("bad-backup", YamlConfiguration.loadConfiguration(backup.toFile()).getString("state"));
    }

    @Test
    void malformedPrimaryWithoutBackupFailsClosed() throws Exception {
        Path primary = temporaryDirectory.resolve("orders.yml");
        Files.writeString(primary, "state: [broken");
        assertThrows(java.io.IOException.class, () -> store("orders").load());
        assertEquals("state: [broken", Files.readString(primary));
    }

    @Test
    void rejectsMalformedUtf8AndPreservesTheShopLedgerPrimary() throws Exception {
        Path primary = temporaryDirectory.resolve("malformed-orders.yml");
        byte[] malformed = new byte[] { 's', 'c', 'h', 'e', 'm', 'a', ':', ' ', '1', (byte) 0xC3 };
        Files.write(primary, malformed);

        assertThrows(java.io.IOException.class, () -> store("malformed-orders").load());
        assertArrayEquals(malformed, Files.readAllBytes(primary));
    }


}
