package com.platinum.core.integration;

/** A deliberately read-only adapter for an optional legacy plugin. */
public interface LegacyPluginAdapter {
    String id();
    String pluginName();
    AdapterObservation inspect(PluginLookup lookup);
}
