package com.platinum.core.pack;

import java.util.Objects;

/**
 * Generates Java Edition pack.mcmeta.
 *
 * <p>The pack format is supplied by the build target rather than inferred
 * from the installed server, allowing the same source to build versioned packs.</p>
 */
public record JavaPackMetadata(int packFormat, String description) {

    public JavaPackMetadata {
        if (packFormat < 1) {
            throw new IllegalArgumentException("packFormat must be positive");
        }
        Objects.requireNonNull(description, "description");
        if (description.isBlank()) {
            throw new IllegalArgumentException("description cannot be blank");
        }
    }

    public String toJson() {
        return """
                {
                  "pack": {
                    "pack_format": %d,
                    "description": "%s"
                  }
                }
                """.formatted(packFormat, PackJson.escape(description));
    }
}
