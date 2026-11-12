# Batch 19 — Economy, Community and Recovery Source Audit

**Audit date:** 2026-11-12  
**Branch:** `work/batch-14-and-source-backlog-2026-11-12`  
**Status:** SOURCE REVIEW COMPLETE for the audited economy/community/recovery paths; runtime crash/restart and legacy-stack acceptance remain paused. No build or test execution.

## Verified source foundations

### Guild treasury
- `GuildBankService` transfers between the player's wallet and a deterministic guild treasury account through the native economy transfer journal.
- Deposits require guild membership; withdrawals recheck the current guild role and allow only owners/officers.
- The menu previously generated a fresh random transaction ID for every click, so repeated clicks could become separate transfers. It now uses a deterministic five-second action key based on guild, member, operation and amount. Same-action repeat clicks within that window reuse the same economy journal key.
- Added `GuildBankServiceTest` coverage for repeat-click keys and distinct operations/amounts/members/windows. Tests are not executed.

### Community persistence
- The community YAML cache previously loaded through Bukkit's permissive `loadConfiguration` path, which could silently turn malformed primary data into an empty configuration before the next write.
- Added `CommunityStore`: strict YAML parsing, validated primary/backup recovery, 16 MiB file bounds, atomic temporary-file replacement and a transaction-aligned backup that is updated to the candidate state before the primary replacement.
- `CommunityService` now refuses to continue when neither primary nor backup can be recovered, rather than overwriting damaged data with an empty cache.
- Added null guards to report submission, report resolution and mailbox-read entry points.
- Report submission cooldown is now stored with the report data and checked at both form-start and submit time, so restarts do not reset the 30-second limit.
- Added `CommunityStoreTest` recovery, backup-rotation and oversized-primary recovery coverage plus `ReportCooldownRulesTest`. Tests are not executed.

### Moderation
- Moderation service methods recheck capabilities at action time, reject self-targeting and protected staff targets, validate reason lengths, and persist action history before applying most player-facing actions.
- Temporary bans are tagged with a PlatinumBridge source and rollback removes only the ban created by this service.
- Moderation persistence already uses its own strict primary/backup store.
- Report resolution rechecks the reviewer capability in the service; menu visibility is not the only gate.

### Player trading
- Trading uses a durable item-escrow ledger. Each offer is persisted before the source inventory slot is cleared; commit records both recipients before either side receives items.
- Open sessions are cancelled on restart and escrow offers return to their owners through the delivery recovery path. Committed offers remain pending until delivery is durably marked.
- Recovery first simulates full-stack inventory capacity; it does not mark an offer delivered after only part of a stack was inserted. An unexpected partial insertion is rolled back by its per-offer item marker and retried later.
- The ledger now validates primary and backup YAML, restores a valid backup when the primary is damaged, fsyncs temporary writes and atomically replaces the primary. It refuses startup if both copies are invalid.
- The `core.trade.escrow-verified` flag is rechecked for new requests, acceptance and active trade-window actions. If it is disabled during a session, the next interaction cancels the session and returns offers; explicit cancel/decline remains available.
- Currency is deliberately excluded from this first trade release because the economy does not yet provide a single atomic two-account transfer.
- Added `TradeEscrowLedgerTest` coverage for commit/delivery, restart cancellation, backup recovery and fail-closed behavior. Tests are not executed.

### Marketplace
- Listing creation uses a durable PREPARED state, inventory escrow markers, player-data save, then activation. Join recovery resolves interrupted prepared listings.
- Settlement reserves the listing, uses a stable transaction ID derived from the listing, and checks the economy journal before completing or restoring a pending settlement.
- The marketplace backup now advances to the same candidate state before the primary replacement, so a corrupt primary does not normally fall back one step behind a payment reservation or completed sale. Recovery tests cover an interrupted SETTLING state.
- Parcel delivery is retried from a durable mailbox and tagged inventory markers to avoid duplicate delivery.
- Player transaction methods now recheck `core.marketplace.enabled`; listing cancellation remains available so sellers can recover their items if the marketplace is switched off.

### Teleport requests and mailbox
- Teleport requests are intentionally short-lived in-memory requests with expiry, duplicate/capacity checks, cooldown, combat-tag checks and safe loaded-chunk/world-border destination validation. They do not survive restart; no durable teleport-request promise is made.
- Mail is persisted in community data, with bounded message length and mailbox size. New messages receive immutable UUIDs; legacy messages receive deterministic fallback identities, and read-state updates address the message ID rather than its mutable list index. Mail read-state is saved through the community store.
- Added `MailboxMessageIdentityTest` for stable legacy-row identity and recipient/index scoping. Tests are not executed.

## Explicit source dispositions and remaining acceptance

- Guild-bank repeat-click protection is a five-second deterministic action key. It is a short-window accidental-repeat guard, not a durable transaction receipt; an identical intentional action by the same player inside that window can be suppressed. A per-request GUI action token can replace it in a later UX-focused change.
- Legacy mailbox fallback IDs depend on original row position because older records have no stored ID. This is stable while mail is append-only; any future delete/reorder feature must migrate all legacy IDs first.
- The persisted report cooldown uses wall-clock time. If the system clock moves backwards, the cooldown remains active until time catches up, favouring anti-spam safety.
- Teleport requests are intentionally ephemeral: they expire after 60 seconds, are removed when either player quits, and their cooldown resets on restart. This is the declared product behaviour, not missing persistence.
- Currency is intentionally excluded from player item trading, and the trade module remains gated by `core.trade.escrow-verified` until the Owner accepts the recovery drills.
- Live legacy-plugin ownership cannot be confirmed from source alone. The plugin inventory service is observational; actual installed-plugin metadata and per-feature coexistence must be checked on the disposable server before migration.
- Full cross-system crash/restart/restore drills and marketplace/economy-journal interruption tests remain paused verification tasks. The transaction-aligned backup narrows the source gap but is not runtime proof.

## Verification boundary

No Gradle build, test run, JAR packaging, disposable Paper startup or MineKeep operation was performed. New tests are source-only until the Owner reopens the build/verification phase. The audited source scope is complete with the explicit limitations above.
