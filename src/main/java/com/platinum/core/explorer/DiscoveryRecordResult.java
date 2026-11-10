package com.platinum.core.explorer;

/** Result of attempting to add a first-discovery record. */
public enum DiscoveryRecordResult {
    CREATED,
    ALREADY_RECORDED,
    CAPACITY_REACHED,
    PERSISTENCE_FAILED
}
