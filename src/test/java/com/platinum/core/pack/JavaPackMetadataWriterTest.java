package com.platinum.core.pack;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class JavaPackMetadataWriterTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void writesPackMetadataFile() throws Exception {
        JavaPackMetadata metadata = new JavaPackMetadata(15, "PlatinumBridge assets");
        Path output = temporaryDirectory.resolve("java-pack");

        Path result = JavaPackMetadataWriter.write(metadata, output);

        assertEquals(output.resolve("pack.mcmeta").toAbsolutePath().normalize(), result);
        assertTrue(Files.readString(result).contains("\"pack_format\": 15"));
    }
}
