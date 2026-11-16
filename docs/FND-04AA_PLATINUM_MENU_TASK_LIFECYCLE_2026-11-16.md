# FND-04AA — Platinum Menu task lifecycle ownership — 2026-11-16

`PlatinumMenu` now owns every delayed/synchronous Bukkit task it schedules. The previous direct scheduler calls have been consolidated behind one helper that:

- Refuses new work after close or plugin shutdown begins.
- Tracks each scheduled task handle.
- Removes a completed task from the tracking set.
- Rechecks plugin/menu lifecycle state before invoking the callback.
- Handles scheduler shutdown races without leaving a retained task.

The menu now implements `AutoCloseable`. `close()` cancels outstanding tasks, clears pending chat/settlement state and unregisters its Bukkit listeners. `Platinum.onDisable()` calls this close method before module shutdown.

This covers the six scheduler call sites found in `PlatinumMenu` at this source checkpoint. It does not claim that all asynchronous work across the plugin has been migrated. Feedback Centre's async-chat handoff, global bootstrap callbacks, quest dialogue, spawn/community callbacks and mob-profile callbacks remain separate audit targets.

No new menu behaviour or economy transaction logic was intentionally changed. Tests/build were not run; no live player inventory, server, deployment, JAR, merge or release was touched.