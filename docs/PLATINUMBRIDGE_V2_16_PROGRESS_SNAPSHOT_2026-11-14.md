# PlatinumBridge V2-16 Progress Snapshot — 2026-11-14

## Repository safety and source baseline

- Latest source checkpoint before this snapshot refresh: `b4c1466623da23b112f1c41d819ba41e9c1464ca` (durable return store and regression-test source).

- Repository: `platinumsoundz/PlatinumBridge`
- Active development branch: `feature/standalone-core`
- Source baseline before the consolidated checkpoint: `08a1d71ae6af13839b8abbce606bf56588b17091`; subsequent V2-16 additions are linked below.
- `master` remains untouched.
- This checkpoint records source/documentation only. No merge, release, deployment, JAR publication or live MineKeep server change is authorised by this checkpoint.
- Continue V2-16 in small, reviewable source slices on `feature/standalone-core`.

## Implemented V2-16 slices recorded so far

1. **P1 — Public/private lobbies:** coordinator-level PUBLIC/PRIVATE access; private joins require leader-issued invitations.
2. **P2 — Player matchmaking:** Activity Board flow for creating, discovering/joining public lobbies, accepting private invitations, selecting nearby invitees, leader start and cancellation. Proximity/world checks are repeated at action time.
3. **P3 — Instance boundaries, P3-01 policy, P3-02 durable registry, P3-03 Paper provider, P3-04 run routing, P3-05 world protections and P3-06 durable participant returns:** added approved-template/name/capacity/expiry/release policy, bounded atomic YAML lease storage, persistent lease state, safe staged-template copy/load/unload, and first-party routing from both public/private lobby and direct-party starts. Return records bind player/run/lease/world UUID+name and exact coordinates/rotation, are written before teleport, survive restart, and clear only after a successful return. If the original world is unavailable after restart, recovery searches non-managed worlds for a safe spawn in an already-loaded chunk; if none is available, the durable record is retained. Managed-world protections cover block/bucket/explosion/fire/entity-block changes, PVP off, participant teleport boundaries, and reject unrelated custom creature spawns outside the scoped encounter spawn call. Restarted runs remain INTERRUPTED and leases ORPHANED; no automatic resume or folder deletion. P3-07 now adds read-only orphan inspection plus explicit staff-confirmed quarantine/reconciliation that preserves world folders. Still incomplete: comprehensive third-party plugin/claim/command isolation and disposable Paper acceptance. Instance mode remains opt-in/off by default and has not been runtime-verified.
4. **P4 — Objectives, boss and checkpoints:** bounded objective ledger, three-wave enemy objectives and a named 120-health Ravager champion with a separate final-wave boss objective. Rewards require objective completion.
5. **P5-02 — Durable run interruption:** bounded atomic run-state persistence with validated backup fallback/repair. Startup marks saved LOBBY/ACTIVE runs INTERRUPTED rather than resuming mobs or replaying rewards. Storage failure interrupts runs, removes tracked mobs and suppresses rewards; startup orphan cleanup is documented.
6. **P5-03 — Checkpoint revival:** one revival per participant after the first cleared wave, using a safe already-loaded group location. Revival state is in-memory; inventory is not restored.
7. **P5-04 — Reconnect grace:** non-leader participants receive 120 seconds to reconnect. Expiry removes them from the run/reward eligibility; leader disconnect cancels the run. Grace timestamps are in-memory and do not survive restart.
8. **P6-01 — Weekly activity challenges:** Fishing Trial, Marksman and Night Watch reuse existing fishing, hostile-mob arrow-hit and sleep-through-night events.
9. **P7-01 — Marked race challenge:** successful existing operator-marked minecart races feed `complete_race`; weekly Racer requires three completions and is exposed on the Activity Board. This is not a tournament, parkour or synchronized multiplayer race system.
10. **P7-02 — Dungeon Delver challenge:** two successfully rewarded cooperative expeditions count toward a weekly 180-XP challenge through the existing `complete_dungeon` objective and Activity Board.

Each implemented slice has a focused document linked from `docs/ACTIVE_WORK.md` and/or the V2 phase roadmap. P3-02 is documented in [the durable instance lease registry note](PLATINUMBRIDGE_V2_16_P3_02_DURABLE_INSTANCE_LEASE_REGISTRY_2026-11-14.md). Tests have been authored/updated in several slices, including P3-06 durable return-store coverage, but have **not** been executed.

## Remaining V2-16 work

