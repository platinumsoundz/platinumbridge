# PX-01 — Character and Player-Experience Source Audit

**Reviewed:** 2026-11-17  
**Repository:** `platinumsoundz/PlatinumBridge`  
**Branch:** `feature/standalone-core`  
**Scope:** Read-only audit of existing Character, profile, skills, professions, menu and HUD ownership, followed by the first connected Character overview UI slice.  
**Runtime status:** Source-only. No local Gradle build, Paper runtime, MineKeep operation or player acceptance was performed in this session.

## 1. Existing source to preserve

| Area | Existing owner/source | Confirmed position |
|---|---|---|
| Player identity/profile | `PlayerProfile`, `PlayerProfileService`, `PlayerProfileStore`, `PlayerProfileModule` | Profile schema v10; cumulative Platinum XP/level, onboarding, privacy/interface preferences, owned content and exact long-stat counters. File-backed persistence has backup recovery and storage-scope support. |
| Character builds | `CharacterBuildCatalog`, `CharacterBuildService`, `CharacterBuildModule` | Configurable additive tree, prerequisite validation/cycle rejection, build-point costs, one-time specialisation selection, confirmed respec and prestige. The current source catalogue has 10 nodes across four routes and 3 specialisations. |
| Derived stats | `CharacterStatProvider` | Canonical read-only projection of six values: health, stamina, mining speed, gathering yield, damage and defence. It deliberately does not mutate Bukkit attributes or gameplay by itself. |
| Native skills | `SkillDefinition`, `SkillDefinitionCatalog`, `SkillProgressionService`, `SkillProgressionModule` | 11 default skill tracks; configurable XP curves and up to 12 catalogue entries in the current menu. Skill XP and level are profile-backed exact long counters. |
| Skill reward sources | `ProgressionGameplayModule` | Existing event hooks award supported skill XP for combat, defence, farming, foraging, mining, fishing, excavation, archery, movement, brewing and enchanting. Spawner mobs are marked; reward-ledger and cooldown safeguards exist on key reward paths. |
| Professions | `ProfessionProgressionService`, `ProfessionModule` | 13 default professions; independent XP/levels; stable profession identity; one active job with 25% profession XP bonus; event cooldowns and bounded profession money payouts. |
| Main menu/player journeys | `PlatinumMenu` | A 6,178-line menu owner with 54-slot screens, category tabs and existing safety/session handling. Profile, Character Build, Skills, Progression and Professions were separate destinations. |
| HUD | `HudModule`, `UIService`, `UIModule` | HUD uses shared UI ownership for boss/action bars and owns sidebar/nameplate rendering. Sidebar keeps fixed thirst/stamina bars and rotates between PLAYER and SURVIVAL panels. Temperature is shown in the survival panel when enabled. |

## 2. Confirmed gaps and risks

1. **Fragmented Character journey:** Profile, Character Build, Skills, Progression and Professions were separate menu destinations. The player had to understand the internal menu categories rather than one joined-up character experience.
2. **Skill links are now an explicit configurable stat contract at the source-projection layer:** `SkillDefinition` carries validated per-level attribute bonus values; `SkillDefinitionCatalog` reads `attribute-bonuses-per-level`; `CharacterBuildService` now consumes the configured skill catalogue rather than hard-coding the five shipped mappings. The shipped values remain unchanged. The existing bounded PvE combat modifier consumes outgoing damage and defence, and Survival consumes derived stamina capacity. Health, mining-speed and gathering-yield still need their own approved, bounded gameplay consumers; do not imply they already affect gameplay.
3. **Stat projection is read-only:** `CharacterStatProvider` reports values and aggregate bonuses; gameplay consumers must explicitly opt in. It does not itself change health, combat, mining or survival behaviour.
4. **Build respec has no configured economic cost:** it requires confirmation and resets only build-owned choices. No payment or cooldown policy is currently attached. Do not add a charge until the owner approves a cost and the economy transaction path is designed.
5. **Profession/skill overlap needs careful ownership:** both progression modules have event bridges. Existing profession comments deliberately avoid awarding a linked skill where a native skill event already owns that action; preserve this anti-duplication rule.
6. **Navigation is monolithic:** menu routes are centralised in `PlatinumMenu`, but several screens still route back to category hubs and not to the exact parent destination. Avoid introducing another competing router while reducing layers.
7. **HUD scope remains partial:** thirst/stamina are fixed; temperature is conditional; no mana meter is confirmed. The sidebar currently has two rotating panels and a limited conditions count. Do not display mana or other values until an authoritative service and update/cost rules exist.
8. **Boss-bar visibility needs a separate ownership audit:** `HudModule` delegates owned boss bars to `UIService`; mob encounter display policy is not implemented in this class. Trace all callers and the shared UI lease/priority rules before changing spotted/engaged behaviour.
9. **No player-facing visual acceptance:** source inspection cannot establish that the 54-slot layout is comfortable on Java, Bedrock or mobile clients.

