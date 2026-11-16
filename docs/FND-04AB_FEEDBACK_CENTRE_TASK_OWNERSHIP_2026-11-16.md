# FND-04AB — Feedback Centre async task ownership — 2026-11-16

`FeedbackCentre` previously handed asynchronous chat submissions to an untracked one-shot Bukkit task. It now owns that task handle, checks service/plugin lifecycle state before running the submission, and cancels outstanding work on close.

The service now implements `AutoCloseable`. Its close method cancels pending tasks, clears pending feedback prompts and cooldown state, and unregisters its listener. `Platinum.onDisable()` closes Feedback Centre alongside PlayerQualityOfLife and PlatinumMenu.

The submission still moves from the asynchronous chat event to the server thread before looking up the player or writing the feedback record. Existing validation, cooldown and bounded file-write behaviour is unchanged.

This closes the Feedback Centre's one scheduled async-chat handoff. It does not prove all plugin callbacks are owned: other global event handlers, quest dialogue, spawn/community callbacks, mob-profile callbacks and legacy mechanics remain under review.

No tests/build were run. No feedback records, player data, deployment, JAR, merge or release were changed.