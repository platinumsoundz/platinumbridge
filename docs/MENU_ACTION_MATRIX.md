# PlatinumMenu — page and action dispatch matrix

**Source:** `src/main/java/com/platinum/menu/PlatinumMenu.java`  
**Branch:** `feature/standalone-core`  
**Source snapshot:** `feature/standalone-core` (read-only source audit, 2026-11-15)  
**Scope:** Static source inventory of all custom menu pages. This is not GUI/runtime acceptance.

The current menu enum contains **83 pages**. All 83 enum pages are covered by the central `onInventoryClick` switch: 76 have individual dispatch cases and the seven category hubs share one explicit `handleCategoryClick` branch. The seven category pages (`PLAYER_HUB`, `PROGRESSION_HUB`, `WORLD_HUB`, `COMMUNITY_HUB`, `ECONOMY_HUB`, `UTILITIES_HUB`, `DEVELOPER_HUB`) share one explicit `handleCategoryClick` branch; the remaining pages have their own dispatch branches.

| Page | Dispatch / action handler |
|---|---|
| MAIN | `handleMainClick` |
| ATLAS | `handleAtlasClick` |
| ADVENTURE | `handleAdventureClick` — Bestiary/Exploration status cards, Companion Roster, starter minecart claim/deploy, nearby minecart storage and back navigation |
| BESTIARY | Back to Adventure only; read-only status page |
| EXPLORATION | Back to Adventure only; read-only status page |
| ACTIVITIES | Back to Adventure only; read-only status page |
| VEHICLE_RACING | Back to Adventure only; read-only status page |
| COMPANIONS | `handleCompanionsClick` |
| ADVENTURE_SETTINGS | `handleAdventureSettingsClick` |
| HUD_SETTINGS | `handleHudSettingsClick` |
| MOVEMENT | Back to main menu only |
| RPG_SYSTEMS | `handleRpgSystemsClick` |
| RPG_SYSTEMS_COMBAT | `handleRpgCombatSettingsClick` |
| HANDBOOK | Back to main menu only |
| QUESTS | `handleQuestClick` |
| ACHIEVEMENTS | Opens Titles or returns to Quest Board |
| TITLES | `handleTitlesClick` |
| COMMUNITY | `handleCommunityClick` |
| COMMUNITY_PLAYERS | `handleCommunityPlayersClick` |
| COMMUNITY_MAIL | `handleCommunityMailClick` |
| MODERATION_HISTORY | `handleModerationHistoryClick` |
| GUILD_CHALLENGES | Back to Community only |
| GUILD_BANK | `handleGuildBankClick` |
| MODERATION_ACTIONS | `handleModerationActionsClick` |
| PROPERTY | `handlePropertyClick` |
| PROPERTY_FURNITURE | `handlePropertyFurnitureClick` |
| DEVELOPER_CENTRE | `handleDeveloperCentreClick` |
| SPAWN_VILLAGE | `handleSpawnVillageClick` |
| REPORTS | `handleReportsClick` |
| RPG_SYSTEMS_MOBS | `handleRpgMobSettingsClick` |
| RPG_SYSTEMS_ADVANCED | `handleRpgAdvancedSettingsClick` |
| RPG_SYSTEMS_WORLD | `handleRpgWorldSettingsClick` |
| RPG_SYSTEMS_HUD | `handleRpgHudSettingsClick` |
| RPG_SYSTEMS_SURVIVAL | `handleRpgSurvivalSettingsClick` |
| TRADE_PLAYERS | `handleTradePlayerClick` |
| TRADE_REQUESTS | `handleTradeRequestClick` |
| TRADE_SENT_REQUESTS | `handleSentTradeRequestClick` |
| TRADE_REQUEST_DECISION | `handleTradeRequestDecision` |
| DIAGNOSTICS | `handleDiagnosticsClick` |
| DIAGNOSTIC_DETAIL | `handleDiagnosticDetailClick` |
| PROFILE_SETTINGS | `handleProfileSettingsClick` |
| PROFILE | Opens Progress, Character Build, Skills or Leaderboards |
| LEADERBOARDS | `handleLeaderboardsClick` |
| PROGRESSION | Back navigation only |
| SURVIVAL | Back navigation only |
| SKILLS | `handleSkillsClick` (skill details and slot 25 Equipment Mastery entry) |
| PROFESSIONS | `handleProfessionsClick` |
| PROFESSION_JOB_CONFIRM | `handleProfessionJobConfirmClick` |
| EQUIPMENT_MASTERY | Equipped-item inspection; supported items open permanent milestone reward choices; back navigation to Skills |
| SKILL_DETAIL | Skill progression details; back navigation to Skills |
| CHARACTER_BUILD | `handleCharacterBuildClick` (slot 26 claims the non-destructive maximum-level prestige milestone; save failure rolls back) |
| CHARACTER_BUILD_RESPEC_CONFIRM | `handleCharacterBuildRespecClick` |
| FORGE | `handleForgeClick` |
| FORGE_CONFIRM | `handleForgeConfirmationClick` |
| MARKETPLACE | `handleMarketplaceClick` |
| MARKETPLACE_CONFIRM | `handleMarketplaceConfirm` |
| SELL_INVENTORY | Dedicated sell-preview click handling before normal menu dispatch |
| SHOP | `handleShopCategoryClick` |
| SHOP_SEARCH_RESULTS | `handleShopSearchClick` |
| SHOP_CATEGORY | `handleShopProductClick` |

