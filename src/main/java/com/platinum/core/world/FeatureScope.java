package com.platinum.core.world;

/** The context at which one feature provider is authoritative. */
public enum FeatureScope {
    SERVER,
    PROFILE,
    WORLD,
    PLAYER,
    EVENT
}
