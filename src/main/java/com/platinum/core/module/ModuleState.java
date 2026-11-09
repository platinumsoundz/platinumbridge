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
    DISABLING,
    DISABLED
}