## 3. First connected Character overview slice

The first connected Character overview and source-attribution slice is now source-implemented:

- The Player & Profile category now calls the destination **Character**, describing level, skills, professions, attributes and build choices.
- The Character screen now shows player level and total Platinum XP, available/spent build points, specialisation, prestige, active profession and skill count.
- Skill and profession buttons show each configured track's current level and total XP in their item details, while still opening their existing detailed screens.
- Derived attributes now show total value, base value and aggregate bonus separately, with a clear explanation that the bonus comes from skill levels, unlocked build nodes and specialisation.
- `CharacterBuildService` now retains an immutable per-stat contribution map identifying the exact skill, build node and specialisation responsible for each bonus. `CharacterStatProvider.Value` exposes that breakdown, and the Character screen renders the individual source contributions.
- Focused tests now assert that skill, build-node and specialisation contributions remain separately attributable and immutable. These tests are authored but have not been run in this session.
- Direct links to Skills, Professions and Profile & Privacy were added without replacing existing command or category entry points.

Source commits:
- `624c9dea7c04070387651f7af3a292c3f767ccc6` — unify character overview with skills and profession entry points.
- `43b2710081ad6823332c94f00ea8bc3cb75ff916` — show skill and profession progress on character overview.
- `d280550542b92e6d31021dfd9bca35f1f5f1cb40` — retain exact stat contribution sources.
- `016ebcc1e1723efa2fd3ade4721d34f92d7287b1` — expose contribution sources in stat snapshots.
- `79b6127c0573cc0ecf205aa5357f7a71df7c241c` — display exact bonus sources on Character.
- `2c73bdf24ac8be79add68dd61f06920ee0032b96`, `3fee3bc3fe4625b5bde7fc2dc816a54811cc0ebb`, `dc9426de017edc4f0a909289b7dbd867365cc36d`, `fc27f9fb75893157b5c8e234d8c3781798051d51`, `45a030356b3a4bcb9ab747fd56ebe9b821729cd7`, `128d5dd359f6d783507c1f54c894d3b378273111` — implement validated configurable per-level skill stat bonuses and connect the active Character Build service to the configured skill catalogue.
- `838f2a54283516fe353ddbc98bcd2a897d701f48`, `f04411cd632c81d52fbe312831f0db3a1f519707`, `ab58aa2ad9624a4c416c954fce719fa1b9eeb318` — test configurable skill stat bonuses and document the new configuration setting.
- `0dbbd0aff94f3acd029316c37ff7257ffc5445c0`, `877e4ffb25d582ec024b2981f4e102b7df72d965`, `cd64f1011bdfeac292caebddfb330857cafec790` — add and strengthen contribution-source tests.

These commits are on `feature/standalone-core`. They are not build-verified in this session.

## 4. PX-02 — Branching skill-tree foundation

The follow-on source batch extends the existing build tree rather than creating a second progression system.

- Node prerequisites now support multiple required parents. Every parent must be unlocked before purchase; unknown parents, self-dependencies and cycles are rejected.
- The built-in catalogue now has ten nodes across four routes: endurance/fortitude/bulwark, precision/trailblazer/duelist, efficient-miner/resourcefulness/prospector, and a cross-route wayfinder.
- Nodes can declare stable `passive:<id>` and `ability:<id>` unlock entitlement IDs. The service exposes immutable entitlement queries and removes tree-derived entitlements on respec. `AbilityService` now checks a declared `ability:<registered-id>` entitlement both before and immediately before execution; abilities not declared by the tree keep their existing access rules. The built-in `ability:trail-mark` is only a contract at this stage because no `trail_mark` action has been registered. Passive entitlement IDs remain contracts until a real passive consumer is registered.
- Character menu lore shows all required parents, missing parents, point costs, stat bonuses and declared unlock entitlements.
- Existing node IDs, profile storage keys, single-prerequisite configuration and the current confirmation-only respec path remain compatible.
- Respec continues to clear only build-owned choices; it does not charge money, erase skill/profession XP, alter inventory or remove manual unlocks. A confirmed respec with no existing choices now returns `NO_CHANGES` and does not inflate the respec counter. No economic cost was invented.