P3-01 through P3-07 are source-authored behind disabled-by-default gameplay configuration. Both start paths use approved templates; participant return points are durable and written before entry. First-party managed-world protections, common player-command/entity guards and scoped encounter spawning are in place. Staff-reviewed orphan inspection/quarantine is now source-authored in P3-07; universal third-party plugin/API and external claim-system isolation plus disposable-server acceptance remain outstanding. Do not enable it on a live server.

- **Dedicated instances:** staged-template validation, durable lease registry, opt-in Paper provider and first-party dungeon run routing/return handling now exist. Persistent return-point recovery is now source-authored in P3-06. P3-07 now provides staff-reviewed orphan inspection/quarantine and recovery-only registry startup. Remaining work is universal third-party plugin/API and external claim-system isolation plus disposable-server acceptance.
- **Durable dungeon progress:** persist objective/checkpoint/revival state safely if a future continuation model is introduced. Current restart behavior deliberately interrupts runs; no unsafe resume.
- **Activity expansion:** tournament brackets, on-foot parkour, synchronized multiplayer races, dedicated target-range arenas/leaderboards, treasure/puzzle activities and timed survival arenas. Reuse existing quest/objective authorities; avoid duplicate progression systems.
- **Player-created challenges:** the command-based submission/moderation path, safe objective allow-list, bounded rewards, persistence and audit are source-authored in P6-05. A richer in-game GUI editor/review experience and authoring analytics remain optional polish.
- **Target practice:** weekly Bullseye now counts player-fired arrows hitting TARGET blocks through the shared challenge path; a dedicated range, score/accuracy leaderboard and tournament remain open.
- **Acceptance and integration:** compile/build, focused and full automated tests, disposable Paper-server tests, multiplayer acceptance and regression checks. These have not yet been verified for the recorded slices.

## Verification status

- GitHub tree and source files were inspected at baseline commit `08a1d71ae6af13839b8abbce606bf56588b17091`.
- Focused test source files exist, including P3-01 policy, P3-02 durable-store and registry tests, but no claim is made that tests pass.
- GitHub Actions runs for the recent branch commits are reporting immediate `failure` for the Maven Paper Build, Platinum Core V1 build/tests and project-navigation validation workflows. The Maven job exposes no step summaries and job-step enumeration is empty; the log-download endpoint previously returned `BlobNotFound`. Latest observed runs on the current source/documentation commits also fail immediately before exposing any step details; the cause remains unknown. This is a CI blocker requiring investigation; it is not evidence that source compilation or tests completed.
- No Gradle build/compile, CI result, JAR, Paper runtime, Java/Bedrock acceptance, deployment or live-server test has been confirmed in this work session.
- Treat all recorded implementation as **source-authored / verification-pending** until actual build and runtime evidence is available. Current CI failure status is explicitly unresolved.

## Continuation rule

Continue from this snapshot on `feature/standalone-core`. Preserve fail-closed behavior and existing authorities. Do not fake instance isolation, durable continuation, tournament support or player-authored challenge execution. Keep this file, `docs/ACTIVE_WORK.md` and `docs/PLATINUMBRIDGE_V2_PHASES_AND_BATCHES.md` synchronized as work advances.


## P3-06 update — durable participant return points

- Added `DungeonInstanceReturnStore` with bounded atomic YAML persistence (40 participant records), verified-backup recovery, strict identity/world/coordinate validation and symlink-safe paths.
- Return points are saved before moving a participant into an instance and retained for offline/dead participants until a successful return. Restarted interrupted runs do not resume; return records route reconnecting players to their original world when available or a safe non-managed world spawn otherwise.
- Added focused tests for round-trip/reopen, idempotent removal, invalid records, capacity and backup recovery. These tests are source-authored only and remain unrun.
- P3-05 now scopes CUSTOM creature spawning to the dungeon encounter service's own synchronous spawn path. This reduces unrelated CUSTOM spawns but is not a full plugin sandbox.
- **P3 source status:** implementation slices P3-01 through P3-06 are source-authored. P3 is not runtime-certified: third-party/claim/command isolation, owner-reviewed orphan-folder recovery, Paper acceptance and build/test/CI diagnosis remain open.

## P3 recovery hardening follow-up — 2026-11-14

- Replaced raw fallback-spawn teleports during restart-orphan evacuation and durable participant-return recovery with a safe resolver. It considers only non-managed worlds with an already-loaded spawn chunk, validates floor/feet/head clearance and hazardous blocks, and does not force-load chunks. If no safe fallback is available, the participant remains in place and the durable return record is retained for later recovery.
- Instance spawn resolution now checks that the spawn chunk is already loaded before asking for the highest block, avoiding an implicit chunk load during spawn selection.
- Source implementation is committed on `feature/standalone-core`; no tests/build/runtime checks were run, as these remain owner-run verification tasks.

