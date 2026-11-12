# PlatinumMenu — page and action dispatch matrix

**Source:** `src/main/java/com/platinum/menu/PlatinumMenu.java`  
**Branch:** `work/batch-14-and-source-backlog-2026-11-12`  
**Scope:** Static source inventory of all custom menu pages. This is not GUI/runtime acceptance.

The menu enum and central `onInventoryClick` switch currently contain 60 pages. All 60 enum pages are covered by the dispatcher (the seven new category pages share one category handler); no page is intentionally left without a route.

| Page | Dispatch / action handler |
|---|---|
| MAIN | `handleMainClick` |
| ADVENTURE | `handleAdventureClick` — Bestiary/Exploration status cards, Companion Roster, starter minecart claim/deploy, nearby minecart storage and back navigation |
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
| PROFILE | Opens Sleeves, Progress, Character Build, Skills or Leaderboards |
| LEADERBOARDS | `handleLeaderboardsClick` |
| PROGRESSION | Back navigation only |
| SURVIVAL | Back navigation only |
| SKILLS | `handleSkillsClick` |
| PROFESSIONS | `handleProfessionsClick` |
| PROFESSION_JOB_CONFIRM | `handleProfessionJobConfirmClick` |
| SKILL_DETAIL | Back navigation only |
| CHARACTER_BUILD | `handleCharacterBuildClick` |
| CHARACTER_BUILD_RESPEC_CONFIRM | `handleCharacterBuildRespecClick` |
| FORGE | `handleForgeClick` |
| FORGE_CONFIRM | `handleForgeConfirmationClick` |
| SLEEVES | `handleSleeveClick` |
| MARKETPLACE | `handleMarketplaceClick` |
| MARKETPLACE_CONFIRM | `handleMarketplaceConfirm` |
| SHOP | `handleShopCategoryClick` |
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

## Main-menu redesign — 2026-11-12 (Owner follow-up)

The original 54-slot Platinum menu now acts as a direct-access hub rather than forcing players through category subpages.

- Slot 4 is the menu title/help card; the remaining slots are used for quick shortcuts and grouped destinations.
- Top row: quick access to Profile, Jobs, Companions, Shop, Quests, Community, HUD and Handbook.
- Player/progression row: Profile, Character Build, Sleeves, Survival, Skills, Platinum Progress, Leaderboards, Jobs and Companions.
- World row: Adventure/Bestiary, Quests, Achievements, Titles, Atlas, Property, Spawn, Movement and Companion Roster.
- Community row: Community Hub, Friends, Mail, Guild Bank, Guild Challenges, Player Directory, Player Trading, Trade Requests and Player Reports.
- Economy/settings row: Server Shop, Marketplace, Forge, HUD, Movement, Handbook, VIP Ender Chest, Adventure Settings (staff) and Player Options.
- Final row: Developer Centre, Admin/RPG Systems, Diagnostics, Report Review, Moderation History, Adventure Settings, Combat Settings, Mob Settings and World Settings. Each entry is shown only to users with the matching capability; click handlers re-check permission.
- Companion Roster is directly accessible and its back button returns to the main menu.
- The Jobs page now has 13 profession slots, including Woodcutter. Woodcutter has its own axe icon and receives XP from harvested logs.

The seven category pages remain available in source for legacy routes, but the main page no longer requires players to enter them for common features. Grey staff entries are non-interactive; module and permission checks remain authoritative.

## Teleport safety — 2026-11-12

Platinum-owned spawn, property-home/public-property and accepted player-to-player teleports now use a shared five-second countdown:

- The open inventory is closed as soon as the countdown begins.
- The player is told to stay still; an action-bar countdown runs for five seconds.
- Any movement, positive damage event, opening an inventory, disconnect, competing teleport or active combat tag cancels the pending move.
- The destination is checked again at the end of the countdown, and the teleport only occurs if the safety check still passes.
- The player is never moved on a failed or cancelled countdown.

This is source-level integration only. Teleports owned by third-party plugins are not silently intercepted or rewritten; they require their own integration to use the shared countdown.