Focused regression tests cover all-parent requirements, custom multi-parent configuration, entitlement visibility/removal, unknown parents, cycles and invalid unlock IDs. Tests are authored but have not been executed locally.

Source commits:
- `f5e95bd31bf127d81c90ad4cf4485ad050e9dcf8` — add branching prerequisite and unlock definitions.
- `da70ac375b7a927b421821101327b1d510932a47`, `9cb54789ce565f4527bbed6769c7a28f09174161`, `1036790e57f99f67e371c2971f52fb5f51822e2f` — connect declared active ability entitlements to the central ability activation gate, rechecking after pre-activation events.
- `102f12258bd2ab87ce3dbbde8a4862e726578627`, `96864b2a97bab63e20931f82774e02bf13c0fe2c` — test the distinction between declared and earned entitlements and correct the point-budget fixture.
- `d3031bc8bb24be2012138b7f6824a31545913b54`, `3ff4c605993e6861cb0b3f410c55f341245ce7cf`, `d80bbb90f27076803738f6ef2145a105e2255c58` — make empty respecs a no-op and cover the safeguard.
- `8fa86e79265b86cd85e0d4e43aaf352a8d5ca551`, `a677b8c77b07d372441a3a7fb9baddcec94ce4ee`, `b7fcf5154ea69d44c7d9b65b546673a8e7a4af56` — evaluate all prerequisites and expose missing requirements/entitlements.
- `ec1641770f0d9e13724ac56d0b897a566a61cae6` — show branch requirements and rewards in Character.
- `de7d0b957d3dee59dbc81bc08600e3f95626cbf9`, `9d2158a43ae35d82606a1b73a70a417bb560536c`, `c7c56a5347534386b6c4c0eaae4c0a652c8a1ec4` — add and harden branching-tree regression tests/config validation.
- `cc74818b650f3d0965662c5ec59601f1e0fbeb25` — document the config contract.

## 5. Next implementation dependencies

1. Create a stable Character overview/read model so menu rendering does not duplicate progression calculations or silently show unavailable services as real values. The current menu reads the existing services directly; this is a first connected slice, not yet a dedicated read model.
2. Validate the configurable per-level skill-to-attribute contract with Termux tests. Existing damage/defence and stamina consumers are present; design bounded consumers for health, mining speed and gathering yield before treating those values as gameplay effects. Default balance and legacy skill IDs are preserved.
3. Audit the current skill-tree model for branches, prerequisites, point costs, active/passive unlocks and respec safeguards. Keep build nodes distinct from the 11 skill XP tracks unless a deliberate unified design is approved.
4. Decide and document the respec economic policy before any payment implementation. Until then, preserve the current confirmation-only respec.
5. Flatten menu journeys incrementally, preserving permissions, click safety, session identity and existing command entry points.
6. Continue the HUD ownership audit separately; do not add mana or temperature meters as decorative UI.

## 6. Verification required

- Owner runs `bash ./gradlew --no-daemon clean test build --console=plain` in Termux against the latest branch.
- Review all test failures and generated JAR output before copying it.
- Test Character overview, skill details, profession details, build-node unlock, specialisation selection and respec on a disposable Paper server.
- Check Java and Bedrock/MineKeep inventory rendering and click behaviour.
- No live MineKeep changes, production profile/economy changes, deployment, merge, release or Test Mode activation are included.


## 7. PX-02.2 — Character navigation and community entry-point flattening

The next connected menu batch keeps the Character journey intact while reducing unnecessary detours:

- Skills and skill-detail pages now carry an explicit parent destination instead of a profile-only boolean. Opening Skills from Character returns to Character after browsing details or Equipment Mastery; the existing progression and profile entry routes retain their own parents.
- Professions opened from Character now retain that parent through the profession list and the clear-active-job confirmation. Existing main-menu and progression-category entry routes still return to Skills & Progression.
- Skill list rendering and click selection now use the same sorted catalogue order, preventing a click from opening a different skill than the displayed icon when config order differs.
- Skill details now explain configured per-level Character stat bonuses and supported XP reward-source IDs, so players can see what a skill contributes instead of only its linked attribute names.
- The Community category no longer presents a nested generic Community Hub as its primary destination. Friends, Groups & Guilds, Mailbox, Player Trading, Trade Requests and Community Tools are direct entries. Click-time availability rules and focused tests were updated for the new slot map.
- Community Tools retains the existing full community screen for block, teleport, party and guild controls; existing service owners and permissions remain unchanged.

Source commits:
- 55d5f71c71b7a92218f11cb8c79a110864b52d70 — preserve Character parent navigation across skills and professions.
- 6f239cd95c18f85b9fc81ea8dd611adb6d660f86 — explain skill bonuses and align skill click ordering.
- e6580b086f57282e9638cca8d0e5e2ca528c0a56 — flatten Community category destinations.
- 077fdba6f3b102c260ca52ad56dcc27cf1aecaa6 — guard flattened Community destinations at click time.
- 4171541d3abb75321b9e36ef73ee5fab1dbdfd00 — update Community availability regression coverage.

These changes are source-only and have not been compiled or tested locally in this session. Paper/Bedrock visual acceptance remains outstanding.

## 8. PX-03.1 — Shared bottom-centre navigation foundation

A reusable `MenuNavigationLayout.bottomCenterSlot(inventorySize)` rule now returns the centre slot of the bottom row for valid 9–54 slot inventories and rejects invalid inventory sizes. Unit tests cover every supported inventory size and invalid boundaries.

The shared rule is now used by category menus, Character/Profile/Survival/Progression/Skills/Professions/Equipment Mastery/skill details/Forge and shop/market navigation. Their back arrow is placed at the bottom-centre slot, and the corresponding click handlers were migrated with it.

Additional navigation adjustments:
- Category root screens now use a yellow back arrow in the bottom-centre slot to close the menu, replacing the old grey barrier close control.
- Emergency Respawn moved to the bottom-left corner of the Player & Profile category. Its separate confirmation screen now has a bottom-centre back arrow; both Cancel and Back return without triggering death.
- Existing destructive/reset controls remain separate and are not repurposed as navigation. The respec action remains a separately confirmed red control.

Source commits:
- 58f18403d68bbfd59e306d6ac35f1bb594a6b905 — standardise bottom navigation on player and Character menus.
- 48749cdb1d09ddbb9dd1825b959900e2d7f8dae4 — align Profile and Survival return controls.
- 6bc70e0e116912938190e4a62a3eb64b5d31232a — complete Profession and Survival bottom navigation migration.
- f02140eaf42a47c6621387795769c6a8711671aa — standardise Emergency Respawn confirmation back control.
- 5b0c02a8dbe36388ba2867918f46f59b8f449e25 — add reusable navigation layout.
- 1c6979ee18fba96a4c27aaa1212a5694cc2b5c30 — test bottom-centre slot calculation.
- 4e32216db14e65a1e808f4e1c89dd5538c7ddf04 and c77a5aa295a5d889d6ffbc30f4a1caef5c0f7597 — use shared layout across main, shop and market navigation.

Verification status: source review only; local Gradle compilation/tests and Paper menu interaction testing remain outstanding. No live server changes.

## 9. PX-03.2 — Compact community navigation

The same bottom-centre rule now supports compact inventory sizes. Community Groups, Party Travel, Towns & Nations, faction/settlement leave confirmations and treasury history have been adjusted so their back controls sit in the centre of the bottom row without covering active controls.

- Community Groups moves Diplomacy to slot 24 and uses slot 22 for Back.
- Party Travel moves Decline Invitation to slot 21 and uses slot 22 for Back; Accept remains slot 20.
- Towns & Nations moves the nation-election action to slot 23 and uses slot 22 for Back.
- Faction and settlement leave confirmations have explicit Back controls at slot 22, separate from Confirm and Cancel.
- Treasury History expands from 27 to 36 slots so its 17-entry history list remains intact and Back can sit at slot 31.
- The handbook retains its existing slot-26 back control because slot 22 contains Village Services; no content is overwritten.

