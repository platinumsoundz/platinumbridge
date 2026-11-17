# FND-04BC — Keep Test Mode shutdown read-only — 2026-11-16

`Platinum.onDisable()` previously called `ConfigurationEngine.saveConfigurations()` unconditionally when the engine existed. The engine correctly rejected TEST scope, so no LIVE config write occurred, but shutdown then recorded a misleading configuration-save failure.

Shutdown now detects TEST scope and records an informational, session-scoped diagnostic that shared LIVE configuration was left unchanged. It calls `saveConfigurations()` only in LIVE scope. The existing configuration mutation guard remains in place as defense-in-depth.

No config file was changed. No build, tests, CI, runtime or deployment was performed.