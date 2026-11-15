package com.platinum.config;

import org.bukkit.configuration.ConfigurationSection;

import java.util.Set;

/**
 * A service-owned participant in a validated live configuration transaction.
 *
 * Implementations must keep prepare side-effect free. apply() is called only
 * after the candidate configuration has replaced the active in-memory values.
 * rollback() must restore the participant's pre-transaction runtime state.
 * verify() must confirm that the requested candidate state is actually active.
 */
public interface ConfigReloadParticipant {
    /** Stable lowercase identifier used in diagnostics. */
    String participantId();

    /** Returns true only for configuration paths owned by this service. */
    boolean owns(String path);

    /**
     * Prepares an immutable change using the current and validated candidate
     * configurations. No runtime state may be changed during this method.
     */
    PreparedChange prepare(ConfigurationSection current,
                           ConfigurationSection candidate,
                           Set<String> changedPaths) throws Exception;

    interface PreparedChange {
        /** Applies the prepared runtime change. */
        void apply() throws Exception;

        /** Restores the exact pre-transaction runtime state. Must be safe after partial apply. */
        void rollback() throws Exception;

        /** Returns true only when the prepared candidate state is active. */
        boolean verify() throws Exception;
    }
}