Source commits:
- eef3775d04f406398b9f05584ffb4e28500a5d5c — compact community menu navigation.
- fdc827d952ffff4855c7a663c71a8b5fa2879f50 — explicit Back controls on leave confirmations.
- 5498b3acd14c5a5fa19b1507bbb8dd6e972a6702 — expand Treasury History to preserve entries with the shared footer.
- 30859d392fec3dc234eb5cde70e849d1e86e9602 — align Party Travel footer.
- 0d5940596ac233a0c2a3c1cd410952b42b4103ff — preserve Handbook Village Services content.

## 10. PX-04 — Character gameplay integration, first pass

## 10. PX-04 — Character gameplay integration, first pass

### Trail Mark ability
`MovementAbilityModule` now registers `trail_mark` with the shared Ability Engine. The existing AbilityService entitlement check protects it using `ability:trail_mark`, including the post-event recheck. The ability also requires the Character Build gameplay feature to be enabled, a nearby valid hostile Monster, and 8 stamina; cooldown is 30 seconds. It temporarily points the player's compass at the nearest valid hostile within 24 horizontal / 12 vertical blocks. After 8 seconds it restores the previous compass target only if the player has not changed the target meanwhile. No mob metadata, glowing state, damage, or world blocks are modified.

### Live combat passives
- `passive:unyielding`: +0.02 derived defence, source-labelled in the canonical Character stat breakdown.
- `passive:measured-strike`: +0.02 derived outgoing damage, source-labelled in the canonical Character stat breakdown.
- Both use the existing bounded PvE-only CharacterBuildDamageModifier. PvP and named vanilla boss protections are retained.
- Added CharacterBuildService tests for both effects and their exact source contributions.

### Remaining integration gaps
- `passive:deep-survey` is still a declared entitlement without a live consumer. Mining speed and gathering yield are not yet applied to block breaking/drops. Do not count this as implemented.
- The CharacterStatProvider remains a read-only projection for consumers not yet connected. Mana is not currently a verified resource service; do not add a decorative meter or fabricate a value.
- No additional menu migration was made in this sub-batch; the prior navigation audit's Handbook exception remains intentional.

Verification: source review only. Local Gradle tests/build and Paper runtime checks have not been run. No live server changes.

## 11. PX-05 — HUD progression and temperature pass

## 11. PX-05 — HUD progression and temperature pass

The fixed sidebar resource area now includes Temperature alongside existing Thirst and Stamina when the matching Survival feature is enabled. Temperature is mapped from the Survival body's 20–50°C simulation range, displays the current value, and uses configured hypothermia/heatstroke thresholds for warning and critical colours. This avoids treating temperature as a simple one-direction low-is-bad bar.

Sidebar rotation now cycles Player, Character and Survival panels. Character displays the active profession and level plus Mining, Fighting, Defence and Agility skill levels. Survival retains condition counts; temperature is no longer duplicated there. Tests cover temperature range mapping, threshold colours and warning output.

Mana is not displayed: the source audit has not established an authoritative mana resource owner or any gameplay costs/regen. A real profile-backed resource and at least one legitimate consumer are prerequisites; no decorative value is introduced.

Verification remains source-only; no Gradle build/test or Paper runtime check has been performed.

## 12. PX-06 — Mob tracker visibility and encounter priority

## 12. PX-06 — Mob tracker visibility and encounter priority

The per-viewer mob tracker now respects actual visibility and combat context instead of selecting the nearest hostile solely by proximity.

- Current line of sight reveals a mob; once seen, it remains eligible for a 3-second spotted-memory window.
- Target acquisition or damage exchanged between a player and mob records engagement for 6 seconds. Projectile shooters are resolved to their owning entity.
- Boss, Champion and Elite ranks receive higher tracker priority than lower ranks; engagement breaks ties within a rank, followed by distance.
- Existing per-player tracker opt-in, 24-block scan radius, per-viewer scan budget and one-bar presentation remain.

Added `MobTrackerRules` and unit tests for visibility/expiry and rank/engagement priority. Source-only; no Gradle build/test or Paper runtime check has been run.
