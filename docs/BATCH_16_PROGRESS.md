# Batch 16 — Social, Land, Services, Administration and Integration

**Status:** IN PROGRESS — first integration slice committed; source review and remaining feature work continue.  
**Branch:** `feature/standalone-core`  
**Date:** 2026-11-10  
**Latest source checkpoint:** `183debf928a9cc3ad81634f34ce83d5046f61e3f`  
**Batch 14:** ON HOLD by Owner decision. Do not start companions or vehicles.

## Delivered in the first slice

### Guild roles and treasury
- Centralized guild role normalization and least-privilege policy. Unknown role values fail closed to member.
- Guild owners and officers may invite members; only owners may promote/demote officers.
- Guild bank withdrawals are owner/officer only; any guild member may deposit.
- Added Nether Star Guild Bank UI with fixed safe deposit/withdrawal amounts, current treasury balance and role-aware withdrawal controls. All money movement uses the existing atomic economy transfer journal.
- Added focused tests for guild role rights.

### Mailbox and community
- Mail content now rejects null/self recipients, checks the community feature gate, strips colour/control codes and enforces subject/body limits before durable save.
- Mailbox now shows newest messages first and supports pagination across the full configured mailbox capacity rather than exposing only the first 36 messages.
- Mail sender display resolves cached player names where possible.
- Added focused tests for mailbox page boundaries and newest-first index mapping.

### Moderation and permissions
- Corrected moderator target checks so kick and temporary-ban actions use the acting moderator's permission context.
- Moderators cannot take peer-level actions against operators, administrators, developers or other moderators; the admin-panel override remains explicit.
- Temporary-ban rollback only pardons a ban when its recorded source matches the exact moderation action, avoiding removal of an unrelated ban.
- Added focused tests for staff hierarchy and moderation override rules.
- Existing VIP/player access remains separate from admin/developer capabilities; the plugin permission defaults keep admin/developer op-only and moderator capabilities separately assigned.

### Property protection and integration
- Property claims now declare their Community module dependency, required for guild-linked claim access.
- Added claim fire-ignition protection: unattributed fire and fire started by untrusted players cannot ignite blocks inside claims; trusted builders retain normal use.
- Unclaiming is refused while persistent furniture displays remain in the chunk, preventing furniture from being orphaned outside claim protection.
- Added focused tests for claim ignition policy.
- Nether Star property UI explains the furniture cleanup requirement.

## Focused test source added

- `GuildRoleRulesTest`
- `MailboxPageRulesTest`
- `ModerationTargetRulesTest`
- `ClaimProtectionRulesTest`

Tests are committed but **have not been executed**. The repeatedly failing hosted Actions workflow was not rerun.

## Remaining Batch 16 work

- Continue the social and server-service integration review; teleport requests and additional utility workflows remain outstanding.
- Complete guild/party/friend/report/mailbox UI and permission edge-case review.
- Finish property protection coverage for environmental and entity interactions, trusted-builder boundaries, public visits and home recovery.
- Complete admin/moderator/developer capability audit and operational dashboard integration.
- Perform a static cross-menu dispatch and feature-gate audit after the remaining UI changes.

## Verification and release boundary

No clean Gradle build, executed test suite, verified JAR/checksum, Paper startup, Java/Bedrock acceptance, load test or MineKeep runtime acceptance is claimed. No merge, release, deployment, MineKeep changes, live config changes, player-data migration or legacy-plugin removal was performed.
