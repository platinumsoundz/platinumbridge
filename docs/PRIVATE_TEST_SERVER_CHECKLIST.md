# PlatinumBridge — Private Test Server Checklist

**Target:** private test candidate only  
**Candidate filename:** `PlatinumBridge-0.1.0-test.jar`  
**Plugin data-folder identity:** `Platinum` (intentionally retained for continuity)  
**Server target currently configured:** Java 25 / Paper API 26.1.2

This checklist is for a separate disposable test server. It is not permission to install on the live MineKeep server.

## Before installation

- [ ] Obtain the JAR from a successful GitHub Actions artifact for the exact reviewed commit.
- [ ] Confirm the artifact contains `PlatinumBridge-0.1.0-test.jar` and its SHA-256 checksum.
- [ ] Confirm the CI build and unit tests passed.
- [ ] Confirm the target server is Paper 26.1.2-compatible and runs Java 25.
- [ ] Make a complete backup of the test server.
- [ ] Start with a fresh test world/server where practical; do not point at production player data.
- [ ] Do not remove existing plugins from a production server as part of this test.

## Installation

1. Stop the separate test server.
2. Upload `PlatinumBridge-0.1.0-test.jar` into that server's `plugins` directory.
3. Start the server and inspect the complete startup log.
4. Confirm the plugin reports successful enable and the module status output contains no unexpected failures.
5. Stop the server and restart once to verify persistence.
6. If the server fails to start, stop testing and collect the complete log. Do not repeatedly restart against the same test data.

The plugin descriptor keeps the internal plugin name `Platinum` to preserve the existing `plugins/Platinum` data directory identity. The downloadable archive is named `PlatinumBridge-0.1.0-test.jar`.

## First login and Nether Star

- [ ] Join as a new player.
- [ ] Confirm one Platinum Menu Nether Star is supplied.
- [ ] Right-click the Nether Star and confirm the main menu opens.
- [ ] Confirm `/menu` opens the same menu as a fallback.
- [ ] Confirm the key cannot be dropped.
- [ ] Confirm the key is not duplicated by relogging or death/respawn.
- [ ] Open every enabled page and use Back/Close.
- [ ] Confirm unavailable features show Coming Soon/Unavailable and do not open broken workflows.
- [ ] Confirm the Sleeve Collection and Sleeve prototype grant are disabled on the normal profile.
- [ ] Confirm Player Trading and Trade Requests are Coming Soon.
- [ ] Confirm Forge blueprints are not purchasable or executable.
- [ ] Confirm developer test items are not visible or usable to a non-developer.

## Current systems to exercise after successful startup

### Profile and progression
- [ ] Profile opens and displays the current player.
- [ ] Progression page shows level and XP.
- [ ] Skills page lists the configured 11 skills.
- [ ] Gain XP through normal supported gameplay and confirm progression changes.
- [ ] Relog and restart; confirm values persist.

### Economy and shop
- [ ] Open every shop category.
- [ ] Inspect products and prices.
- [ ] Do not perform large or irreversible purchases until price balance and transaction rollback are approved.
- [ ] Verify insufficient funds and full inventory are handled safely.
- [ ] Check buy/sell totals and balances before and after each small transaction.
- [ ] Verify Auto-Sell Chest only sells eligible products and pays the correct owner.
- [ ] Verify spawners are limited to the documented whitelist and do not generate progression XP from spawned mobs.

### Survival and events
- [ ] Confirm thirst and stamina values initialise.
- [ ] Sprint and observe stamina drain/recovery.
- [ ] Drink water and observe hydration.
- [ ] Test body temperature in hot/cold conditions and compare armour insulation.
- [ ] Test medical item crafting and treatment only on disposable test characters.
- [ ] Observe Acid Rain and Blood Moon announcements, damage/buffs and event cleanup.
- [ ] Record any unexpected damage, repeated effects, event overlap or restart persistence issue.

### Platinum Sword
- [ ] Test only the developer-gated Platinum Sword prototype.
- [ ] Compare damage against a normal sword under equivalent conditions.
- [ ] Confirm the canonical Platinum item identity remains after relog/restart.
- [ ] Do not test unapproved additional melee weapons; they are outside this candidate scope.

## Known disabled or incomplete systems

- Player trading (durable escrow/restart recovery not complete).
- Forge upgrades (blueprints disabled pending transaction safety verification).
- The 5 Sleeves development profile (disabled on normal Platinum).
- Zombie hordes, supply drops, complete event rewards/history and full survival HUD.
- Full shop staff editing, complete sell/quantity/receipt workflow and final price balance.
- Full skill trees, attributes, perks and respec.
- Full mob levels, elites, bosses, quests, dungeons, jobs, homes, warps, parties, pets and claims.

These are not test failures if correctly labelled Coming Soon/Disabled. A visible button that starts an unfinished workflow is a defect.

## What to report

For each issue, record:
- exact server software/version and Java version;
- plugin version and Git commit SHA;
- steps to reproduce;
- expected result and actual result;
- full relevant console log/stack trace;
- whether it happens after a fresh restart;
- screenshots only when they add useful evidence.

Do not send player passwords, tokens or unrelated private data.

## Rollback

