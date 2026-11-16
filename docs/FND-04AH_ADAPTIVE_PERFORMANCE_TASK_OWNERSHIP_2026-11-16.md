# FND-04AH — Adaptive performance callback ownership — 2026-11-16

`AdaptivePerformanceService` already owned its repeating sampler through `AutoCloseable`, but the optional dropped-item notice callback and asynchronous audit append were direct untracked scheduler tasks. Both now route through a shared owned-task scheduler that tracks pending Bukkit task handles and removes completed tasks safely, including the fast asynchronous-completion race.

`close()` now cancels the periodic sampler, cancels all pending one-shot/async tasks and unregisters the service's Bukkit listeners. The service lifecycle flag is visible to callbacks so work that has not started is discarded after close.

The performance controller remains observation-first: the dropped-item callback only sends optional notices, and the audit task appends the existing performance message. No item cleanup, third-party setting changes or player inventory changes were introduced.

An already-running asynchronous file write may finish while shutdown is in progress; Bukkit task cancellation cannot retroactively undo work already executing. This is not a transactional guarantee for in-flight I/O.

Tests/build were not run. No performance settings, player state, deployment, JAR, merge or release was changed.