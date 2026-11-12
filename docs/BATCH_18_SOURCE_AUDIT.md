# Batch 18 — Menu, Permission and Action-Path Source Audit

**Audit date:** 2026-11-12  
**Branch:** `work/batch-14-and-source-backlog-2026-11-12`  
**Status:** Source-level menu/permission review complete for the supported current scope; runtime GUI acceptance remains paused.

## Central menu and access-key protection

- `onInventoryClick` routes all 60 registered menu pages through one page switch and cancels clicks inside the custom menu before dispatch. A source comparison of the enum and switch found 60/60 pages dispatched, with no missing or duplicate page cases. The full route inventory is recorded in `docs/MENU_ACTION_MATRIX.md`.
- Player inventory interactions while a custom menu is open are also cancelled; only left/right clicks on the top menu inventory are dispatched.
- The Nether Star access item is tagged with persistent data, legacy-lore detection remains for upgrades, and duplicate old access items are consolidated.
- Access-star protection covers death drops, respawn re-grant, right-click opening, drag, drop, inventory-to-inventory movement, hopper pickup, current/cursor item clicks, hotbar swaps and offhand swaps.
- If the inventory is full, `/menu` remains the fallback.
- `openPlayerMenu(Player)` does not require an admin capability. Staff destinations are separate and gated at open/action time.

## High-impact action paths reviewed

- Admin/developer settings pages recheck `admin.panel` before rendering and again before handling changes. Developer spawn-village controls have their own capability.
- Adventure/vehicle settings use the shared feature-toggle parent policy and save rollback helper. Nested feature relationships now resolve recursively, and disabling a parent clears all descendants.
- Moderation action pages are capability-filtered, while `CommunityService.beginModeration` and the final moderation methods recheck capability, self-targeting and protected-staff rules.
- Report review is gated in the menu and rechecked in `resolveReport`; moderation-history reads now also require an eligible staff capability at the service boundary.
- Guild-bank withdrawal visibility is role-filtered, and `GuildBankService.withdraw` independently checks owner/officer status.
- Property placement, claim, trust, public visits and unclaim operations are delegated to `PropertyService`, which owns the permission and region checks.
- Teleport request acceptance is delegated to `CommunityService`, which rechecks request expiry, combat-tag state, target safety, loaded chunk and world border.
- Config-save failures generally restore prior in-memory values; the shared `saveConfigChange` path records rollback failures. Several legacy settings handlers retain their own explicit rollback blocks.
- The shared config writer now uses `AtomicConfigStore`: it validates the current YAML before rotating a backup, writes and fsyncs a temporary file, validates the replacement, then atomically replaces `config.yml`. A malformed current config is preserved and blocks the write rather than being copied over or silently replaced.
- Added `AtomicConfigStoreTest` coverage for atomic replacement, backup rotation and refusal to overwrite malformed config. Tests are not executed.

## Source changes made during this audit window

- Added the Companion Roster menu page, paging through saved records and allowing retrieval only for stabled records when the stable feature is enabled; active rideable companions can be mounted by their owner.
- Added paging to the player-report review and staff moderation-history menus so records beyond the first 36 entries remain reachable.
- Connected the village Stable NPC to the Companion Roster rather than leaving it as a placeholder.
- Added the nested companion-stable setting to the staff settings page and its parent/descendant toggle policy.
- Made nested feature checks recursive so a grandchild setting cannot be enabled while any ancestor is disabled; disabling a parent clears nested descendants too.

## Remaining gaps / disposition

- Bestiary and biome pages intentionally remain read-only summaries; interactive journal/map content is future content scope, and the cards say so rather than presenting dead actions.
- Batch 14 now supplies the supported companion roster/stable/retrieve, owner mount and starter-minecart deploy/store workflows. Advanced traversal, remote recovery and extra vehicle types are explicitly deferred in `BATCH_14_COMPLETION.md`.
- Marketplace and guild-bank source paths are reviewed in `BATCH_19_SOURCE_AUDIT.md`; restart, transaction and runtime acceptance remain paused.
- Some legacy settings handlers retain local rollback blocks. Unifying them is deferred because changing their semantics without runtime tests would add risk; the shared helper covers the audited high-impact settings.
- Full GUI click-through, role matrix and Bedrock input acceptance are verification tasks for the paused disposable-server phase.

## Verification boundary

This audit is code-level only. No Gradle build, tests, Paper client session or MineKeep operation was performed.
