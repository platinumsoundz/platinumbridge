package com.platinum.core.module;

/**
 * Runtime state for a PlatinumBridge module.
 */
public enum ModuleState {
    REGISTERED,
    ENABLING,
    ENABLED,
    DEGRADED,
    FAILED,
    BLOCKED,
    DISABLING,
    DISABLED
}
