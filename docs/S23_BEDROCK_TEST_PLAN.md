# Samsung Galaxy S23+ Bedrock Test Plan

**Purpose:** prepare the first real PlatinumBridge cross-play test on the user's Samsung Galaxy S23+ through MineKeep.
**Status:** preparation only. No verified plugin JAR, no live-server changes, and no Bedrock pack deployment have been completed.
**Primary route:** Bedrock client → MineKeep Bedrock address/port → MineKeep-managed Geyser/Floodgate proxy → Paper backend → PlatinumBridge.

## 1. Platform decision

Paper is the selected baseline for the first test candidate.

Reasons:
- PlatinumBridge is built against the Paper API and its current Gradle build declares Paper API `26.1.2.build.74`.
- Paper is the primary target for the plugin's server-authoritative gameplay.
- Geyser/Floodgate cross-play is a proxy concern; choosing Purpur does not remove the need for Geyser, Bedrock resource packs or custom mappings.
- Purpur is a Paper-derived alternative worth a later compatibility check, not a reason to change the first test target while the plugin is still being stabilised.

**Important:** the configured API target is not proof that the current MineKeep instance runs this exact Paper build or Java runtime. Confirm the live server software/version and Java version in the MineKeep panel before installing anything. If the live server differs, build and test against its supported API/runtime first.

## 2. Required facts to confirm before installation

Record these values from MineKeep and the Bedrock client:
- Backend software: Paper, Purpur or other; exact build/version.
- Backend Java runtime.
- Minecraft Java protocol/version.
- MineKeep Bedrock address and port.
- Bedrock client version installed on the S23+.
- Geyser and Floodgate versions and whether MineKeep manages them at proxy level.
- Whether the server currently accepts Bedrock players.
- Whether the owner can configure or request a Bedrock resource pack and custom item mappings through MineKeep support/panel.

Do not infer proxy access from backend SFTP access. Do not attempt to upload Geyser mappings into backend plugin folders.

## 3. First test candidate gates

A candidate may be installed on a disposable/private test server only after:
1. GitHub Actions successfully runs on the exact commit.
2. Gradle clean test build passes.
3. The artifact contains `plugin.yml` and `com/platinum/Platinum.class`.
4. A SHA-256 checksum is published with the JAR.
5. Plugin metadata and config defaults are checked.
6. A clean Paper startup and shutdown test succeeds.
7. The test server is backed up and does not use production player data/worlds.

A failed workflow with no runner steps is an infrastructure result, not a compiler pass or fail. No JAR is installable until the artifact is verified.

## 4. S23+ Bedrock acceptance sequence

### A. Baseline connection
- [ ] Join using MineKeep's Bedrock address and port.
- [ ] Confirm normal authentication and successful spawn.
- [ ] Move, jump, sprint, crouch, swim and use touch controls.
- [ ] Open inventory, hotbar, chat and pause/settings screens.
- [ ] Interact with doors, chests, crafting tables, furnaces and ordinary containers.
- [ ] Reconnect and confirm the player returns safely.
- [ ] As an administrator, run `/platinum platform` and record its read-only output. `UNKNOWN` is expected until a trusted platform provider is available; backend plugin absence does not prove the proxy lacks Geyser/Floodgate.
- [ ] Record any touch-control or inventory interaction that behaves differently from Java.

The administrator-only `/platinum platform` diagnostic reports the backend runtime and registered platform providers. It cannot independently inspect a MineKeep-managed proxy; confirm proxy services with the host.

### B. Shared gameplay
- [ ] Confirm the Bedrock player receives the same server-side profile and overall level.
- [ ] Confirm money, skills, thirst, stamina and progression are server-authoritative.
- [ ] Confirm Nether Star menu access and the `/menu` fallback.
- [ ] Confirm the shop and other inventory menus are usable with touch controls.
- [ ] Confirm event announcements, boss bars, scoreboard/sidebar and nameplates render acceptably.
- [ ] Confirm mob levels, health and server-side behaviours affect the Bedrock player correctly.
- [ ] Confirm Java and Bedrock players can see and interact with the same world changes.

### C. Custom content
- [ ] First verify a vanilla-represented custom item identity works without a custom pack.
- [ ] Only after the MineKeep pack route is confirmed, deliver a minimal Bedrock pack.
- [ ] Record pack UUID/version/hash and the exact Geyser mapping version.
- [ ] Confirm the Bedrock client receives and loads the pack.
- [ ] Test the custom item icon, held appearance, dropped appearance, pickup, use, death/drop, reconnect and server restart.
- [ ] Verify that the server still validates the canonical Platinum item identity; the client pack must never be trusted for item stats or permissions.

### D. Environment and creature behaviour
- [ ] Confirm day/night and weather changes are visible.
- [ ] Confirm animal and hostile-mob AI changes are server-side and visible to Bedrock players.
- [ ] Test drought/flood only in a disposable test world and only after their reversible block-edit safety system exists.
- [ ] Never test destructive environmental events in the live world.

## 5. Touch-first design requirements

The S23+ is a phone, not a desktop with a mouse. Review:
- Large, clearly separated menu buttons.
- Minimal nested menus and short labels.
- No reliance on chat commands for routine player actions.
- Inventory click/drag interactions that work with touch.
- Bedrock Forms fallback for workflows that do not translate reliably through inventory GUIs.
- Scoreboard and actionbar content that does not cover important mobile controls.
- No requirement to download or manually import a pack unless MineKeep's delivery route requires a documented client-side step.

## 6. Compatibility reporting labels

Every feature must use one of these labels:
- **Shared server logic:** gameplay runs on the server for both editions.
- **Bedrock UI verified:** tested with touch controls on the S23+.
- **Bedrock pack verified:** correct pack delivered and loaded.
- **Bedrock mapping verified:** custom item/entity mapping works through the actual MineKeep Geyser version.
- **Not yet verified:** source exists but no S23+ test evidence.
- **Unsupported/fallback:** feature uses a safe vanilla-compatible representation.

A feature must not be called Bedrock-compatible merely because the Paper plugin compiles.

## 7. Safety and rollback

- Use a separate test server/world wherever possible.
- Back up before installation and before any pack or world-event test.
- Do not remove MineKeep's Geyser/Floodgate services or other plugins.
- Do not change the production server software from Paper to Purpur as part of the first test.
- Do not upload a candidate JAR to the live server until the Owner explicitly approves that exact deployment.
- If the plugin fails startup, stop the test, preserve the full console log, remove only the test JAR and restore the test backup.

## 8. First-test outcome

The first S23+ test is successful when the Bedrock player can join, use the Nether Star control centre, move through core gameplay, retain profile/progression after reconnect, and participate in shared server-side systems without errors. Custom Bedrock textures and advanced mappings are a separate later gate; they must not block an initial vanilla-representation gameplay test.
