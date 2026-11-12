# V2-04B — Capability Catalogue and Authorization Boundary Audit

**Date:** 2026-11-12  
**Branch:** work/batch-14-and-source-backlog-2026-11-12  
**Status:** Source implementation complete; CI verification pending

## 1. Authorization boundary findings

The audit distinguishes staff-only administrative actions from normal player-owned gameplay actions. Do not require staff capabilities for ordinary gameplay; enforce ownership, role, proximity, progression, feature readiness and other domain rules in the service that owns the action.

| Boundary | Existing enforcement | Result |
|---|---|---|
| Community moderation | `CommunityService` checks the named moderation capability inside warn, mute, unmute, kick, temp-ban, unban, report-history and pending moderation paths; it also protects staff targets | Service-boundary enforcement exists; command check is not the only gate |
| Spawn-village editing | `SpawnVillageService` checks `developer.spawn.edit` on edit, save, apply, undo/redo and active edit-session events; revoked permission ends the session and reverts unsaved changes | Service and event boundary enforcement exists |
| Developer settings | `DeveloperSettingsService` checks `developer.settings` when requesting and confirming a change; sensitive settings require confirmation and are audited | Service-boundary enforcement exists |
| Ability activation | `AbilityService` enforces each registered ability's own permission, progression unlock and use requirements | Dynamic ability permission remains distinct from staff capability catalogue |
| World Atlas | `AtlasCommand` checks the existing `platinum.explorer.atlas` node | Existing player-facing permission retained |
| Economy/shop/market/trade/property | Public methods serve player-owned transactions and enforce domain rules such as balances, listing ownership, escrow state, profile ownership, claim/build access and feature readiness; staff-only reconciliation/reload/adjustment entry points are in `PlatinumCommand` | Do not put staff permission gates on ordinary purchase, sale, trade, bank or property actions |
| Staff command actions | `PlatinumCommand` uses `CapabilityService`; the command is not the only gate for moderation, spawn editing, developer settings or ability activation | Expanded from broad panel/config labels to named domain capability IDs |

## 2. Capability catalogue expansion

Added 13 named administrative capabilities:

- `admin.survival.manage`
- `admin.events.manage`
- `admin.economy.reconcile`
- `admin.economy.inspect`
- `admin.economy.manage`
- `admin.marketplace.manage`
- `admin.shop.manage`
- `admin.skills.manage`
- `admin.progression.inspect`
- `admin.progression.manage`
- `admin.abilities.inspect`
- `admin.abilities.manage`
- `admin.plugins.inspect`

Each currently maps to the existing `platinum.admin` permission. This is intentionally additive and preserves existing server grants/defaults. It establishes finer-grained stable IDs for a future compatibility-reviewed permission split without changing who can do anything today.

Updated command entry points to request the matching domain capability for staff supply issue, event administration, economy reconciliation/inspection/adjustment, marketplace analytics/reconciliation, shop reload, skill adjustments, progression inspection/adjustment, ability inspection/management and plugin inventory inspection.

The player-facing menu, existing admin panel, config controls, moderator role nodes and developer nodes remain unchanged.

## 3. Test coverage

Added a catalogue regression test proving all 13 new IDs:
- resolve to `platinum.admin`;
- allow the existing admin node;
- do not grant access through developer or moderator-only nodes.

Existing CapabilityService tests continue to cover unknown/malformed IDs, duplicate registration, VIP isolation and moderator/admin separation.

## 4. Remaining authorization work

- Full repository-wide command, listener, menu and service scan is not yet a proof that every action is gated.
- Any new public mutating service must enforce its own ownership/capability rules; never rely on menu visibility or command-only checks.
- Admin sub-capabilities currently intentionally share one permission node. Splitting them requires an explicit compatibility/default-permission decision.
- Optional external permission providers remain optional; no new hard dependency was added.
- Permission revocation during long-running operations must be rechecked before commit, as already done for spawn-village editing.

## Acceptance

- [x] Map current core staff and player authorization boundaries.
- [x] Confirm Community moderation service checks, not command-only checks.
- [x] Confirm SpawnVillage, DeveloperSettings, AbilityService and Atlas enforcement.
- [x] Add 13 named administrative capabilities without changing existing permission nodes.
- [x] Update staff command entry points to domain capability IDs.
- [x] Add regression coverage for capability-to-permission mapping and role separation.
- [ ] Full Java 25 / Paper 26.1.2 compile and JUnit verification.
- [ ] Continue the remaining repository-wide command/menu/listener authorization sweep during V2-04F acceptance.

No permission defaults, live server grants, user roles, stored data or MineKeep configuration were changed.
