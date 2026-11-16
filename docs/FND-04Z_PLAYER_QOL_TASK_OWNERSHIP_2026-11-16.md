# FND-04Z — Player quality-of-life delayed task ownership — 2026-11-16

`PlayerQualityOfLife` already owned and cancelled its repeating status task, but its join initialisation and post-consumption feedback callbacks were scheduled as untracked one-shot tasks. The service now tracks those delayed tasks in a concurrent set and routes both through one guarded scheduling helper.

On disable, the repeating task and all pending one-shot tasks are cancelled before listener unregistration and per-player state cleanup. Completed callbacks remove their own task handle; callbacks also recheck the service and plugin enabled state before running. A scheduler shutdown race is handled without leaving a retained task handle.

This closes the two delayed-task ownership gaps inside `PlayerQualityOfLife`. It does not claim that the wider legacy callback inventory is complete. `PlatinumMenu`, Feedback Centre, quest dialogue, spawn/community callbacks, mob-profile callbacks and legacy mechanics still require their own lifecycle/scope review.

Tests/build were not run. This is a source-only lifecycle hardening change; no live player state, deployment, JAR, merge or release was touched.