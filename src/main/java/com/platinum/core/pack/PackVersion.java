package com.platinum.core.pack;

/** Immutable three-part resource-pack version. */
public record PackVersion(int major, int minor, int patch) {

    public PackVersion {
        if (major < 0 || minor < 0 || patch < 0) {
            throw new IllegalArgumentException("Pack version components cannot be negative");
        }
    }

    @Override
    public String toString() {
        return major + "." + minor + "." + patch;
    }

    public String toJsonArray() {
        return "[" + major + ", " + minor + ", " + patch + "]";
    }
}
