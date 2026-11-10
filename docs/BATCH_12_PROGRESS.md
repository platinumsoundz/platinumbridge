# Batch 12 — Survival Depth and World-Event Director Progress

**Status:** IN PROGRESS — first source slices committed; no build, test execution, JAR or runtime acceptance is claimed. Latest reviewed source checkpoint: `0468c262edba94da184a3a3f20796a2899f897d7`.  
**Branch:** `feature/standalone-core`  
**Updated:** 2026-11-10

## Delivered source slices

### Shared Event Director foundation
- Added event kinds for Blood Moon, Acid Rain, Zombie Horde, Supply Drop, Blizzard, Heatwave, Toxic Fog, Drought, Flood and Meteor Shower.
- Added validated plans and bounded world-space regions (maximum 65,536 blocks, maximum 512 × 128 × 512 dimensions and Minecraft coordinate bounds).
- Added non-overlapping region reservations, preview validation, bounded schedule capacity, warning/active/resolution phases, immediate start, pause/resume and cancel.
- Added participation contribution tracking with per-action anti-AFK cooldowns, per-player caps (100 participants/event and 16 action IDs/player), and one-time reward-claim markers. Completed event rewards are retained for seven days before history can be evicted.
- Added event-state export/restore validation. Runtime event service does not edit blocks, load chunks, spawn entities or award rewards.

### Runtime event adapters — Zombie Horde, Blizzard, Heatwave, Toxic Fog and Supply Drop
- The five supported event types are Zombie Horde, Blizzard, Heatwave, Toxic Fog and Supply Drop. The director announces warning/active/resolution/completion/cancel phases to players inside the selected region.
- Active waves spawn only in already-loaded chunks, only while players are inside the opted-in region, with a 20-mob per-event cap, 50-mob global cap and intensity-scaled waves.
- Event zombies carry a persistent event ID; player kills record in-region contribution. Mobs cannot target players outside the selected region. Event cleanup removes tagged mobs at pause/resolution/cancel/complete, and a chunk-load guard removes stale or out-of-region tagged mobs from previously unloaded chunks.
- Player `/platinum event claim <event-id>` uses the shared atomic profile reward transaction. The profile claim marker and XP are saved together; it remains authoritative if the event-ledger save is interrupted.
- **Blizzard:** regional body-temperature cooling; a nearby lit campfire reduces the cooling rate. Right-clicking a lit campfire inside the active region earns contribution, with a 60-second action cooldown.
- **Heatwave:** regional body-temperature and thirst pressure. Drinking a water bottle inside the active region earns contribution, with a 60-second action cooldown.
- **Toxic Fog:** regional custom-infection pressure scaled by event intensity; a solid roof directly above the player greatly reduces exposure. Milk consumed inside the event region reduces infection and can earn contribution with a 60-second anti-farm cooldown.
- **Supply Drop:** a single bounded activation creates at most three tagged item entities at the region centre, and only if that chunk is already loaded. Items carry a persistent event ID and ten-minute expiry; pickups are restricted to players inside the active region and award contribution. Items are cleaned on pause, resolution, completion, cancellation, disabled feature state and stale chunk reload. A restored paused/terminal event is also cleaned on its first director tick. Restored active events are marked as already attempted to avoid duplicate drops after restart; an unloaded/missing drop is not recreated automatically.
- Player commands `/platinum event nearby`, `/platinum event status <id>` and `/platinum event claim <id>` show local events, contribution and claim eligibility. Completion announcements include the full event ID.
- Drought, Flood and Meteor Shower, plus the legacy Blood Moon/Acid Rain labels, remain declared but cannot be enabled/scheduled through staff commands until their runtime adapters exist.

