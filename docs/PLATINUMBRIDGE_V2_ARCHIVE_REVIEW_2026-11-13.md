> **Current disposition correction — 2026-11-13:** The branch policy below is a historical archive-review recommendation and is superseded by the Owner's current instruction. Continue all development on the existing `feature/standalone-core` branch only. Do not create additional branches, merge into `master`, or delete historical refs. `master` is retained as a legacy/reference line; its unique tombstone foundation was selectively reviewed against the integrated active service, with only confirmed hardening changes ported. The original archive remains historical evidence and its feature candidates must be reconciled against active source and the full feature register, not treated as abandoned.

# Archive Review and V2 Disposition — 2026-11-13

**Repository:** `platinumsoundz/PlatinumBridge`  
**Authoritative branch:** `master`  
**Reviewed branch:** `archive/feature-standalone-core-pre-consolidation-2026-11-13`  
**Archived head:** `0d024b01ff5b29facd23e0d1182bf5267ea469b7`  
**Master head at review:** `628c24ead4983cbe0680800de3bbf4fc4fb1980c`

## Decision

The archive is a temporary preservation snapshot, not a second development line. Its unique feature work is transferred to the V2 planning backlog as candidates for audit and later implementation. It is **not** merged wholesale into V1. Keep the archive until this review is checked in and the owner has confirmed the branch cleanup can be completed; then retire it. The long-term repository target is one branch: `master`.

## Important clarification — archive does not mean abandoned

This review describes what was present on the historical archive snapshot at the time of comparison. It is not a decision to abandon Owner-requested features and it is not a statement that those capabilities are absent from the active working branch.

A fresh source check on `feature/standalone-core` (2026-11-13) confirms:

- `EquipmentMasteryModule` exists and is registered in the active plugin bootstrap; its menu/configuration path is present.
- `GatheringChainService` exists and includes bounded tree-felling and connected-ore gathering paths.
- The active configuration contains independent tree-felling and safe-vein-mining gates.
- `ProfessionModule` and active configuration contain Woodcutter and Forager profession entries.

These are therefore **existing active-source capabilities to reconcile and harden**, not features to reimplement from the archive. Their runtime behaviour, anti-farm persistence, protection-plugin compatibility, balance and acceptance remain unverified. Keep their feature rows in the main V1/V2 register and preserve the known archive limitations as acceptance requirements.

The archive remains useful as historical evidence for unique changes and tests. Import only missing, reviewed improvements; do not wholesale merge the archive or relabel approved work as abandoned. See [V1 Core and Expansion Readiness Track](V1_CORE_AND_EXPANSION_READINESS_TRACK_2026-11-13.md).

## What the archive contains

The branch is 99 commits ahead and 685 commits behind the reviewed master head, with 34 changed files in the compare response. It is heavily divergent, so a wholesale merge would risk reintroducing obsolete code and conflicting project history.

### V2 candidate A — Per-item Equipment Mastery

Archive-only implementation candidates:

- Independent XP and levels stored on each tool or armour item using item persistent data, so progress follows the item between inventories and players.
- XP sources for mining, gathering, melee, bows/crossbows and worn armour.
- Configurable level thresholds and level cap.
- Level-based enchantment unlocks and bounded bonuses for mining XP, melee/projectile damage, armour reduction and durability preservation.
- A Nether Star progression page showing held/offhand equipment and armour-slot progress.
- Focused service tests were added on the archive branch.

**Known hardening issue:** anti-farming tracking for player-placed blocks is held in memory and resets on restart. Persistent placement tracking or a safer restart-aware design is required before acceptance. Bonus stacking, event ordering, item transfer, durability and projectile behaviour also need tests.

**Disposition:** V2 candidate; do not copy into V1 as-is. Audit against the current item, combat, progression and persistence architecture first.

### V2 candidate B — Safer, richer gathering loops

The archive expands the existing gathering-chain service rather than introducing an unrelated subsystem:

- Bounded tree-felling and vein-mining searches with separate activation rules and limits.
- Natural-leaf evidence to avoid treating arbitrary player-built log structures as trees.
- Matching log-family handling and normal/deepslate ore-family matching.
- Per-block break handling so protection plugins can inspect/cancel the additional breaks.
- Short, bounded falling-log visuals that do not create replacement blocks or duplicate drops.
- Optional automatic replanting for supported overworld tree species, including the normal 2×2 dark-oak arrangement.
- Woodcutter/Forager profession reward integration.

**Known limitations:** the tree classifier is heuristic rather than a complete structural classifier; replanting may be skipped when placement is blocked, soil is unsuitable or a protection event is cancelled. The visuals are vertical falling-log effects, not a full sideways tree-topple animation. In-game protection-plugin compatibility still needs acceptance testing.

**Disposition:** V2 candidate for a gathering feature audit and controlled upgrade of the existing master implementation. Preserve normal block-break and protection behaviour. Do not import third-party GPL code; the archive's parity note says the native implementation was written without copying VeinMiner source.

### V2 candidate C — Profession, menu and configuration integration

The archive also changes profession registration/progression, the main menu, configuration defaults/migration and feature documentation to expose the mastery and gathering work.

**Disposition:** treat these as supporting work for candidates A and B, not standalone features. Reconcile them with the current feature registry, menu router, config migration rules and capability checks before implementation.

## Validation status

- The archive contains source and test additions, but this review does not establish that the archive's full test suite passed.
- The new mastery placement tracker has a documented restart limitation.
- The gathering parity document explicitly calls for staging-world and protection-plugin compatibility testing.
- No archive code is promoted to V1 by this document.
- V1 master remains the tested baseline reported separately by the owner; this document does not change its release status.

## V2 acceptance gates

1. Reconcile each candidate with the current V2 feature register and identify existing master functionality to avoid duplication.
2. Design restart-safe anti-farming behaviour and test item metadata persistence.
3. Add/verify unit tests for mastery progression, bonus caps, projectile snapshots, durability and armour calculations.
4. Add/verify gathering tests for tree separation, large trees, dark oak, blocked replanting, protection cancellation, chunk boundaries and bounded work.
5. Verify profession XP and menu/config routes through the current feature registry and permissions.
6. Run clean build/tests, then disposable Paper runtime and player acceptance checks before marking any candidate verified.

## Branch cleanup

The intended final Git layout is one branch, `master`. The 12 other non-archive branches currently point to the same older commit and have no unique tip content relative to each other; the archive is the only separate historical snapshot. Do not delete the archive until this review is committed to master and the retained V2 candidates are discoverable from the main roadmap. Branch deletion is a repository administration action and must be confirmed by a fresh branch-list check afterward.
