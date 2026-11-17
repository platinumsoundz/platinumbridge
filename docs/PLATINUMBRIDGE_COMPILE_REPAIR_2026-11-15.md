# PlatinumBridge compile repair — 2026-11-15

**Branch:** `feature/standalone-core`  
**Status:** Source fixes committed; local rebuild required.

## Reported compile blockers addressed

The Termux `clean test build` attempt stopped in `compileJava` with ten errors. The source repair addresses each reported root cause:

1. `HudModule` implemented both `PlatinumModule` and `ConfigReloadParticipant`, whose identical `id()` signatures conflicted. The reload-participant contract now uses the distinct `participantId()` name; `ConfigurationEngine`, `HudModule` and contract tests were updated together.
2. `SurvivalModule.staminaCapacity` referenced an out-of-scope `context` and an unimported `Platinum`. It now uses the already-held `moduleContext` and a fully-qualified plugin type.
3. `PlatinumMenu` referenced a missing legacy companion-page click handler. The stale route now sends Back to Adventure and otherwise delegates to the canonical Adventure companion catalogue.
4. `EventDirectorStore.decode` reused the method-local name `text` in a pattern variable. The reward claim variable is now `claimText`.
5. `TombstoneTransactionJournal` called a missing loaded-state guard. Added `requireLoaded()` with a clear fail-fast exception and a focused test for pre-load access.

## Verification

These are source-level corrections based on the compiler output supplied by the project owner. No build, compile, test, CI, JAR, Paper runtime, MineKeep/live-server operation, deployment, merge or release was run by this repair pass. A fresh local `clean test build` is still required to discover any subsequent compiler or test failures.
