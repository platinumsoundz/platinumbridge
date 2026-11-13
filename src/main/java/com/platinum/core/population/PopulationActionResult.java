package com.platinum.core.population;

/** Explicit result returned by a registered NPC interaction. */
public record PopulationActionResult(Status status, String message) {
    public enum Status { SUCCESS, DENIED, UNAVAILABLE, FAILED }

    public PopulationActionResult {
        if (status == null) throw new NullPointerException("status");
        if (message == null || message.isBlank() || message.length() > 256) {
            throw new IllegalArgumentException("Action result message must contain 1..256 characters.");
        }
    }

    public static PopulationActionResult denied(String message) {
        return new PopulationActionResult(Status.DENIED, message);
    }
}
