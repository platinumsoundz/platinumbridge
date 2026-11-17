# FND-04BJ — Guard public player-facing and API constructors in Test Mode — 2026-11-16

Even with bootstrap registration disabled, a third-party plugin holding the Platinum instance could directly construct some public player-facing services or the default API facade. Those constructors did not all check the captured scope.

Added fail-closed constructor checks to:

- `DefaultPlatinumApi` — prevents direct construction of the public API facade in TEST.
- `AtlasCommand` — prevents a direct Atlas command instance in TEST.
- `FeedbackCentre` — prevents a direct player feedback writer in TEST.
- `PlatinumMenu` — prevents a direct player inventory/menu listener in TEST.
- `PlayerQualityOfLife` — prevents direct player state/listener monitoring in TEST.

These are in addition to the existing bootstrap skips. The owner setup command and safe read-only catalogue remain the only intended command surface.

## Limits

These checks close known first-party constructors only. They do not sandbox arbitrary third-party plugins, reflection, direct Bukkit APIs or path-only persistence constructors. The external plugin/direct caller boundary remains UNVERIFIED; the global TEST activation barrier remains closed.

No tests/build/runtime were run.