## Global click protections

- Access-star items are blocked from cursor movement, hotbar swaps and offhand swaps before custom-page dispatch.
- Clicks inside the custom menu are cancelled before dispatch.
- Only clicks in the top inventory are actionable; clicks in the player's lower inventory are cancelled.
- Only left- and right-click actions reach page handlers.
- Sensitive actions must still enforce ownership/capabilities in the service layer; menu visibility is not an authorization boundary.

## Follow-up route audit — 2026-11-12

- Main-menu **Player Trading** and **Trade Requests** now explain why the route is unavailable when the trade module is not ready or the explicit escrow/restart-recovery verification gate is still false. They no longer silently ignore clicks on the visible “Coming Soon” entries.
- The unavailable message returns the player to the main menu; no trade request or inventory is changed.
- Developer-only pages remain hidden unless the corresponding capability is granted. Detailed diagnostics require the registered `developer.diagnostics` capability, which maps to `platinum.developer`; the main-menu diagnostics route is therefore correctly exposed to developer users.
- Read-only handbook, movement status and progression summary pages are intentionally informational rather than dead ends. Their limited navigation is documented above.

This is a source-level route audit only; no GUI/client test has been run.

## Remaining acceptance

This matrix confirms page-to-handler routing only. It does not prove every slot has the correct destination, every action is reachable with expected inputs, every permission denial is clear, or that Java/Bedrock clients render and interact identically. Those require the paused disposable Paper/client acceptance phase. The read-only Bestiary and Exploration cards, and other explicitly deferred summary-only pages, remain intentionally non-interactive.

## Main-menu redesign — 2026-11-12

The crowded mixed-purpose main page has been replaced with a spaced 54-slot category layout:

| Main entry | Destination |
|---|---|
| Player Profile | Player & Profile category |
| Skills & Progression | Skills and Platinum progression category |
| Jobs & Professions | Directly opens the dedicated profession page |
| World & Adventure | Adventure, quests, Atlas, property, spawn and movement |
| Community | Community hub and player requests |
| Economy & Trading | Server shop, player marketplace, Forge, selling and feature-gated Companions & Stable |
| Settings & Help | HUD, handbook and VIP convenience |
| Player Handbook | Direct handbook route |
| Developer & Admin | Restricted category, only visible to authorised users |

