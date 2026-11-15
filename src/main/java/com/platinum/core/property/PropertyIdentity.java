package com.platinum.core.property;

import java.util.UUID;

/** Strict UUID parsing for persisted property and siege identities. */
final class PropertyIdentity {

    private PropertyIdentity() { }

    static UUID parseCanonicalUuid(String value) {
        if (value == null) throw new IllegalArgumentException("UUID value is missing.");
        try {
            UUID parsed = UUID.fromString(value);
            if (!parsed.toString().equalsIgnoreCase(value)) {
                throw new IllegalArgumentException("UUID value is not in canonical form.");
            }
            return parsed;
        } catch (IllegalArgumentException invalid) {
            throw new IllegalArgumentException("Invalid canonical UUID value.", invalid);
        }
    }
}
