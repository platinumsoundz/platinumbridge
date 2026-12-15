package com.platinum.core.setup;

import com.platinum.config.ConfigSchema;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;

/**
 * Production YAML adapter for the exact-byte setup workflow.
 *
 * Parsing always consumes the supplied byte array; it never reopens config.yml.
 * Candidate serialization operates on a disposable YamlConfiguration and is
 * accepted only when reparsing the emitted bytes yields the exact expected
 * allowlisted setup snapshot.
 */
public final class ServerSetupYamlCodec {
    private ServerSetupYamlCodec() { }

    public static YamlConfiguration parseConfiguration(byte[] exactBytes) throws IOException {
        Objects.requireNonNull(exactBytes, "exactBytes");
        if (exactBytes.length == 0 || exactBytes.length > ServerSetupConfigCapture.MAX_CONFIG_BYTES) {
            throw new IOException("Configuration bytes are empty or exceed the 8 MiB limit");
        }
        final String yaml;
        try {
            yaml = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(exactBytes)).toString();
        } catch (CharacterCodingException malformed) {
            throw new IOException("Configuration is not valid UTF-8", malformed);
        }
        YamlConfiguration configuration = new YamlConfiguration();
        // Preserve operator comments when the isolated candidate is serialized.
        configuration.options().parseComments(true);
        try {
            configuration.loadFromString(yaml);
        } catch (InvalidConfigurationException malformed) {
            throw new IOException("Configuration YAML could not be parsed", malformed);
        }
        List<ConfigSchema.ValidationIssue> issues = ConfigSchema.validate(configuration);
        if (!issues.isEmpty()) {
            throw new IOException("Configuration contains invalid schema values: "
                    + issues.stream().limit(8).map(ConfigSchema.ValidationIssue::path).toList());
        }
        return configuration;
    }

    public static ServerSetupSnapshot parseSnapshot(byte[] exactBytes) throws IOException {
        return ServerSetupSnapshotReader.capture(parseConfiguration(exactBytes));
    }

    public static byte[] serializePreparedCandidate(
            byte[] exactOriginalBytes,
            ServerSetupConfigurationWriter.PreparedWrite prepared,
            long nowEpochMillis) throws IOException {
        Objects.requireNonNull(prepared, "prepared");
        YamlConfiguration candidate = parseConfiguration(exactOriginalBytes);
        try {
            ServerSetupConfigurationWriter.applyToCandidate(candidate, prepared, nowEpochMillis);
        } catch (IllegalArgumentException | IllegalStateException failure) {
            throw new IOException("Approved setup changes could not be applied to the isolated YAML candidate", failure);
        }

        String serialized = candidate.saveToString();
        byte[] bytes = serialized.getBytes(StandardCharsets.UTF_8);
        if (bytes.length == 0 || bytes.length > ServerSetupConfigCapture.MAX_CONFIG_BYTES) {
            throw new IOException("Serialized setup candidate is empty or exceeds the 8 MiB limit");
        }
        ServerSetupSnapshot reparsed = parseSnapshot(bytes);
        if (!reparsed.snapshotFingerprint().equals(prepared.expectedResultSnapshot().snapshotFingerprint())) {
            throw new IOException("Serialized YAML candidate does not round-trip to the exact approved setup snapshot");
        }
        return bytes;
    }
}