- Category pages use a consistent 54-slot layout, a clear heading, spaced item positions and a consistent return-to-main slot.
- Jobs & Professions is a first-class main-menu destination. It is no longer linked from the Skills page.
- Skill entries now use subject-matched icons where recognised; profession entries use profession-specific icons (anvil, redstone, food, brewing stand, bow, wheat, pickaxe, fishing rod, emerald, compass, sapling and enchanting table).
- The Skills and Jobs pages now have clearer summaries and return navigation.
- Grey entries remain non-authoritative presentation; every route still checks the relevant module/service and permissions.

## Teleport safety — 2026-11-12

Platinum-owned spawn, property-home/public-property and accepted player-to-player teleports now use a shared five-second countdown:

- The open inventory is closed as soon as the countdown begins.
- The player is told to stay still; an action-bar countdown runs for five seconds.
- Any movement, positive damage event, opening an inventory, disconnect, competing teleport or active combat tag cancels the pending move.
- The destination is checked again at the end of the countdown, and the teleport only occurs if the safety check still passes.
- The player is never moved on a failed or cancelled countdown.

This is source-level integration only. Teleports owned by third-party plugins are not silently intercepted or rewritten; they require their own integration to use the shared countdown.



## V2-06A route-count reconciliation — 2026-11-12

The enum contained 61 pages at the 2026-11-12 snapshot; the current 2026-11-13 source contains 64 pages after subsequent additions. The seven category pages are grouped into one switch branch, so a simple count of distinct `case PAGE` labels will appear six short; this is intentional and not a missing-route defect. The category branch is:

```java
case PLAYER_HUB, PROGRESSION_HUB, WORLD_HUB, COMMUNITY_HUB,
     ECONOMY_HUB, UTILITIES_HUB, DEVELOPER_HUB
     -> handleCategoryClick(player, holder.page, slot);
```

All other enum pages have an explicit dispatch branch. This remains a static source check; it does not prove every slot or action works in a live inventory.

## V1 unified category menu — 2026-11-13

The player-facing menu now opens directly on the Player category and uses a consistent top-row category tab bar. Selecting a tab replaces the category contents in the same 54-slot inventory; players no longer need to return to a separate root menu just to change category.

- Tabs: Player, Progression, World, Community, Economy, Settings and permission-restricted Admin.
- Jobs & Professions is now directly available from the Progression tab.
- Slot 49 closes the menu; it no longer sends players back through another root screen.
- Category pages no longer use grey stained glass as decorative top/bottom borders.
- Disabled or unavailable entries are left empty; empty slots are ignored by the click handler.
- Explicit grey stained-glass future-feature markers are also inert and cannot be clicked.
- Grey stained glass is reserved for explicitly identified future-feature placeholders; it is not used as generic filler or as the visual for a temporarily unavailable module.
- Existing feature pages, shop/sell flows, confirmations, and their service-level permission checks are retained. The sell inventory interaction path is unchanged.

This is a source-level menu reorganisation. It still requires a clean Termux test/build and in-game Paper/client acceptance before it should be treated as verified.


## V2-01B scope cleanup — 2026-11-13

- The active source still has 64 menu pages; the held Sleeve page was removed and subsequent Adventure/Companion pages remain in the current enum.
- The player-facing Sleeve Collection category, Sleeve loadout page/actions, profile Sleeve counters, developer-menu prototype grant and `/platinum sleeves` developer command were removed from the active menu/command surface.
- The `sleeves` module, prototype implementation, stable IDs and persisted profile fields remain preserved but disabled; no player data was migrated or deleted.
- The current menu source snapshot is `130d49a25175bc7eb36b8acff98ed7e48f179a24`. This matrix remains static source evidence, not runtime GUI acceptance.

## V1 menu layout consistency — 2026-11-14

