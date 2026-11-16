# FND-04AI — Adaptive performance LIVE-only bootstrap — 2026-11-16

`AdaptivePerformanceService` writes an audit log to a plugin-global `performance/adaptive-audit.log` path and samples live server workload. Its task lifecycle is now owned, but its audit destination and observations are not partitioned by Test Mode session.

The main bootstrap now skips construction/start of this service under TEST scope and logs the reason. LIVE startup remains unchanged. This prevents a future TEST runtime from appending session-related monitoring records into the LIVE audit file.

The registry TEST activation barrier remains unconditional. No Test Mode runtime was enabled and no performance audit file was read or changed.