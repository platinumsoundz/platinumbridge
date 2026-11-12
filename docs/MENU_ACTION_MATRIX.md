# PlatinumMenu — page and action dispatch matrix

**Source:** `src/main/java/com/platinum/menu/PlatinumMenu.java`  
**Branch:** `work/batch-14-and-source-backlog-2026-11-12`  
**Scope:** Static source inventory of all custom menu pages. This is not GUI/runtime acceptance.

The menu enum and central `onInventoryClick` switch currently contain 52 pages and 52 matching cases. No enum page is missing from the dispatcher and no duplicate case was found.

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
