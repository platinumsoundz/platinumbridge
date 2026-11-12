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

- Current source declares the central main menu size as 27 slots.
- The shop category and product pages explicitly use 54 slots.
- Owner's requested target remains a 54-slot main Platinum menu, with smaller inventory-visible screens reserved for actual item-transfer workflows (sell, marketplace listing, mail sending/retrieval, and similar actions).
- A menu page must declare its interaction mode and inventory policy; showing the player inventory is not itself permission to move items.

### Outstanding branch and legacy-menu consolidation

- PR #8's Explorer/World Atlas package and its supporting design documents remain candidates for selective recovery; do not merge the PR wholesale.
- PR #7's earlier menu/HUD additions require individual parity decisions. The older four-panel HUD and resource-bar behaviour are candidates for selective restoration; the current sidebar rotates PLAYER and SURVIVAL panels together, so thirst/stamina are not continuously visible.
- VIP Ender Chest, Sell Items, suicide confirmation and other older menu destinations must be checked against original live DeluxeMenus/EconomyShopGUI configuration before classifying them as missing or retired.
- Legacy menu parity is not complete until the original menu files, routes, permissions, icons and UI ownership are inventoried.

### Access and approval boundary

The current repository and its branches can be inspected, but no MineKeep server connector is currently connected to expose the live EconomyShopGUI configuration. No server files were read or changed. This audit is documentation-only: no source implementation, build/test, JAR, deployment, plugin configuration, economy balance or player data was changed.

