# PlatinumBridge UI Integration and Preservation Rules

**Status:** Active implementation constraint  
**Purpose:** Ensure new PlatinumBridge menus and HUD systems extend the existing server experience instead of replacing, simplifying or competing with it.

## 1. Non-negotiable product rule

PlatinumBridge must build on and upgrade the existing designed menus, layouts, navigation and plugin integrations. New gameplay features should contribute screens, buttons, data and actions to the shared UI architecture. They must not create unrelated competing menu systems.

The existing Nether Star remains the familiar player entry point. Its safe delivery and \`/menu\` fallback are access mechanisms, not a mandate to replace the established menu design.

## 2. What source inspection confirms

- The repository's original \`PlatinumMenu.java\` on \`master\` was a small Nether Star launcher. It placed the item in hotbar slot 8, prevented dropping, and invoked the existing \`shop_menu\` command on right-click.
- The current development branch upgrades that launcher with safe item identity, no forced hotbar replacement, a \`/menu\` fallback and additional profile/progression/Sleeve prototype screens.
- The current profile/progression/Sleeve screens are basic Bukkit inventory views. They are functional scaffolding, not a recreation or approved replacement for the server's established visual design.
- The source-level audit identifies DeluxeMenus as the existing shared menu architecture and EconomyShopGUI as the existing shop/transaction interface. Their actual live MineKeep configuration, menu YAML, icons, layouts, click actions, permissions and runtime versions have not been imported or verified in this repository snapshot.
- Existing UI/HUD ownership also includes SimpleScore, AuraSkills action bar output, EliteMobs boss bars/overhead displays, CelestCombat feedback, DecentHolograms, EssentialsChat/DeluxeChat and PlaceholderAPI. The source audit is not proof of current live plugin versions or configuration.

## 3. Required next audit before visual migration

Obtain and inspect the actual existing menu and UI configuration exports before replacing or migrating any designed screen. The audit must capture:

- Every existing DeluxeMenus menu file, title, size, slot map, icon, lore, click action, command, permission and navigation route.
- Existing EconomyShopGUI shop categories, item definitions, buy/sell flows and transaction screens.
- Existing menu entry points and command aliases, including \`shop_menu\`, \`/menu\` and any other configured launchers.
- Existing player roles/permissions and visibility rules.
- Current scoreboard, action-bar, boss-bar, title, tab, nametag, chat and hologram ownership and configuration.
- Java and Bedrock screenshots or equivalent visual references for the same screens.
- Which screens are still actively used, which are legacy, and which are intentionally being redesigned.

Do not infer a visual design from a Java class name or from a configuration key alone.

## 4. Target architecture

### Shared menu/session framework
- One navigation and session model for player-facing PlatinumBridge menus.
- Reusable screen registration so progression, profile, skills, inventory extensions, quests, marketplace, pets, parties/guilds, dungeons and settings can contribute features without creating disconnected menu systems.
- Shared back/close behaviour, pagination, search, permission checks, validation, state refresh and safe click handling.
- Existing designed menus should be adopted into this framework progressively, retaining their familiar appearance and working actions unless an approved redesign says otherwise.

### UI/HUD coordinator
The coordinator owns one effective renderer per managed output channel:
- Sidebar/scoreboard.
- Action bar.
- Boss bars.
- Titles/subtitles.
- Tab list and nametags.
- Chat notifications/formatting.
- Holograms and world displays.
- Menu/session routing.

Modules submit contributions with priority, context, audience, expiry, persistence and fallback. They do not independently compete to write to a managed channel. External integrations are migrated one channel at a time, with parity checks and rollback.

### Cross-platform presentation
- Java and Bedrock share authoritative player, progression, inventory and gameplay state.
- Presentation is adapted to each client where the platform differs.
- No feature is considered complete merely because its Java inventory screen renders.
- Bedrock UI limitations and Geyser capabilities must be validated before promising exact visual parity.

## 5. Migration rules

1. Preserve current menu configuration and commands while building the new shared framework.
2. Import and map original designs before recreating their appearance.
3. Add new feature destinations into existing navigation instead of adding competing launchers.
4. Keep the existing shop provider authoritative until a complete, tested replacement is approved.
5. Migrate one menu or HUD channel at a time.
6. Keep a rollback path for every migrated menu, command and output channel.
7. Do not disable, rename, delete or overwrite external plugin configuration without explicit Owner approval.
8. No production server changes or deployment without explicit Owner approval.

## 6. Current interim inventory screens

The new Bukkit inventory screens for Profile, Progression and Sleeve Collection are scaffolding to expose the new backend systems during development. They are not the final PlatinumBridge visual design and must not become a competing permanent UI architecture.

As the shared menu/session framework is implemented, these screens should be registered as feature views within it and rendered using the established PlatinumBridge design language and the audited existing menu conventions.

The approved test-item scope remains only:
- Existing Platinum Sword.
- Neutral Sleeve Prototype 01.

The Sleeve system remains developer-only and disabled by default. No new melee weapon catalogue or player-facing Five Sleeves canon content is authorised by this UI work.

## 7. Acceptance criteria

- Original designed menu layouts and functional actions are inventoried and preserved.
- Existing shop and economy flows still work.
- New feature screens are reachable through the established navigation.
- No duplicate menu launchers or conflicting HUD writers are introduced.
- Permission visibility is unchanged unless explicitly approved.
- Java and Bedrock presentation is tested independently.
- Every migrated screen/channel has parity evidence and a rollback route.
- No merge or deployment occurs without explicit approval.

## 8. Private test candidate menu policy (2026-11-09)

The current Nether Star menu is the primary player control centre. Preserve its established layout and upgrade its existing navigation; do not introduce a competing player launcher.

For the private test candidate:
- Every visible clickable item must route to a real, permission-checked handler.
- Incomplete destinations must be hidden or shown as non-clickable **Coming soon** entries with a short explanation.
- A disabled module must not leave an active menu entry, listener, recipe, task or player-facing command route.
- Every nested page must have working Back/Close navigation and must not rely on chat commands for routine player actions.
- Menu inventories must reject unsafe drag/shift-click paths without cancelling ordinary player inventory interactions outside Platinum-owned menus.
- The Nether Star access item must be recoverable, non-droppable and resistant to death/respawn/relog duplication.
- Verify menu paths independently on Java and supported Bedrock/Geyser clients.
- Preserve the Platinum Sword and Sleeve prototype test scope; do not add a wider melee catalogue.

See [Release Readiness](RELEASE_READINESS.md) for the menu acceptance checklist and release gates.

## 9. Owner consolidation audit findings — 2026-11-12

### Legacy EconomyShopGUI catalogue is not yet imported

The current standalone source contains a native Platinum shop catalogue in `src/main/resources/config.yml`:
- 101 explicitly configured products across eight categories: blocks, food, ores, weapons, redstone, misc, nether and spawners.
- Automatic inclusion of eligible vanilla materials is enabled, using generated prices and a default sell ratio of 20%.
- The source caps the catalogue at 3,000 products.
- This is a Platinum-authored starter catalogue, **not** proof that the previous MineKeep EconomyShopGUI catalogue has been copied.
- The original live EconomyShopGUI `shops/` and `sections/` configuration, pricing, custom item definitions, navigation, permissions and sell screens are not present in this repository snapshot and have not been inspected.

Required recovery input: export the live EconomyShopGUI configuration, including its root `config.yml`, all section files, all shop files under `shops/` (or the legacy `shops.yml` if that server version uses it), relevant language/navigation settings, and any custom item definitions/dependencies needed to interpret entries. Preserve a read-only copy first. Compare every entry and price against the native catalogue; classify each as exact match, missing, changed price, unsupported custom item, intentionally excluded or needs owner decision. Do not overwrite the native catalogue or live EconomyShopGUI files during the audit.

### Shop inventory interaction — confirmed source limitation

- The native shop opens 54-slot category and product inventories.
- The central Platinum menu listener cancels clicks involving the player inventory while a Platinum-owned menu is open.
- The menu drag listener cancels drag operations that touch the top menu inventory.
- Product selling is currently a right-click action on a catalogue entry. The service scans the player's storage inventory for matching plain vanilla items and sells the configured bundle. Items with any item metadata are currently skipped.
- There is no drag-to-sell inventory session or sell-preview/confirmation area in the inspected native shop flow.
- Therefore, the visible player inventory underneath the shop is not a usable deposit area. This explains the Owner's report that they could not drag items into the shop.

Required future behaviour: create a dedicated sell/deposit screen whose permitted slots accept eligible items; show accepted items, excluded items and a live quoted total; provide explicit confirm and cancel controls; return all deposited items safely on cancel/close/timeout; use the existing durable sale ledger and idempotent economy transaction path; never accept Platinum menu keys, protected/custom items or items with unsupported identity data; handle shift-click, number-key, offhand, double-click and drag paths consistently; test Java and supported Bedrock clients independently. Keep ordinary navigation/settings pages non-interactive with the player's inventory. Do not implement this until the Owner explicitly reopens source changes and the build hold.

### Main menu sizing

- The central main Platinum menu now opens as a 54-slot (double-chest) inventory.
- The player inventory remains visible underneath the 54-slot top inventory; it is not an extra 58-slot menu.
- Smaller 27-slot pages remain appropriate for ordinary navigation/detail screens only when their compact layout is intentional. Actual item-transfer screens need their own explicitly designed interaction mode; ordinary menu pages must not permit drag/drop into their controls.
- Source change committed on the active work branch; build/runtime verification is still paused.
- A menu page must declare its interaction mode and inventory policy; showing the player inventory is not itself permission to move items.

### Outstanding branch and legacy-menu consolidation

- PR #8's Explorer/World Atlas package and its supporting design documents remain candidates for selective recovery; do not merge the PR wholesale.
- PR #7's earlier menu/HUD additions were compared individually. The older four-panel HUD design confirms the value of keeping survival resources outside the rotating panel. Thirst and stamina are now rendered as fixed rows above the rotating PLAYER/SURVIVAL information in the current source. The old four-panel Skills/World detail panels remain a candidate for a later enhancement, not a wholesale file replacement.
- VIP Ender Chest, Sell Items, suicide confirmation and other older menu destinations must be checked against original live DeluxeMenus/EconomyShopGUI configuration before classifying them as missing or retired.
- Legacy menu parity is not complete until the original menu files, routes, permissions, icons and UI ownership are inventoried.

### Access and approval boundary

The current repository and its branches can be inspected, but no MineKeep server connector is currently connected to expose the live EconomyShopGUI configuration. No server files were read or changed. At the time this earlier section was written, the audit was documentation-only. Subsequent source-only menu/HUD changes are recorded below. Build/test, JAR, deployment, plugin configuration, economy balance and player data remain untouched.

## 10. Uploaded EconomyShopGUI export inspected — 2026-11-12

The Owner supplied `EconomyShopGUI (1).zip`. Its contents were inspected read-only. The archive contains 82 files, including the main config, 28 shop YAML files, 28 section YAML files, English language file and other language files, plus cache and transaction-related files. The transaction database and transaction log were not opened or modified.

### Catalogue size and structure

- The export identifies EconomyShopGUI config version `2.0.1.6`.
- The 28 shop YAML files contain **1,580 configured product entries** (not 1,580 guaranteed unique Minecraft materials; item variants such as potions, enchanted books, instruments and spawners are distinct shop products).
- **1,452 entries have a sell price enabled**; 128 use `sell: -1` and are not sellable.
- **1,571 entries have buying enabled**; 9 use `buy: -1`.
- Product-specific fields include 139 potion variant definitions, 130 stack-size overrides, 43 enchantment definitions, 39 spawner types, 8 goat-horn instruments, and additional firework metadata.
- The configured shop tree includes Building (413 entries), Z_EverythingElse (348), Magic (187), Mobs (144), Combat (132), Decoration (125), Farming (63), plus Misc (62), Storage (40), Resources (36) and Music (30). Counts are based on the product-entry source files, not the number of top-level navigation buttons.
- The export contains a 6-row main menu and a 6-row SellGUI.

### Critical discovery: the old drag-to-sell workflow exists in the export

The EconomyShopGUI `config.yml` contains:
- `commands.sellgui: true`
- `sellgui-screen.gui-rows: 6`
- A SellGUI navigation bar whose central help item says to drop items in to sell.
- The configured behaviour sells eligible deposited items when the SellGUI closes and returns items that could not be sold.
- The normal transaction controls support BUY on left-click, SELL on right-click and SELL_ALL on shift-right-click.

This confirms the Owner's memory: the old shop had a dedicated drag/drop sell inventory, separate from ordinary shop browsing. The current PlatinumBridge source does not yet reproduce that workflow. It should be treated as a feature-parity requirement, not a new speculative feature.

### Migration implications

The current PlatinumBridge catalogue has 101 explicit products plus automatic vanilla-item generation. This is materially smaller and less expressive than the uploaded EconomyShopGUI export. The old configuration is the catalogue migration source of truth for the requested parity pass.

Do not simply copy 1,580 rows into the current flat product schema. The export uses distinct item identities and properties (potion effects, enchantments, spawner entity types, goat-horn instruments, fireworks and stack-size overrides) that cannot be represented safely by a plain Material + amount + price record. The current shop also skips items with metadata during selling, so metadata-sensitive products require explicit identity and transaction handling.

Recommended migration sequence:
1. Preserve the uploaded export as the read-only baseline.
2. Normalize all 1,580 entries into a migration inventory with source file, shop/category, item ID, material, variant metadata, stack size, buy price and sell price.
3. Compare against the 101 explicit Platinum products and generated vanilla catalogue. Mark exact matches, missing entries, duplicate/overlapping entries, price differences, unsupported variants and disabled transactions.
4. Keep source prices exactly as imported in the comparison report; do not silently apply economy rebalance or inflation. Any balancing changes require separate Owner approval.
5. Design a richer native product identity for metadata-dependent entries before importing them. Do not flatten potions, enchanted books, spawners, instruments or fireworks into generic base materials.
6. Recreate a dedicated SellGUI deposit session. Prefer an explicit review/confirm step over selling automatically on close: the player must be able to cancel and receive every deposited item. Reuse the durable sale ledger/idempotent economy settlement path, with safe close, disconnect, timeout and restart recovery.
7. Keep the player's inventory hidden on ordinary browse/navigation menus; expose item movement only on purpose-built transfer screens.

### Remaining boundaries

- This archive is an uploaded configuration export; it does not prove it is the latest live MineKeep configuration. Confirm the export's provenance/version with the Owner before final import.
- The archive does not include proof of installed EconomyShopGUI add-ons or external custom-item provider dependencies. Any references to custom providers must be inventoried separately if present on the live server.
- No product prices, shop configuration, player balances, transactions, server files or live plugins were changed.
- This was a read-only inspection and documentation update only. Existing build/test/JAR/deployment hold remains in force.



## 11. Branch consolidation comparison and source-only recovery — 2026-11-12

The active working branch was compared against the known unfinished development branches. Comparisons use the current work branch as the base; because these branches have diverged substantially, they are evidence for selective recovery, not candidates for blind merge.

| Branch | Unique commits ahead of merge base | Changed files in comparison | Decision |
|---|---:|---:|---|
| `architecture/dual-world-legacy-compatibility` | 160 | 64 | Selectively recover Explorer/Atlas and review its tests; do not merge its old bootstrap/config wholesale |
| `fix/compile-errors-batch-1` | 77 | 34 | Compare menu/HUD/shop ledger/spawn/survival changes individually; several are older than current source |
| `snapshot/pre-test-2026-11-10` | 48 | 29 | Historical reference only; overlaps the compile-fix branch |
| `feature/cross-platform-bedrock-foundation` | 0 | 0 | Already an ancestor of current work; no separate merge required |
| `work/batch-1b-build-validation-2026-11-12` | 11 | Includes generated build/cache removals and workflow/readme changes | Keep verification and repository hygiene separate; do not merge generated-output cleanup blindly |

### Source changes made on the active work branch

- `PlatinumMenu.openMain` now explicitly creates a 54-slot main menu. This is the standard double-chest top inventory; the player's inventory remains underneath as normal.
- `HudModule.refresh` now displays thirst and stamina as fixed rows above the rotating PLAYER/SURVIVAL panel, respecting the HUD survival visibility setting and individual feature toggles. The duplicated thirst/stamina rows were removed from the rotating Survival panel.
- These changes are source edits only. No Gradle build, tests, JAR packaging, Paper runtime, MineKeep install/restart or live configuration change has been performed.

### Branch findings that still need disposition

- The legacy architecture branch contains 43 unique Java source files and 17 tests in its comparison, chiefly the Explorer/Atlas package, world-profile/feature-ownership foundations and optional legacy integration observation adapters. The current branch already contains much of the world-profile/ownership foundation, but does not yet contain the Explorer package. Explorer/Atlas is a selective-recovery candidate; inspect every class and its plugin registration, permissions, commands, config defaults and persistence path before importing.
- The compile-fix branch's old `ShopSaleLedger` is not a direct upgrade: the current branch has a later implementation with a smaller file-size cap and a different row encoding. Do not replace the current ledger with the older branch copy. Compare state transitions, validation, recovery and tests before deciding whether any unique safeguard needs backporting.
- The old compile-fix menu includes legacy destinations/actions such as VIP Ender Chest, Sell Items and suicide confirmation. Current menu parity is not yet proven for all these options. Existing professions/skills, quest, property, community and other routes must be mapped to the old live menu config before deciding what to restore.
- The old compile-fix HUD provides a useful four-panel precedent (PLAYER, SKILLS, WORLD, SURVIVAL) and static thirst/stamina resource bars. Static resources have now been recovered; the additional SKILLS/WORLD rotating panels remain an optional parity enhancement.
- Spawn and survival classes differ between old branches and current source. Do not overwrite current files: compare behaviour, config schema, data formats, event priority, protection checks and rollback paths first.
- The branch comparisons do not include the original DeluxeMenus configuration. The uploaded EconomyShopGUI archive supplies shop configuration only; legacy Platinum menu destinations, icons, permission nodes and navigation routes still require the actual old menu export or a confirmed source inventory.

### Next consolidation order

1. Recover Explorer/Atlas as a separate feature slice with its 17 focused tests and all required registration/config/permission wiring; keep automatic chunk scanning disabled unless protection ownership is verified.
2. Complete legacy Platinum menu parity inventory (original menu files still needed) and decide VIP Ender Chest, jobs/professions, sell GUI, suicide confirmation and any other legacy actions.
3. Finish EconomyShopGUI product normalization and compare against native catalogue; retain all 1,580 source entries and original price/sell restrictions.
4. Design and implement the dedicated SellGUI deposit/preview/confirm/cancel/recovery workflow. Reuse current sale-ledger and economy transaction safeguards; never open item movement on normal browse pages.
5. Compare the remaining unique spawn/survival/shop/marketplace changes and tests from the fix branch; only backport improvements demonstrably absent from current source.
6. After source consolidation is complete, explicitly request a separate verification window for clean build, tests, JAR and Paper staging. Production MineKeep operations remain separately approved.



## 12. Explorer / World Atlas selective recovery — 2026-11-12

The legacy architecture branch's Explorer package has now been recovered into the current standalone source tree, including its focused regression tests. The package is integrated as a first-party module rather than relying on a third-party plugin.

Recovered source areas:
- Per-player discovery registry, service and bounded YAML persistence.
- Explicitly configured landmark catalogue and proximity discovery listener.
- Durable Atlas reward ledger.
- Per-world/profile personal waypoint store and `/atlas waypoint` commands.
- Conservative loaded-chunk source, scan budget/scheduler interfaces and deny-all protection adapter.
- Explorer's Scope service and optional listener.
- Nine focused Explorer/Atlas tests.

Standalone wiring:
- Registered the `explorer` module with the native module registry.
- Added `/atlas` command binding and `platinum.explorer.atlas` permission (default true).
- Added safe configuration defaults for Atlas landmarks and Explorer's Scope.
- Landmark discovery and Scope remain disabled by default.
- Automatic chunk scanning remains dormant: the scheduler uses a deny-all protection adapter and does not load chunks or initiate scans.
- The journal/waypoint command is available only when the Explorer module is enabled by the normal module registry.

Safety note: this is source consolidation only. The package has not been compiled or runtime-tested because the build hold remains active. The original branch's nine tests were copied but not executed. Review the command registration, configuration parsing and persistence behaviour during the later verification window.



## 13. Atlas player-menu integration — 2026-11-12
- Added a World Atlas destination to the 54-slot main Platinum menu.
- Added a read-only journal page showing the player's discoveries for the current world/profile and the count of personal waypoints.
- The page provides a return route to the main menu; waypoint management remains available through `/atlas waypoint`.
- The page does not permit item movement and therefore does not weaken normal menu inventory protections.
- Source is committed but remains uncompiled and untested.


## 14. Legacy VIP Ender Chest recovery — 2026-11-12
- Restored the VIP Ender Chest destination to the current 54-slot main menu.
- The action is separately permission-checked using the existing `platinum.vip` permission and opens only the player's own Bukkit Ender Chest.
- Added `core.vip.ender-chest.enabled: true` as a default configuration switch.
- This perk grants no admin, moderator or developer capability.
- The old suicide-confirmation action was not restored: it is a destructive player action with no demonstrated requirement in the current menu and should not be reintroduced by default.
- The old "Sell Items" entry is superseded by the current native catalogue's right-click sale flow; the dedicated drag/drop SellGUI remains a separate unfinished feature.


## 15. Legacy HUD and profession shortcuts — 2026-11-12
- The current main menu already had a working HUD/display settings shortcut at slot 24; the legacy slot-28 shortcut was not duplicated.
- Restored the dedicated Jobs & Professions shortcut at slot 30.
- Profession route checks the professions module, its own enabled state and player profiles before opening the job interface.
- These are shortcuts to existing current systems; no duplicate profession or HUD implementation was copied from the old branch.
- Both are source-only and await the held verification pass.