### Event persistence and staff controls
- Added `plugins/Platinum/events/director.yml` persistence with 4 MiB size bound, staged writes, file forcing, atomic replacement and a backup.
- Invalid primary state falls back to the previous backup; a corrupt primary is not allowed to overwrite a known-good backup on the next save.
- Survival module restores event state at startup, saves periodically and on shutdown, and exposes the shared director service.
- Added staff `/platinum event` commands for list, preview, schedule, start, pause, resume, cancel and enabling/disabling the four supported event types. Player commands show nearby events, individual contribution/claim eligibility and claim XP.
- Added a Nether Star staff toggle for the Event Director. Parent World Events cannot be disabled while non-terminal event reservations remain.
- Event Director and new event types default off. The service is non-destructive; no terrain-editing event adapter is enabled.

### Survival depth foundations
- Added profile-backed survival history counters for total survival time, dehydration, temperature stress, infection, injury time, medical treatments, food-illness episodes, hydration restored and events survived.
- Exposed the history through `/platinum survival status`.
- Added shelter quality scoring from roof coverage and enclosure. Acid Rain exposure now recognises a solid roof directly above the player; it checks only already-loaded nearby chunks and treats unavailable neighbouring chunk data conservatively.

### Event HUD and medical follow-up
- Added a regional, owner-scoped Event Director boss bar for warning/active/paused/resolution phases. It displays event type, phase, remaining active-time progress and the player's contribution; it is cleared when the player leaves the region or event systems are disabled.
- Added Activated Charcoal as a tagged medical supply and recipe; it clears food poisoning through the same save-before-consume treatment transaction and rollback path as other medical items.

### Focused test source added
- Event lifecycle, region overlap/preview, phase transitions, pause/resume, contribution cooldown, duplicate reward claims and unsafe bounds.
- Event persistence round-trip, paused-state recovery, invalid-primary backup fallback and empty-store handling.
- Survival history counters and bounds.
- Shelter quality scoring and bounds.
- Event Director config fail-closed defaults and limits.
- Supply Drop item-count cap and expiry-boundary rules.

**Important:** These are committed test sources, not executed test results.

## Remaining Batch 12 work

1. Add a richer Supply Drop landing/claim objective, visible HUD progress and explicit restart recovery status. Current item adapter deliberately avoids forced chunk loads and duplicate respawn.
2. Add richer objective variety and contribution feedback across active adapters; the regional boss-bar HUD is now wired, but needs Paper and Bedrock runtime review.
3. Add food and water contamination, disease stages and safe-water identification; infection progression and food-poisoning recovery/treatment exist, but contamination sources and safe-water identification remain missing.
4. Complete shelter material/heat/water scoring and player feedback; current shelter scoring is an initial roof/enclosure measure.
5. Add medical stations with ownership, treatment timing, cancellation and safe item refund; portable tagged medical supplies are implemented, not stations.
6. Implement drought/flood/meteor only after a world-change journal, protection/claim checks, chunk-safe queue, emergency restore and restart recovery exist. Until then these remain non-destructive placeholders and must not edit terrain.
7. Add event schedule/history UI and clearer player warning/status presentation; staff commands are currently the control path.
8. Add runtime acceptance for event lifecycle, pause/restart recovery, reward idempotency, Java/Bedrock HUD and chunk/region safety.

## Verification boundary

- Latest inspected Maven run `42786421288` failed before any job steps were exposed (empty step list, no artifact); the paired earlier Maven run `42786415632` also failed. This does not provide compiler or test diagnostics. No compiler or test result was produced.
- No clean build, executed unit suite, JAR/checksum, Paper boot, event runtime test, Java/Bedrock acceptance or MineKeep compatibility is claimed.
- Batch 12 is not complete. Batch count remains 12/24 completed source batches (50.0%); Batch 12 is in progress and is not counted as complete.
- No merge, release, deployment, live MineKeep change, production config change or player-data migration was performed.

## Next implementation slice

Extend the first Zombie Horde adapter with event HUD/objectives, then implement the next event type behind the same bounded lifecycle. Keep every unimplemented type disabled until its runtime effects and cleanup pass acceptance.