## P3-05 protection expansion — 2026-11-14

Managed instance listeners now also cancel fluid flow, block spread, piston extension/retraction, leaf decay, block/entity block formation, fertilisation and structure growth. This supplements the existing block, bucket, explosion, fire, entity-block-change, spawn and PvP guards. It remains first-party protection only; arbitrary third-party plugins, claims and administrative commands are not universally sandboxed. No build/tests/runtime checks were run.

## P3-07 update — staff-reviewed orphan recovery

- Added read-only listing/inspection of restart-orphan leases and explicit `--confirm` actions for quarantine or absent-folder reconciliation.
- Quarantine requires an unloaded world, matching ownership marker, safe bounded folder tree, new recovery destination and atomic rename. The entire folder is preserved under plugin data; it is not deleted. The lease is cleared only after the original folder is absent and registry persistence succeeds.
- The durable registry/provider now initialise in recovery-only mode even with dungeon gameplay disabled and no approved templates. Historical orphan leases are structurally validated independent of the current template allow-list; new allocation and non-orphan records still require approval. Gameplay switches remain disabled by default.
- No build, tests, Paper runtime or user testing were run.

## P3-05 first-party boundary expansion — 2026-11-14

Managed worlds now also block common travel/claim/world-management command roots, entity portal travel, hanging entity placement/breakage, armour-stand manipulation and damage to unowned non-player entities. A staff bypass permission is declared. These guards reduce common player-command escape paths but do not sandbox arbitrary plugin APIs or unknown third-party aliases.

## P6-02 update — weekly target practice

Added weekly Bullseye: twenty player-fired Arrow hits on TARGET blocks, using the shared `target_hit` objective and existing profile-backed weekly reward/Activity Board path. It is a target-block challenge, not a dedicated range or tournament. Source only; no build/tests/runtime checks were run. See [P6-02](PLATINUMBRIDGE_V2_16_P6_02_WEEKLY_TARGET_PRACTICE_2026-11-14.md).

## P6-03 update — configured parkour courses

Added an opt-in, configured marker-based parkour service with ordered checkpoints, on-foot/same-world movement checks, teleport/death/disconnect reset, 30-minute timeout, and profile-backed attempts/completions/personal bests. Added weekly Trailblazer for three course completions. It does not create terrain or a global leaderboard. Disabled by default; no build/tests/runtime checks were run. See [P6-03](PLATINUMBRIDGE_V2_16_P6_03_CONFIGURED_PARKOUR_COURSES_2026-11-14.md).

## P6-04 update — configured puzzle sequence courses

Added opt-in ordered block-interaction puzzle courses with exact coordinates, bounded sequence length, reset on incorrect marker and session reset on teleport/death/disconnect. Completion attempts/counts are profile-backed and weekly Puzzle Solver uses the shared quest reward path. Owner-created puzzle blocks; no scripts or terrain edits. Disabled by default; no build/tests/runtime checks were run. See [P6-04](PLATINUMBRIDGE_V2_16_P6_04_CONFIGURED_PUZZLE_COURSES_2026-11-14.md).

## P6-05 update — player-created challenge governance

Added bounded, durable player submissions and staff moderation (approve/reject/disable). Approved challenges are data-only, use a curated existing objective allow-list, have bounded targets/rewards and appear dynamically on the Activity Board. Storage is atomic YAML with backup validation; moderation is audited. No scripts, custom commands or arbitrary world effects. Source only; no build/tests/runtime checks were run. See [P6-05](PLATINUMBRIDGE_V2_16_P6_05_PLAYER_CHALLENGE_MODERATION_2026-11-14.md).


## P8-01 update — deterministic tournament bracket rules

Added a pure single-elimination opening-bracket policy for 2–64 entrants. Player IDs and seeds must be unique; the highest seeds receive byes; remaining entrants pair highest-versus-lowest. Match winners must be valid entrants, a round cannot advance until every match is resolved, and subsequent rounds pair opposing bracket halves to keep the highest opening seeds apart. Focused tests cover seeding, byes, invalid winners, duplicate entrants and round completion. This is only the bracket-rules foundation: persistence, registration, scheduling, disconnect handling, staff/player commands or GUI, prize settlement and synchronized multiplayer remain open. Test source authored but not run; no build/tests/runtime checks were run. See [P8-01](PLATINUMBRIDGE_V2_16_P8_01_TOURNAMENT_BRACKET_RULES_2026-11-14.md).