1. Stop the test server.
2. Remove only the PlatinumBridge test JAR.
3. Restore the test server backup if plugin data or world state changed.
4. Keep the failed test logs for diagnosis.

Do not copy test data into production. A private test candidate does not authorise a public release or MineKeep deployment.


### Auto-Sell Chest protection
- [ ] Confirm ordinary chests are unaffected.
- [ ] Confirm an Auto-Sell Chest cannot be destroyed by entity or block explosions.
- [ ] Confirm fire cannot burn an Auto-Sell Chest.
- [ ] Confirm pistons cannot move an Auto-Sell Chest.
- [ ] Confirm only the owner or an administrator can open/reclaim it.
- [ ] Confirm contents and the custom chest item are returned exactly once when the owner breaks it.


### Nether Star access-item binding
- [ ] Confirm the access star cannot be moved into a chest, shulker, crafting grid, or other container.
- [ ] Confirm shift-click, cursor drag, creative inventory clicks and hopper movement cannot store or move it.
- [ ] Confirm it remains usable if the player moves it to the offhand, or can always use `/menu` as a fallback.


- [ ] Confirm number-key hotbar swaps and offhand swaps cannot move the key into a container.
- [ ] Confirm a key already in the offhand is detected on join and does not cause a duplicate.


- [ ] Confirm legacy menu keys are normalised to exactly one key per player at join, including duplicates in storage/offhand.


- [ ] Confirm right-clicking the menu star in the offhand opens the same Nether Star control centre without duplicate opening or consuming the item.


- [ ] Confirm an Auto-Sell Chest cannot merge with a normal chest and a normal chest cannot merge into an Auto-Sell Chest.


## Samsung Galaxy S23+ Bedrock test pass

Complete this section only after the Paper candidate has passed CI and clean startup on a disposable test server. The separate device-focused sequence is in [S23 Bedrock Test Plan](S23_BEDROCK_TEST_PLAN.md).

### Host and client versions
- [ ] Record MineKeep backend software and exact build (Paper/Purpur/other).
- [ ] Record backend Java runtime.
- [ ] Record Minecraft Java protocol/version and S23+ Bedrock client version.
- [ ] Record Bedrock address/port and Geyser/Floodgate versions.
- [ ] Confirm whether MineKeep exposes a supported custom-pack/mapping delivery path; do not assume proxy files are accessible through backend SFTP.

### Mobile baseline
- [ ] Join from the S23+ using the Bedrock address/port.
- [ ] Verify touch movement, jump, sprint, crouch, swimming, inventory and chat.
- [ ] Open the Nether Star control centre and navigate Back/Close on touch.
- [ ] Verify profile, level, skills, balance, thirst and stamina.
- [ ] Verify shop and survival menus do not depend on mouse-only interactions.
- [ ] Verify event announcements, sidebar, boss bars and nameplates are legible and do not obstruct controls.
- [ ] Verify mobs and world changes are shared with Java players.
- [ ] Reconnect and confirm profile persistence.

### Bedrock content
- [ ] First test custom item gameplay using a vanilla-compatible visual representation.
- [ ] Only then test a Bedrock pack delivered through the confirmed MineKeep/Geyser route.
- [ ] Verify pack acceptance/download, icon, held appearance, dropped appearance, pickup and reconnect.
- [ ] Verify server-side item identity and permissions remain authoritative.

**Important:** a successful Paper build does not prove Bedrock UI, pack or mapping compatibility. Record each result separately. Do not change production MineKeep settings or install the candidate on the live server without explicit approval.


- [ ] Run `/platinum platform` as an administrator on the Paper test server and record the output.
- [ ] Compare the diagnostic with MineKeep's confirmed proxy-managed Geyser/Floodgate status; do not interpret backend plugin absence as proxy absence.


## Batch 8 — backup and restore drill

Complete this on a disposable test server before candidate handover:

1. Stop the test server cleanly after recording the exact commit SHA and candidate JAR checksum.
2. Copy the entire test server directory to a dated backup location outside the active server directory. Include world folders, `plugins/Platinum`, configuration, server properties and any test-only proxy settings under your control.
3. Record the backup location, timestamp, candidate commit and checksum in the test log.
4. Create a separate restore copy from that backup. Do not restore over the original test folder.
5. Start the restored copy and verify world loading, player profile, progression, economy balances and menu access.
6. Compare the restored state with the recorded pre-backup state; record any mismatch and stop acceptance if data is missing or duplicated.
7. Delete or archive the disposable test copy only after the restore result is recorded.

This is a manual whole-server operator procedure. Profile/ledger `.bak` files protect individual data stores but do not replace a complete server backup. Never use a test backup to overwrite MineKeep production or merge test player data into production.

## Batch 8 startup isolation check

- [ ] Confirm the legacy mechanics bootstrap stage appears in diagnostics.
- [ ] In a disposable development environment, deliberately cause one independent legacy mechanics registration failure and confirm native module startup and later bootstrap stages continue.
- [ ] Confirm a reward-ledger initialisation failure is reported independently and does not silently appear as a successful reward service.
- [ ] Confirm the diagnostic report includes the failed stage and that the plugin still shuts down cleanly.

Do not introduce failure injection on the live MineKeep server.
