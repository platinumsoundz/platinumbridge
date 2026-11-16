# FND-04AD — Legacy mechanics listener lifecycle — 2026-11-16

`MechanicsManager` now owns the exact legacy Bukkit listener instances it registers. Registration is routed through a single helper; if any registration fails, the helper unregisters a partially registered listener and the manager rolls back every listener already added during that initialisation attempt.

`shutdown()` now unregisters all owned listeners, clears the list and drops the Step Counter handler reference. Initialisation is idempotent, and a failed partial initialisation can no longer leave earlier legacy listeners active while the bootstrap stage reports failure.

The manager also refuses to register legacy mechanics when the registry scope is TEST. The main bootstrap already skips construction/initialisation of this LIVE-only service under TEST scope; the internal guard is defence in depth.

No direct scheduler calls were found in the eight legacy mechanics handler source files during this pass. This is listener lifecycle ownership, not proof that all handler state/cooldowns or every global Bukkit callback is isolated.

Tests/build were not run. No live gameplay, server, deployment, JAR, merge or release was touched.