# V2-07B4 — Read-only setup snapshot model

**Date:** 2026-11-13  
**Status:** Immutable snapshot contract implemented; live configuration adapter not implemented.

## Change

- Added `ServerSetupSnapshot`, an immutable value capture for a deliberately narrow allowlist of existing spawn settings.
- Supported paths cover spawn mode, respawn mode and the configured spawn location's world, coordinates, yaw and pitch.
- Unknown paths and null values are rejected. The constructor defensively copies caller data.
- Added a deterministic SHA-256 snapshot fingerprint independent of input map ordering.
- Added source tests for immutability, allowlist enforcement, null rejection and fingerprint stability.

## Safety boundary

The snapshot does not access Bukkit, JavaPlugin, YamlConfiguration or files. A future adapter must read only these explicitly supported paths and pass their current values into this model. Missing values remain missing; the model does not silently invent defaults. No setting is written or enabled.

Module toggles are intentionally excluded from this first allowlist. Several systems have separate readiness gates and must not be activated by a broad setup profile.

## Verification

Source tests were authored but not run. No Gradle build/test, CI, Paper runtime, Java/Bedrock client test or MineKeep acceptance occurred. No merge, release or deployment occurred.
