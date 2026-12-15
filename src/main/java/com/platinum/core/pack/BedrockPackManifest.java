package com.platinum.core.pack;

import java.util.Objects;
import java.util.UUID;

/**
 * Generates a Bedrock resource-pack manifest (format_version 2).
 *
 * <p>UUIDs and target engine version are supplied by the build configuration;
 * the generator does not guess which Bedrock release the host supports.</p>
 */
public record BedrockPackManifest(
        String name,
        String description,
        UUID headerUuid,
        UUID moduleUuid,
        PackVersion version,
        PackVersion minimumEngineVersion
) {

    public BedrockPackManifest {
        name = requireText(name, "name");
        description = requireText(description, "description");
        Objects.requireNonNull(headerUuid, "headerUuid");
        Objects.requireNonNull(moduleUuid, "moduleUuid");
        Objects.requireNonNull(version, "version");
        Objects.requireNonNull(minimumEngineVersion, "minimumEngineVersion");
        if (headerUuid.equals(moduleUuid)) {
            throw new IllegalArgumentException("Header and module UUIDs must be different");
        }
    }

    public String toJson() {
        return """
                {
                  "format_version": 2,
                  "header": {
                    "name": "%s",
                    "description": "%s",
                    "uuid": "%s",
                    "version": %s,
                    "min_engine_version": %s
                  },
                  "modules": [
                    {
                      "type": "resources",
                      "uuid": "%s",
                      "version": %s
                    }
                  ]
                }
                """.formatted(
                PackJson.escape(name),
                PackJson.escape(description),
                headerUuid,
                version.toJsonArray(),
                minimumEngineVersion.toJsonArray(),
                moduleUuid,
                version.toJsonArray()
        );
    }

    private static String requireText(String value, String field) {
        Objects.requireNonNull(value, field);
        if (value.isBlank()) {
            throw new IllegalArgumentException(field + " cannot be blank");
        }
        return value;
    }
}
