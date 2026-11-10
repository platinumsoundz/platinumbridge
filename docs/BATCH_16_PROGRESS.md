# Batch 16 — Social, Land, Services, Administration and Integration

**Status:** SOURCE COMPLETE — integration source and focused tests are committed; the current clean Gradle build and full test task passed. Paper runtime and feature acceptance remain open.  
**Branch:** `feature/standalone-core`  
**Date:** 2026-11-10  
**Latest source checkpoint:** `457b0f4e92a26a366ed5f310a6590d8a10585e2d` (verified build/test baseline)  
**Batch 14:** ON HOLD by Owner decision. Do not start companions or vehicles.

## Delivered in the first slice

### Guild roles and treasury
- Centralized guild role normalization and least-privilege policy. Unknown role values fail closed to member.
- Guild owners and officers may invite members; only owners may promote/demote officers.
- Guild bank withdrawals are owner/officer only; any guild member may deposit.
- Added Nether Star Guild Bank UI with fixed safe deposit/withdrawal amounts, current treasury balance and role-aware withdrawal controls. All money movement uses the existing atomic economy transfer journal.
- Added focused tests for guild role rights.

### Mailbox and community
- Added consent-based player teleport requests through the Community Hub. Requests expire after 60 seconds, have a 15-second requester cooldown and a five-request per-target cap; accept/decline controls operate on the oldest pending request.
- Both players must be online and outside combat tags. Acceptance checks the destination is in an already-loaded chunk, inside the world border, has safe feet/head/floor blocks and is not hazardous. Requests are in-memory only and are cleared when either player disconnects.
- Mail content now rejects null/self recipients, checks the community feature gate, strips colour/control codes and enforces subject/body limits before durable save.
- Mailbox now shows newest messages first and supports pagination across the full configured mailbox capacity rather than exposing only the first 36 messages.
- Mail sender display resolves cached player names where possible.
- Added focused tests for mailbox page boundaries/newest-first index mapping and teleport request eligibility, cooldown, capacity and expiry.

### Moderation and permissions
- Corrected moderator target checks so kick and temporary-ban actions use the acting moderator's permission context.
- Moderators cannot take peer-level actions against operators, administrators, developers or other moderators; the admin-panel override remains explicit.
- Temporary-ban rollback only pardons a ban when its recorded source matches the exact moderation action, avoiding removal of an unrelated ban.
- Added focused tests for staff hierarchy, moderation override rules and the teleport-request feature-gate schema.
- Existing VIP/player access remains separate from admin/developer capabilities; the plugin permission defaults keep admin/developer op-only and moderator capabilities separately assigned.

### Property protection and integration
- Property claims now declare their Community module dependency, required for guild-linked claim access.
- Added claim fire-ignition protection: unattributed fire and fire started by untrusted players cannot ignite blocks inside claims; trusted builders retain normal use.
- Centralized property-home/public-visit destination checks for loaded chunks, world borders, safe footing and hazard materials. Property-home and public-visit teleports are blocked while the moving player is combat tagged.
- Unclaiming is refused while persistent furniture displays remain in the chunk, preventing furniture from being orphaned outside claim protection.
- Added focused tests for claim ignition policy.
- Nether Star property UI explains the furniture cleanup requirement.

## Focused test source added

- `GuildRoleRulesTest`
- `MailboxPageRulesTest`
- `TeleportRequestRulesTest`
- `ConfigSchemaTest` teleport-request gate case
- `ModerationTargetRulesTest`
- `ClaimProtectionRulesTest`

Focused tests are committed. The full Gradle test task passed in the user's clean build at commit `457b0f4`; runtime behaviour remains unverified. The repeatedly failing hosted Actions workflow was not rerun.

## Remaining Batch 16 work — acceptance, not missing source

The source integration slice is complete. The following checks move into Batch 18's end-to-end acceptance pass rather than being treated as unimplemented source work:

- Walk guild/party/friend/report/mailbox UI and permission edge cases.
- Exercise property environmental/entity interactions, trusted-builder boundaries, public visits and home recovery.
- Review admin/moderator/developer capability behaviour in a live disposable server.
- Confirm the 51-page menu dispatch audit interactively, including back/close, pagination and Bedrock touch behaviour.
- Consider broader public warp/kit/help integrations only if the product review confirms they are still wanted; they are not a blocker for this source-complete batch.

## Verification and release boundary

Clean Gradle build and full automated test task: PASSED (user-provided output at `457b0f4`). Gradle JAR task: PASSED; independent JAR inspection/checksum, Paper startup, Java/Bedrock acceptance, load test and MineKeep runtime acceptance remain open. No merge, release, deployment, MineKeep changes, live config changes, player-data migration or legacy-plugin removal was performed.
\n\n## Verification update — 2026-11-10

The first full clean Gradle build and automated test run passed after the MockBukkit JUnit extension was registered. This closes the prior build/test uncertainty for the current branch baseline, not the Paper runtime or player acceptance gates. See [Checkpoint Snapshot](CHECKPOINT_SNAPSHOT_2026-11-10.md) and [Roadmap Rebaseline](ROADMAP_REBASELINE_2026-11-10.md).