- Every Platinum custom menu inventory now opens at **54 slots (6 rows)**, including short action/confirmation pages and moderation actions.
- The seven category tabs remain in the same top-row positions, with the same close-menu position. This keeps navigation predictable between pages.
- The category tabs are the main navigation surface: Player, Progression, World, Community, Economy, Settings and permission-restricted Admin. Common player routes remain grouped by purpose rather than placing every feature on one crowded screen.
- Jobs & Professions remains directly available from the Progression tab. Shop, selling, marketplace and Forge remain grouped in Economy; Community and trading remain grouped in Community.
- Confirmation and detail pages are retained where they protect consequential actions or carry necessary detail. The aim is fewer unnecessary navigation steps, not removing safeguards or features.
- The larger inventory provides consistent spacing and room for clearer grouping. Existing action slot mappings are preserved; this change does not alter service permissions or gameplay behaviour.
- This is a source change only. A clean Termux test/build and in-game Paper/client check are still required before runtime acceptance.


## Additional pages in the current source snapshot

The following page IDs were added after the earlier 64-page matrix. They are now included in the 79-page dispatcher count:

| Page | Current dispatch / action |
|---|---|
| DUNGEON_LOBBIES | handleDungeonLobbiesClick — list configured dungeon lobbies and start eligible runs |
| PARTY_TRAVEL | handlePartyTravelClick — party travel and destination actions |
| COMMUNITY_GROUPS | handleCommunityGroupsClick — guild storage, faction membership, territory and diplomacy routes |
| TREASURY_HISTORY | Back to Town/Nation Hub — read-only treasury history |
| FACTION_LEAVE_CONFIRM | handleFactionLeaveConfirm — explicit faction-leave confirmation |
| TOWN_NATION_HUB | handleTownNationHubClick — settlement/town/nation management |
| SETTLEMENT_LEAVE_CONFIRM | handleSettlementLeaveConfirm — explicit settlement-leave confirmation |
| DIPLOMACY_HUB | handleDiplomacyHubClick — diplomacy overview and relations |
| DIPLOMACY_ACTIONS | handleDiplomacyActionsClick — diplomacy action selection |
| DIPLOMACY_TARGETS | handleDiplomacyTargetsClick — paginated diplomacy target selection |
| PLAYER_HUB | handleCategoryClick — Player & Profile category |
| EMERGENCY_RESPAWN_CONFIRM | handleEmergencyRespawnConfirmClick — confirmed real death and tombstone creation |
| GUILD_TRANSFER_CONFIRM | handleGuildLeadershipTransferConfirmClick — leadership transfer confirmation |
| PROGRESSION_HUB | handleCategoryClick — Skills & Progression category |
| WORLD_HUB | handleCategoryClick — World & Adventure category |
| COMMUNITY_HUB | handleCategoryClick — Community category |
| ECONOMY_HUB | handleCategoryClick — Server Shop, Player Marketplace, Platinum Forge, Sell Items and feature-gated Companions & Stable; the companion entry opens the existing owner-scoped catalogue. |
| UTILITIES_HUB | handleCategoryClick — Settings & Help category |
| DEVELOPER_HUB | handleCategoryClick — capability-gated Developer & Admin category |
| BLOCK_HISTORY | handleBlockHistoryClick — paginated block-history review |
| GUILD_BANK_CONFIRM | handleGuildBankConfirmClick — saved Guild Bank request confirmation |
| GUILD_BANK_RECEIPT | handleGuildBankReceiptClick — durable Guild Bank transaction receipt |
| TOMBSTONES | handleTombstonesClick — paginated owned/public permanent tombstone records; opens the same service-backed recovery inventory |

The Player & Profile category now includes a Tombstone Recovery entry. It opens a dedicated paginated page for the player's own permanent records and public tombstones whose ten-minute owner-protection window has elapsed. A pending/interrupted claim is displayed as locked and cannot be opened from the player menu; staff must use the existing read-only recovery review route. The page uses TombstoneService for listing and retrieval and does not duplicate item storage or claim logic.
