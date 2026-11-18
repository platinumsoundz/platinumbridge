## Community service input guards

- Hardened direct service entry points so a null actor/target or a self-target cannot trigger a null dereference in friend removal or guild invitations.
- This is defensive service-layer validation in addition to the menu-level eligibility checks. No behavior is changed for valid player actions.

## Friend-request inbox respects current block settings

- Pending friend requests are now hidden when either player has blocked the other, including legacy requests that predate the block.
- Null recipient lookups return an empty list. The acceptance method still independently rechecks the block relationship before creating a friendship.

## Invitation menus only show actions the recipient can currently accept

- Party and guild invite lists are now hidden when the recipient has already joined a party or guild.
- Faction and town invitation lists are hidden when the recipient is already a member of one.
- Nation invitations are shown only to the current town mayor, matching the service rule that only the mayor can accept a nation invitation.
- These are menu/read-side safeguards; the service acceptance methods continue to enforce membership and leadership independently.

## Pending invitation visibility follows current social permissions

- Party and guild invitation lists now suppress stale invitations whose party/guild no longer exists under the invited leader/owner, and invitations where the recipient and current leader/owner are blocked in either direction.
- Faction, town and nation invitation lists now apply the same two-way block check against the current faction owner, town mayor or nation owner before presenting an invitation.
- This complements acceptance-time checks: a newly blocked relationship no longer leaves an actionable-looking invitation in the Community menus. Existing stored entries are harmless and are filtered from view; acceptance continues to revalidate before saving.
- Source-only change; Gradle tests/build and Paper runtime checks remain pending.

## Direct teleport request countdown privacy recheck

- Pending direct teleport requests are removed from the recipient's list when either player blocks the other, rather than remaining visible until expiry.
- The delayed teleport completion now rechecks that the feature remains enabled, both players are online, consent still exists, the two-way block relationship still permits interaction, neither player is combat-tagged, and the destination remains safe.
- Added focused TeleportRequestRules coverage for the completion-time checks. Source-only; Gradle tests/build and Paper runtime checks remain pending.

## Party travel stale-leader and block enforcement

- Party travel requests now respect the same two-way block relationship as other direct social interactions.
- Pending requests are removed when the original requester is no longer the current party leader, when the recipient leaves the party, or when either player blocks the other.
- Acceptance and delayed teleport completion both recheck current leadership, party membership, block state, combat state and destination safety. A leadership transfer or newly applied block during the countdown therefore cancels the travel.
- Extended the pure PartyTravelRules regression tests for stale leadership and blocked relationships. Source-only; Gradle tests/build and Paper runtime checks remain pending.

## Follow-up CI status — community invitation and faction transfer changes

- The configured GitHub Actions job continued to fail immediately on subsequent commits, including the latest pre-documentation source/test commit `81f6969af31c3309978c86f3ba6865e21cd6f3eb` (run `44322152789`).
- The job result contains no step summaries, and the job-log endpoint returns `BlobNotFound`; no compiler or test diagnostic is available to identify a source-level cause.
- The branch remains unverified until a working runner or local Termux Gradle run completes successfully. No deployment or merge has been attempted.

## Faction leadership transfer workflow

- Exposed the existing faction leadership-transfer service action through the Groups menu, with a dedicated online-member chooser and an explicit confirmation screen.
- The confirmation stores the exact faction UUID and selected successor. The handler rechecks current faction identity, ownership, target membership and online status; FactionService also provides an expected-faction overload and repeats the owner/membership checks before saving.
- Added focused stale-faction identity regression tests and chooser presentation coverage.

## Community invitation privacy and block enforcement

- Exposed CommunityService.mayInteract as the shared social permission check so faction and settlement services can apply the same two-way block rules as friends, party and guild invitations.
- Faction invitations now reject blocked relationships both when sent and when accepted, checking against the faction's current owner.
- Town invitations now reject blocked relationships both when sent and when accepted, checking against the town's current mayor.
- Nation invitations to towns now check the nation owner against the target town mayor; acceptance rechecks the town mayor against the current nation owner.
- Existing SocialBlockRulesTest already covers both directions of the block rule; integration/runtime behavior still requires the full Gradle test run.

## Verification note — GitHub Actions

- GitHub Actions automatically triggered the configured Gradle build workflow on source pushes to this branch. The latest code-triggered run (commit 2bcc41dc3c7659840a4c37f28eaeee3fc5c250c0) concluded `failure` within seconds.
- The GitHub job reported no step summaries, and the workflow-job log download endpoint returned a missing-log response. The failure therefore could not be attributed to a Java compile/test error from available evidence.
- Treat this branch as not build-verified until a successful Gradle run is obtained locally or through a functioning Actions runner. Do not interpret the red workflow result as proof that the source changes themselves are the cause.

## Community leadership transfer hardening

- Added an explicit party leadership transfer confirmation; the exact party UUID and chosen successor are carried into the confirmation handler.
- Added a service overload that refuses to transfer party leadership if the owner's current party no longer matches the confirmed party.
- Hardened the existing guild leadership transfer confirmation in the same way: it now carries the exact guild UUID as well as the selected successor, and the service rechecks that guild identity before saving.
- Added focused regression tests for party and guild transfer identity rules, and updated the community-group renderer test for faction-owner rank controls.

## Leadership transfer confirmation safeguards

- Party leadership transfer now opens a confirmation screen showing the selected successor and the ownership change; the confirmation stores the expected party leader UUID.
- CommunityService now exposes an expected-party overload for leadership transfer and rejects a stale party identity before changing membership or roles.
- Guild leadership transfer confirmations now store both the expected guild UUID and selected successor; the handler and service recheck the same guild, owner role and target membership before saving.
- Added focused identity-rule regression tests for party and guild leadership transfer confirmations.

## Faction rank controls

- Added an owner-only Manage Faction Ranks action to the Groups menu, backed by the existing FactionService.setOfficer permission and membership checks.
- The player chooser includes only other online faction members; the service revalidates ownership and membership when the rank change is applied.
- Added faction-owner state validation to the Groups renderer snapshot and presentation coverage for the faction officer chooser.

## Community action lifecycle continuation — party and faction safeguards

- Added a party-leave confirmation page carrying the exact party leader UUID; confirmation rechecks current membership before acting.
- Added a CommunityService.leaveParty(actor, expectedPartyLeader) overload while retaining the compatibility method. It verifies the current party identity and actual member-list entry before changing membership.
- Party private-chat state is now cleared only after the party membership save succeeds.
- Added party confirmation identity rules and regression tests for changed or missing party identities.
- Added a faction-leave overload bound to the expected faction UUID and updated the confirmation screen to carry and recheck that identity before leaving.
- Added faction confirmation identity rules and regression tests.
- Exposed the existing owner-only faction officer-rank service action in the Groups menu, with online member selection and service-side ownership/membership revalidation.
- Added renderer snapshot coverage for faction owner rank controls.

Verification status: GitHub source read-back completed for the changed service, menu, renderer and focused tests. Gradle tests/build and Paper runtime checks have not been run. No deployment, merge or live-server operation was performed.

> **V2 PlatinumMenu modularisation — Guild departure confirmation and persistence lifecycle — 2026-11-18:** Replaced the Community Hub's immediate guild-leave action with a dedicated confirmation screen showing membership, shared-storage/chat impact, owner succession and the empty-treasury requirement for final-member disband. The confirmation captures the exact guild UUID; the handler checks current membership and the service overload revalidates that same guild before mutation. Hardened `CommunityService.leaveGuild` to reject null actors, avoid mutating the in-memory guild-chat toggle before persistence succeeds, and retain the old API through a compatibility overload. Added pure guild identity confirmation rules and tests. Commits: `1f7262ddb0fceb384cb2b6676c9ce7474cb8a5c3`, `71fcb0b068c83b516146515343f1d8b141ffd528`, `c85b7e61fcffe4fa03b386d2986d1dae775199d6`, `194b5fd7e7de5834c7ab8209fbc5ce136a2511d5`. Source/test only; tests/build and Paper/Bedrock runtime acceptance not run. No schema/config/economy/player-data changes, deployment, merge, release or live MineKeep operation.

> **V2 PlatinumMenu modularisation — Town officer management action completion — 2026-11-18:** Connected the existing service-owned `setTownOfficer` capability to the Towns & Nations menu. Current mayors now have a dedicated Town Member Ranks action; the selector lists only other online members of the actor's current town, and the service rechecks mayor authority and target membership when the action is applied. Added explicit player-facing selector title, gold role icon and action guidance, plus a renderer-title regression assertion. Commits: `543af92125d6a2723b0c09ffe1be3b60693a7d7c`, `7296ef7294968750218247118d46e1298a5df8d8`, `2c4c4ddffbcde3dfa1f0a6fbbe1e32ec249c874a`, `bf7ad88af632e97635f805596247407aba46176e`. Source/test only; tests/build and Paper/Bedrock runtime acceptance not run. No schema/config/economy/player-data changes, deployment, merge, release or live MineKeep operation.

> **V2 PlatinumMenu modularisation — Community settlement authority and stale-confirmation continuation — 2026-11-18:** Closed two settlement action lifecycle gaps discovered during the Community flow review. Town election finalization now requires the current mayor at the service boundary (previously any town member could invoke finalization after the vote timer expired). Nation election start and finalization now both require the actor UUID to match the persisted current nation owner (previously any member-town mayor could start/finalize). Added pure authority rules and regression tests for non-owner/non-mayor, null and malformed stored-owner identities. Town/nation leave confirmation now captures the exact settlement UUID; the click handler rechecks current membership and the service overloads enforce the expected ID atomically before mutation. Added confirmation identity rules and tests for stale/mismatched/unsupported settlement targets. Commits: `44374f35a956fd6b5a5277ee174fba55069c28da`, `5af942a5dad12d64f796cf1b307ce18a53271d2d`, `9534fab3972cba8f5dd86b31c58657edf586f7ae`, `aba7a7d47764cb5b1a32e4224c7c84aa28362dca`, `59f9ec534cce062ea923fc02312e08edbd9552db`, `655749d224e50587db049539c3150fd2394b2f28`, `280eb314c335a35d76846a561457c6c931808c76`, `188b3a2d1ab2307783b60d235b9fa521200cefb0`, `56fe8d07ece7df31fcc72bcc84c398d2f582f8e0`, `d0aa34fa5fa586a044b2b58a063c64b23d426db4`, `f5d8d3ea06f911b5b5caf562e8415270bed225c6`, `ca0eb95106cb5c858afa6d07f1ef28c0504f2157`. Source/test only; tests/build and Paper/Bedrock runtime acceptance not run. No schema/config/economy/player-data changes, deployment, merge, release or live MineKeep operation. Continue remaining Community action flow review before moving to Diagnostics and Developer Workflows.

> **V2 PlatinumMenu modularisation — Community destructive-action confirmation slice — 2026-11-18:** Added a dedicated confirmation page for blocking an online player and removing an existing friend. The page carries only the selected action and target UUID; on confirmation, the handler re-reads the actor's current blocked/friend lists, rejects self/unsupported/stale selections, and requires a block target to remain online before invoking the existing service-owned mutation. The Community service remains authoritative for block limits, interaction restrictions, persistence and audit. Added pure eligibility rules and tests for already-blocked targets, stale friendship, self-targeting, null values and unsupported actions. Removed the obsolete direct friend-removal path. Commits: `3ddc2ad86fd810c06f9f77f3911f691e1f07bc5e`, `a4a8602cd732add84019eac5343d0b44b0eeba4a`, `e01ca4ecd6922842e42e42e0209a6133091f913e`, `bf2989e8fb5c767b89b4e50d71da5eae0a8dae5e`. Source/test only; tests/build and Paper/Bedrock runtime acceptance not run. No schema/config/economy/player-data changes, deployment, merge, release or live MineKeep operation. Next: continue remaining Community action flows, including invitation/role and settlement lifecycle coverage.

> **V2 PlatinumMenu modularisation — property action lifecycle batch — 2026-11-18:** Added a separate property-unclaim confirmation screen with the exact claim identity, owner and chunk, explicit cancellation, and clear impact/furniture guidance. The confirmation payload carries the claim key, and `PropertyService.unclaim(actor, expectedClaimKey)` revalidates that exact claim atomically under the service lock before mutation. Existing owner/group-role authorization, persistent furniture protection, home cleanup, persistence and audit remain service-owned. Added `PropertyUnclaimMenuRenderer`, `PropertyUnclaimConfirmationRules` and focused tests for confirmation snapshots and stale/missing/unavailable claim rejection. Refreshed project indexes to 550 main Java files and 376 test Java files. Source-only; no build/tests or Paper runtime verification claimed. No schema/config/economy changes, deploy, merge, release, Test Mode or live MineKeep operation. Branch: `feature/standalone-core-v2`; next focus: remaining Community action flows.

> **V2 PlatinumMenu modularisation — diplomacy relation detail batch — 2026-11-18:** Added an immutable read-only relation snapshot to `CommunityDiplomacyService` for the formal relation state, incoming/outgoing alliance proposal and recorded timestamps. Added `DiplomacyRelationMenuRenderer` and a new in-menu journey from a group's diplomacy actions to a paginated relation list and per-group-pair detail screen. `PlatinumMenu` retains fresh source-leadership checks, target validation, click routing and navigation; the diplomacy service remains the authority for relation state and mutation. Added focused renderer/service-contract tests and refreshed both generated project indexes (548 main Java files, 374 test Java files). Source-only; no build or tests were run, and no Paper/Bedrock runtime verification is claimed. No persistence schema/data change, config change, economy mutation, deploy, merge, release, Test Mode or live MineKeep operation. Current branch: `feature/standalone-core-v2`; source checkpoint after this batch: `e470ede05fc638c5ff2813bc9c30acca4190ce71`. Next: property action lifecycle, then remaining community action flows.

> **PX-02 custom challenge progression correction — 2026-11-17:** Unique event and vanilla-landmark discoveries use an atomic profile transaction for their built-in weekly challenge. That special path previously skipped approved player-created challenges using the same objectives, leaving those challenges visible but unable to progress. The unique-activity path now advances matching approved challenges after the built-in transaction succeeds, while excluding the already-committed built-in challenge to prevent double counting. Added a shared matching rule and regression tests for custom event/landmark objectives, exclusion of the built-in challenge and invalid/mismatched inputs. Source-only; tests/build and Paper acceptance remain outstanding. Commits: `d3e9cc7`, `399538e`, `000062f`, `9abb9c4`.

> **PX-02 Wayfinder entitlement correction — 2026-11-17:** The registered ability ID is `trail_mark`, while Character-tree unlock IDs use kebab case (`ability:trail-mark`). Added a shared, validated mapping from registered ability IDs to stable Character entitlement IDs and wired the central AbilityService gate through it. This ensures Trail Mark's unlock is enforced centrally, including the post-pre-activation recheck, rather than relying only on the movement input listener. Added mapping tests and a cross-check against the actual Character build catalogue. Source-only; tests/build and Paper verification remain outstanding.

> **PX-02 skill/quest polish — 2026-11-17:** Skill detail categories and linked attributes now use readable labels; the default Defence skill uses British spelling, and skill level-up messages use the configured skill display name. Archery XP guidance now accurately says arrow hits rather than implying every projectile type is supported. These changes complement the Trail Mark, Character, profession and quest-board improvements below. Source-only; tests/build and Paper verification remain outstanding.

> **PX-02 follow-through — 2026-11-17:** Fixed a Trail Mark refresh edge case: replacing an active tracking session now restores the compass target from before the first session before capturing the next session's baseline. Character/Skills and Jobs menus now consistently display player-facing attribute, profession, active-job and unlock names. Quest-chain prerequisite labels now show quest titles rather than internal IDs. Activity Board challenge availability now explicitly checks the racing feature and hides any custom challenge whose objective has no supported handler; this closes the Weekly Racer false-availability case when checkpoint racing is disabled. Added pure availability rules and regression tests. Source-only; tests/build and live Paper acceptance remain outstanding.

> **PX-02 Wayfinder Trail Mark and Character menu usability — 2026-11-17:** Completed the previously missing player activation path for the existing Trail Mark ability. Wayfinder players can now sneak while grounded and not sprinting when a hostile is within 24 blocks. The ability costs 8 stamina, has a 30-second cooldown and tracks the selected hostile's current location through the compass for 8 seconds, updating every 5 ticks. Tracking ends safely if the player dies, disconnects, changes world, the target dies/disappears, or the player changes their compass target; the previous compass target is restored only while Trail Mark still owns it. Tracking tasks are cancelled on quit and module shutdown, and failures restore state safely. Added pure lifecycle/input rules and regression tests. The Character screen now uses player-facing node, specialisation, attribute and unlock names instead of raw internal IDs. Commits: `28071a3543f3e7bc7ac9fa1374da379fabbe3b65`, `15a41301fa9af0c2911bf187bb0100555e9b9c06`, `234986625f545d1db849de6929f5aa51c7871340`, `572adb9aba775a8f0fbdc5bafd65d6c20d727cd0`, `cfe11e2fadfc226a4ec38ce5d4a08c775ba7c33a`, `674b9d1489b6d9a916ecfb49e358cbdb0f415235`, `de15bf216b895c8d80135b278704c0b36e4960b0`, `0dbf48b25c5193ce499eec0ac8a58d967607d24a`, `3657a184dd4c2821a7c5dac2ec96e8111715efe1`, `d087242da9619af6a645116479f7d0303545ace8`, `bae865984e3e1086fb9e224d5044f7c8704b1f95`, `d9c86026657670b0ab0b62d7420a3834d9e6d9dc`, `c70d0d460d47540d1f010ca278c7cc9924e01e0a`, `cd31a0dfc6c307d6f01b9000d8b00fb39f500413`. Tests are authored but not run; Paper input, compass and multiplayer acceptance remain outstanding.

> **PX-02 farming progression correction — 2026-11-17:** The shared placed/formed-resource protection was also blocking the intended farming loop: mature crops planted by players were marked non-natural and rejected by both Farming skill and Farmer profession rewards. Corrected both reward paths to allow only supported fully mature farming crops through that provenance gate; placed/formed ore, wood, leaves and excavation resources remain excluded, and immature crops still earn nothing. Skill and profession paths now share one mature-crop classifier. Added policy tests for mature/immature crop eligibility, supported crop types, unsupported plants and marked-resource handling. Commits: `976c32fef9d420d94ec78087ab4a674b0448a3a5`, `f4c17f5ff95a6482aa3d413f1db3a04b06eb629f`, `565cacf35cb5cfda7ed4cf8bdecda1480fb68048`, `3c58a9dab0fa94bd330f033da6212a75142e3d16`, `d47dc282087ca3fda2cc3a105b2620394815c9e2`, `88b7046d3ff6e6e17f0386ccdb278d1d05474e27`, `fbdcfc5102eac36c282acd83b3d6abc68ccbd2da`, `ac044a55c6a92c5d0de48ddb3d56d3c37b2f8ef8`, `628c25c042d9f76a439bb27852aba3a2a4de6ce4`, `1d6bffc4a70b227fb287b093c275dac3479d90d3`, `2a8a6d6a3658d663b7a0852301e2b77bb0a6ea40`, `f9c6b85576dd90bda47459f18a92a1396de52ec8`, `6637a385e0c3dfa11d32c7e43e6448c112cf5b3b`. Tests/build and Paper event acceptance remain outstanding.

> **PX-02 profession progression usability continuation — 2026-11-17:** Character and Jobs & Professions screens now use player-facing profession names and describe the actual XP-earning activities supported by the current listeners and marketplace hook. Added a shared 13-profession label catalogue and regression tests that cover every default profession; unknown IDs are labelled as having no registered activity rather than implying unsupported gameplay. Commits: `3d72482363def6e05849c8715a32cba6605e96ce`, `ee0ed9199258632496f9347ed353d934387d22f2`, `a5648d2c6af95218c5da3b406b03ee84099ecc33`. Tests/build and Paper/Bedrock acceptance remain outstanding.

> **PX-02 skill progression usability continuation — 2026-11-17:** Skill detail screens now explain XP sources in player language rather than exposing internal event IDs. Added a shared label catalogue for every reward source used by the default skill definitions, with an explicit fallback for unknown IDs; tests derive their coverage from the live default skill catalogue so new default sources cannot silently appear without a readable explanation. Commits: `c7334015e2177e31c9f28af684901fec1a3a08bf`, `0333f9f59f8e41d9d56f4a540001a95a60aec979`, `35745ddbc330b8446336e70c7b9c0f1dea323487`, `7ead67a91baf000fcd408d6dd18e183462519e98`. Tests are authored but not run; no local build or Paper/Bedrock acceptance is claimed.

> **V1.6 diagnostics — 2026-11-17:** The MineKeep report's 94 warnings were traced to four intentionally disabled feature owners plus shutdown-time feature revalidation; routine INFO records were also expanded unnecessarily. V1 now classifies disabled owners as DISABLED, refreshes feature snapshots silently during shutdown, and omits routine INFO detail while retaining summary counts. The fix is present on `master` and this branch. Regression tests are authored but not run; the next JAR/MineKeep report is still required. GitHub Actions has not started a runner (empty job steps), so it provides no build/test result. [Diagnostic fix record](PLATINUMBRIDGE_V1_6_DIAGNOSTIC_REPORT_FIX_2026-11-17.md).

> **PX-07 announcement continuation — 2026-11-17:** Added a shared opt-in announcement gateway with LOW/NORMAL/HIGH/CRITICAL importance, per-category cooldowns and bounded deduplication. Connected boss and elite/champion defeats, configured rare mob drops, delayed unclaimed important mob drops, Blood Moon/Acid Rain, Event Director weather/supply events and thunderstorm transitions. CommunityModule exposes a global announcement gateway for future tournament/community event producers. Global broadcasts default off; rare/important material lists are empty until explicitly configured. Tests are authored but not run. Details: [PX-07 World Announcements](PLATINUMBRIDGE_PX07_WORLD_ANNOUNCEMENTS_2026-11-17.md).

> **PX-06 shop continuation — 2026-11-17:** Reviewed the uploaded `EconomyShopGUI (1).zip`: 1,580 priced rows across 11 categories, including 9 sell-only and 128 buy-only entries; the six root category menus contain 16 navigation tiles and are excluded from the product count. The native config has 101 explicit entries plus version-dependent generated vanilla products. Added independent buy/sell direction rules that safely normalise the legacy `-1` disabled sentinel, and a canonical spawner item factory so purchases and sales compare the same metadata. Updated Sell Items copy to make its preview-only, per-product transaction behaviour explicit. Generated plain vanilla entries now remain available alongside metadata-specific variants, and the same canonical spawner identity is used for purchase delivery, sale quotes and sale removal. Audit: [PX-06 Shop Catalogue Audit](PLATINUMBRIDGE_PX06_SHOP_CATALOGUE_AUDIT_2026-11-17.md). Focused tests are authored but not run; no legacy rows were imported and no prices changed. The audit flags 77 spawn eggs priced at 999,999,999 as manual-review entries (not explicit disabled flags), plus sell/buy-ratio and armour-slot price outliers; no balance assumptions were invented. Companion marketplace price parsing now rejects fractional/malformed/out-of-range values rather than silently truncating them; the marketplace remains disabled and unpriced by configuration.

> **Latest source continuation — 2026-11-17:** The v1.6 diagnostic report was traced to two report-quality defects: normal module shutdown was revalidated as a failure, and intentionally disabled owners were classified as blocked. Both are corrected on `master` and `feature/standalone-core`; reports now omit routine INFO detail while retaining its count. The V2 branch also adds PX-05 weapon mastery reward choices, persistent per-target combat anti-farm, projectile-on-hit XP, and rank/archetype-based mob equipment. The active feature register is now 91 IDs across 21 feature-owning modules. Focused tests are authored but have not been run; GitHub Actions currently fails before any job steps start, so local Termux verification remains required. No MineKeep/live-server changes, deployment, merge or release were made.

> **PX-01 progress — 2026-11-17:** The source audit is complete and recorded in [PX-01 Character Source Audit](PLATINUMBRIDGE_PX01_CHARACTER_SOURCE_AUDIT_2026-11-17.md). The first connected Character overview slice is source-implemented: the Character page now summarises profile level/XP, all configured skill and profession levels/XP, build points, specialisation, prestige and base-versus-bonus derived stats, with direct links to existing Skills, Professions and Profile pages. Commits: `624c9dea7c04070387651f7af3a292c3f767ccc6`, `43b2710081ad6823332c94f00ea8bc3cb75ff916`. The Character stat snapshot now exposes immutable per-stat source breakdowns (skill, build node and specialisation), and the Character screen displays those exact contributions. Focused regression tests cover the source map and immutability. Additional commits: `d280550542b92e6d31021dfd9bca35f1f5f1cb40`, `016ebcc1e1723efa2fd3ade4721d34f92d7287b1`, `79b6127c0573cc0ecf205aa5357f7a71df7c241c`, `0dbbd0aff94f3acd029316c37ff7257ffc5445c0`, `877e4ffb25d582ec024b2981f4e102b7df72d965`, `cd64f1011bdfeac292caebddfb330857cafec790`. The skill-to-stat link is now configurable through each skill's `attribute-bonuses-per-level` map. Existing shipped contribution rates are preserved, custom configured skills can contribute to supported attributes, invalid/unlinked/negative values fail validation, and the Character stat source map identifies each skill's contribution. The active Character Build module now consumes the configured skill catalogue. Existing bounded PvE damage/defence and Survival stamina consumers are confirmed; health, mining-speed and gathering-yield still need dedicated bounded consumers. Focused tests cover custom configuration and validation. Source-only; local build/test and Paper/Bedrock acceptance remain pending. PX-02 now extends the same tree to ten nodes across four routes, supports multi-parent prerequisites, validates missing/cyclic dependencies and exposes typed passive/ability entitlement IDs. Character menu lore explains all required parents, missing parents, costs and unlock entitlements. Declared active-ability entitlements are now enforced by the central AbilityService before execution and rechecked after pre-activation events; existing abilities without a declared tree entitlement retain their current rules. Passive IDs remain contracts pending registered passive consumers. The built-in trail-mark entitlement has no ability implementation yet. Respec remains confirmation-only and only resets build-owned choices; a confirmed empty respec is now a no-op that does not increment history. No unapproved fee or economy write was introduced. Tests are authored, not yet run.

> **Owner-approved next series — 2026-11-17:** The next major V2 workstream is [V2 Player Experience Upgrade](PLATINUMBRIDGE_V2_PLAYER_EXPERIENCE_WORKSTREAM_2026-11-17.md). It is organised into eight substantial sessions (reserve a ninth if Test Mode isolation requires it): source/Character audit; Character & Skills completion; shared menu consolidation; HUD/boss bars; weapon mastery and mob archetypes; shop/companion purchasing; curated announcements/integration; isolated Test Mode. Work in large coherent batches without mini-reports or stopping after each small task. Give one consolidated report at the end of each session. The Owner approved this roadmap and in-scope source series; no live MineKeep/production changes, merge, release or deployment are included. V1 remains frozen. Current status/roadmap is linked below.

> **Current project status — 2026-11-16:** Platinum Core V1 is closed and frozen; V2 is the active universal-platform programme. The Owner's local `clean test build` passed at source checkpoint `c7a3d679` (57 seconds). This confirms compilation, tests and JAR assembly at that checkpoint, not Paper runtime, Java/Bedrock acceptance or release readiness. The current V2 status, completed source slices and remaining roadmap are in the [Current Project Status and V2 Roadmap](PLATINUMBRIDGE_PROJECT_STATUS_AND_V2_ROADMAP_2026-11-16.md). Older dated notes below are historical unless explicitly refreshed.

> **Finalised V2 handover — 2026-11-16:** The agreed position and next-work sequence are now captured in [Finalised V2 Position and Next Work Checkpoint](PLATINUMBRIDGE_FINALIZED_V2_POSITION_AND_NEXT_WORK_2026-11-16.md). V2 is already in progress; V1 stays closed. Continue existing systems without duplication. Immediate next priority is V2-01/V2-03/V2-04 action-level authority, lifecycle, recovery and configuration-reload gaps, followed by V2-06/V2-07 player journeys and the connected RPG vertical. This is planning documentation; no Java source, build, test, CI, runtime, release or deployment is implied.

## V2-03 provider receipt lookup isolation — 2026-11-16

Added pure `ForgeReceiptVerifier` and `GuildBankReceiptVerifier` seams for the exact provider evidence used by staff receipt reconciliation. The service read-only evidence and confirmation paths now use the same fail-closed verifier. Focused tests inject supported/missing/unsupported/throwing provider responses and assert exact Forge debit/refund IDs plus Guild Bank sender, recipient, amount, fee, actor and request ID.

Source/test commits: `e6bc438d`, `d8b5bbd7`, `fd41199e`, `dc1898bf`, `4897f91d`, `b40722ce`, `a20fd54c`. Follow-up documentation commit: `faa040a5`; current roadmap update: `ef6d4436`.

These are test seams only. No provider transaction, refund, transfer, inventory change or replay was performed. Gradle tests/build have not been run. Inventory-side fault injection and end-to-end service transaction rollback remain open.

---

## Founding setup implementation — 2026-11-16

FND-01 and the initial FND-02 questionnaire slice are now source-implemented on `feature/standalone-core`. The owner can use one durable setup draft from server console or in-game; the same session and answers persist across restarts. The initial questionnaire captures audience, gameplay, feature direction, economy, world layout, Kingdom Hub, Test Mode, staff model, client priority, future collaboration and accessibility.

The FND-03 Safe Control Catalogue has also been source-implemented. `/platinum setup catalogue` provides paginated, category-filtered, read-only entries from the existing capability, module and feature registries. It does not reveal permission-node values, private player data, exception details or executable actions. Bedrock-facing command suggestions were added for the catalogue and wizard. Focused tests were added but have not been run locally.

The questionnaire answers are saved planning inputs shown in preview; they are not yet mapped into module or gameplay configuration proposals. Existing per-setting approval and the protected setup transaction remain separate. Console use requires the intended owner's UUID to be configured in `core.setup.owner-uuid`; first-join ownership is not used. Chat/commands are the dependable Bedrock/MineKeep interface baseline; forms and proxy capabilities remain unverified.

Source changes and focused tests have been committed, but no local Gradle build/test, Paper runtime, Bedrock device acceptance or MineKeep verification has been performed for this work. Next planned package: FND-04 Isolated Test Mode. The catalogue implementation is source-only and still requires local build/test and runtime acceptance.

---

## V2 source-to-roadmap reconciliation — 2026-11-16

V2 is already in active source development; this is not a greenfield start. Reconciled the current status document and detailed V2 phase plan against the active branch's source-development records.

Key corrections and confirmed existing work:
- V2-02D is source-complete at the documented module/feature scope: **90 stable feature IDs across 21 feature-owning modules; all 35 registered module entry points reviewed**. The V2-02D completion record is the count authority; older 85-ID summaries were stale.
- V2-03 already has typed identity/transaction/schema foundations, store-specific recovery design, Forge compensation and Guild Bank intent receipts; read-only receipt/recovery evidence exists. Staff reconciliation actions and fault-injection/restart acceptance remain open.
- V2-04 already has API 1.1/event/capability work and transactional config reload, but only the HUD refresh setting is registered as a service-owned live-reload participant; the wider action-route matrix and remaining reload owners remain open.
- V2-05A–F is source-authored. V2-07 includes spawn modes, guided owner setup, transaction-safe onboarding progress and player help directory; starter-kit receipts, information points, optional portal/server selector and reversible NPC hub templates remain.
- V2-08 P2-02/P2-03/P2-04 has stat-provider, configurable skill and configurable character-build foundations; gameplay consumers, class/build/prestige/XP overflow and balance remain. V2-09 P3-01 is cooldown/pipeline safety, not a complete ability/combat system.
- V2-10's active source already includes EquipmentMasteryModule/menu/configuration. Harden the existing per-item mastery and restart-safe anti-farm tracking; do not reimplement it.
- V2-12's active source already includes bounded tree-felling/connected-ore gathering, separate gates and Woodcutter/Forager entries. Harden anti-farm persistence/protection compatibility and complete resource/job loops; do not duplicate GatheringChainService.
- V2-16 already has lobbies/matchmaking, dedicated-instance lease/provider/routing/recovery source slices, objective/boss/reconnect/revival rules, multiple weekly/community challenges, race/Dungeon Delver and deterministic tournament-bracket rules. Tournament execution/registration/scheduling, target ranges, treasure/timed survival activities, challenge-editor UX and disposable Paper acceptance remain.
- V2-17 has Dragon/Wither stewardship and selected vanilla landmark discovery; player-facing boss contracts and wider raid/structure journeys remain.
- V2-19 P1–P15 includes party/guild roles/chat/storage/progression, factions/towns/nations, diplomacy, territory, tax/upkeep, war PvP/siege and durable treasury history. Richer siege/recapture, treasury governance, full social/player journeys and Paper integration acceptance remain.
- V2-23 remains read-only preflight/path resolution; no world executor is wired. V2-24 has identity/readiness and adapter-neutral contracts, but no concrete proxy/shared-state adapter or global transaction authority. V2-25 recovery inspection is read-only; V2-26 API 1.1/data-only content-pack foundations exist; V2-27 release declarations are not compatibility proof.

The detailed current queue is in [Current Project Status and V2 Roadmap](PLATINUMBRIDGE_PROJECT_STATUS_AND_V2_ROADMAP_2026-11-16.md) and [V2 Phases and Batches](PLATINUMBRIDGE_V2_PHASES_AND_BATCHES.md). The old immediate-sequence block has been replaced with a dependency-aware sequence based on already completed V2 slices. Historical batch reports remain preserved.

No Java source, build, test, CI, JAR publication, Paper runtime, merge, release, deployment or MineKeep/live-server operation was performed.

---

## Final two-test follow-up — 2026-11-16

The latest Termux run on `545490ea` passed 1,372 tests with 2 failures (9 skipped). The two remaining failures were both understood from the test output:
- MarketplaceLedger rejected the symlinked primary in its generic post-directory-creation preflight before reaching its existing validated-backup recovery branch. The preflight now checks the parent and auxiliary paths, then classifies the primary using no-follow checks and restores only from a validated backup.
- PropertyDataStore's backup-temporary symlink test still expected read-only load to fail, contradicting the preceding change that separates read-only load safety from write-temporary safety. The test now expects the valid primary to load, the save to fail closed, and the external symlink target to remain unchanged.

Commits: `d355b418`, `2b821e86`. Source-only; not yet verified by a local rerun. No build, tests, CI, JAR, Paper runtime, MineKeep/live-server operation, deployment, merge or release was performed.

---

## Persistence recovery path follow-up — 2026-11-16

The next XML review identified two further path-handling distinctions:
- PropertyDataStore can now replace a symlinked primary after loading a validated backup, without following the link or changing its external target.
- PlayerProfileStore and PropertyDataStore read paths no longer reject unrelated write-temporary symlinks during a read-only load. Their save paths continue to reject unsafe temporary paths before writing. This lets an existing valid primary remain readable while still blocking an unsafe save.

Commits: `4a79a56d`, `699fc6cf`. These remain source-only and unverified; no Gradle/test/CI/JAR/runtime/live-server/deployment/merge/release operation was performed.

---

## Termux test-failure follow-up — 2026-11-16

Latest user-provided XML was from the 49-failure run. The access-rule stack traces correspond to the previous test assertions; the current branch corrects those expectations in commit `4c731e10`.

Source-only corrections made after inspecting the XML:
- Tombstone item decoding accepts both legacy `type/amount` and newer `id/count` serialized ItemStack fields, while retaining strict positive-integer quantity validation.
- The permanent TombstoneDirectory test now supplies a real Bukkit-serialized item payload rather than arbitrary bytes.
- Added explicit MockBukkit test setup to Shop order/sale recovery, shop transaction recovery, equipment classification, Forge catalogue and marketplace catalogue tests that construct or inspect registry-backed Bukkit items.
- Atlas can now replace a symlinked primary only after a validated backup has been loaded. The move replaces the symlink entry itself; it does not follow or overwrite its external target.
- Spawn-village save now rejects a symlinked backup temporary path before creating or writing the primary.

Commits in this follow-up: `01c1c730`, `1c7c956e`, `e4c78ac8`, `ce83faad`, `8dcdc82f`, `04c345f6`, `9256e836`, `a5bf6118`, `2e92ed35`.

No Gradle build, tests, CI, JAR, Paper runtime, MineKeep/live-server operation, deployment, merge or release was performed. These changes are not yet verified; rerun the full local suite on the updated branch. Remaining XML failures not changed in this pass include PlayerProfileStore's symlinked backup-temporary preflight expectation and the PropertyDataStore recovery-path test; inspect those tests against their intended fail-closed behaviour before changing production safeguards.

---

## Local test run follow-up — 2026-11-15

Termux verified that `compileJava`, `compileTestJava`, and `jar` now complete. The full suite executed: **1,374 tests, 49 failed, 8 skipped**. The prior test-source syntax error is resolved.

The two `TombstoneAccessRulesTest` failures were incorrect test expectations, not a production policy defect: a timestamp far beyond the ten-minute owner window must grant public access, and the public-access test had incorrectly treated the public-window start as a new tombstone creation time. Corrected the assertions to preserve the actual rule: ten minutes from original creation, then public access indefinitely. Source commit: `4c731e10ee4571a1bc50c0e21b39eddc12642b43`.

Remaining failures still need root-cause details before safe changes. In particular, obtain full stack traces / XML causes for Tombstone item decoding and recovery, MarketplaceLedger and Shop transaction setup, Paper/MockBukkit registry initialization, and symlink recovery. No build or tests were run by this source-only pass.

---

## Tombstone repository test-source syntax correction — 2026-11-15

The latest Termux run exposed a literal escaped newline in three valid-item fixture calls in `TombstoneRepositoryTest`, preventing test compilation. Replaced the malformed sequences with normal Java call formatting; the fixtures still use Bukkit's real `ItemStack.serializeItemsAsBytes` output. Source commit: `a09fe4b2c2591560ddedbfe7a2cda29e7f5f6cde`.

No build or tests were run by this pass. Please rerun the local clean test build; test execution has not yet begun on the current branch head.

---

## Test harness and tombstone recovery follow-up — 2026-11-15

- Latest local user-run result before this pass: `1374 tests completed, 70 failed, 8 skipped`; production and test compilation succeeded. The preceding run had 73 failures.
- Aligned both Paper API test/compile dependencies to `26.1.2.build.72-stable`, the exact API build reported by MockBukkit 4.115.0. This addresses the confirmed API 74 vs API 72 mismatch.
- Corrected tombstone item-row validation to accept Bukkit's serialized `Material` enum representation as well as string material names; malformed rows still fail closed. Made the MockBukkit-managed test plugin non-final and made owner-protection deadline arithmetic overflow-safe.
- Changed MockBukkitExtension to shut down only servers it starts, preventing extension-managed test servers from leaking into later manually-managed MockBukkit tests. Applied the extension to population inventory/extraction tests and trade escrow tests that use Bukkit item registries without their own server setup.
- Corrected two test fixtures: companion stabling now simulates successful reattachment before stabling, rescue evidence is bound to the wolf catalogue family, and the permanent tombstone repository uses a valid serialized item payload rather than arbitrary bytes.
- Source/test commits in this pass: `534be832`, `c8b4de31`, `193e963d`, `ea78b1bc`, `8d033f38`, `7ffd8e38`, `7a473d47`, `141ca33d`, `e1732a70`, `9ce7097c`, `3eef1669`, `e4f0ff36`, `c1818251`, `3c59d49d`, `11419eba`, `7f9a6a72`.
- All changes are source/test/documentation only. No Gradle build, tests, CI, JAR, Paper runtime, MineKeep/live-server operation, deployment, merge or release was performed. The next local run is required to validate this pass.

---

## Tombstone item decoder input validation — 2026-11-15

- Hardened tombstone item-row decoding so missing, malformed, non-string-keyed, or non-positive item rows are rejected as a clear `IllegalArgumentException` before calling Bukkit's deserializer. This avoids leaking a null-pointer exception from malformed YAML into recovery handling.
- Existing serialized item validation and fail-closed behaviour remain intact.
- Source commit: `e235dcaebcf6927144c9f4b64d6456c9be6d4968`. No build or tests were run.

---

## Fail-closed configuration and trade defaults — 2026-11-15

- Corrected invalid-value fallbacks for optional Adventure, dungeon/arena, event-director/flood and trade-verification switches so malformed values resolve to disabled rather than enabling unfinished or unverified gameplay.
- Changed the shipped player-trading module and escrow-verification defaults to disabled, matching the release-verification gate. Existing installations are not rewritten; these are shipped defaults and in-memory validation fallbacks.
- Source commits: `eb568c22c3465439c5cc5586ddb35f1573e48b02` and `0b6c3eaafcd1775eccd3753e14734a624fc0a557`.
- No build, tests, CI, JAR, Paper runtime, MineKeep/live-server operation, deployment, merge or release was performed. The user must rerun the local clean test build to verify.

---

## Marketplace restore compile correction — 2026-11-15

- The next local Termux compile reduced the reported errors to one checked-exception mismatch in `MarketplaceLedger.restoreBackup`: `loadAndValidate(temporary)` can throw `InvalidConfigurationException`, while the restore method exposes `IOException` to its callers.
- The restore candidate is still copied and validated before any primary-file replacement. Invalid YAML is now wrapped as an `IOException` with its cause preserved, keeping the existing fail-closed recovery contract and public exception boundary.
- Source-only correction committed as `2a3adabf7fff7e95db7806b535a5327b37c42096`. No build, tests, CI, JAR, Paper runtime, MineKeep/live-server operation, deployment, merge or release was performed. Please rerun the local clean test build and share the next output.

---

## Compile repair — 2026-11-15

- Addressed all ten reported `compileJava` errors: disambiguated config reload participant identity (`participantId()`), corrected the SurvivalModule stamina-capacity context reference, restored the companion menu click route through the canonical catalogue, renamed the EventDirectorStore pattern variable, and added the TombstoneTransactionJournal loaded-state guard.
- Added/updated focused source tests for the reload-participant contract and journal pre-load guard. Source fixes only; no build/test/CI/JAR/runtime/live-server/deployment/merge/release performed by this pass. Please rerun the local clean test build and share any new output.
- Report: `docs/PLATINUMBRIDGE_COMPILE_REPAIR_2026-11-15.md`.

---

## V2-07B23 player help directory — 2026-11-15

- Added an immutable, read-only help-topic catalogue and `/platinum onboarding help` covering the main menu, progression, companions, Atlas, death recovery, feedback and optional quick start. Uses existing player-facing command aliases and explicitly notes feature availability may vary.
- Added source tests for stable topic IDs, command routes and lookup; tightened status argument handling. No profile, inventory, permission, economy, teleport or config state is changed.
- Tests authored but NOT EXECUTED. No build, compile, CI, JAR, Paper runtime, MineKeep/live-server operation, deployment, merge or release was performed. Starter-kit ledger, information points, portal/server selector and reversible NPC hub templates remain open.
- Report: `+reportPath+`.

---

## V2-08 P2-04 strict configuration validation follow-up — 2026-11-15

CharacterBuildCatalog now rejects misspelled definition keys, non-integer node costs, non-string prerequisites, wrong attributes-section types, unknown attributes, out-of-range/non-finite bonuses, missing prerequisites and prerequisite cycles. Added a focused malformed-config test class. The catalogue remains additive and preserves the shipped profile IDs/storage codes. Tests remain authored but unrun; no build, compile, CI, JAR or runtime work was performed.

---

## V2-07B22 onboarding rollback and V2-08 P2-04 configurable build catalogue — 2026-11-15

- Player-led onboarding changes now snapshot onboarding-only state before save and restore it if profile persistence fails, preventing a later autosave from committing a change reported as unsuccessful. Added source tests.
- Character builds now load a validated additive catalogue from core.progression.build. Existing six node IDs and three numeric specialisation codes are preserved; configured definitions can override shipped bonuses/prerequisites and add up to six additional nodes and three additional specialisations within current menu capacity. The menu renders sorted catalogue-driven node and specialisation choices. Added validation and service tests.
- Tests are authored but NOT EXECUTED. No build, compile, CI, JAR, Paper runtime, MineKeep/live-server operation, deployment, merge or release was performed. Character derived stats remain read-only; combat/survival/profession consumers are not enabled by this work.
- Reports: PLATINUMBRIDGE_V2_07B22_TRANSACTION_SAFE_ONBOARDING_2026-11-15.md and PLATINUMBRIDGE_V2_08_P2_04_CONFIGURABLE_CHARACTER_BUILD_CATALOGUE_2026-11-15.md.

---

## V2-04G command authorization and V2-06C UI ownership reconciliation — 2026-11-15

- Removed every direct Bukkit hasPermission(...) call from the central PlatinumCommand; the remaining performance, feedback-review suggestion and owner-tester checks now use named capability IDs. Added a capability mapping regression test and V2-04G report.
- Rechecked the current HUD/UI implementation against the older V2-06A audit. The duplicate transient-channel registries described in that audit are no longer present: HudModule action-bar/boss-bar methods delegate to UIService, which owns priority, expiry and owner cleanup for transient action bars, titles and boss bars. The audit was corrected; persistent scoreboards remain separately owned by HudModule.
- These are source-level findings and changes only. The full action-level authorization sweep, caller inventory, third-party scoreboard coexistence and GUI/client acceptance remain open. Tests were authored but not run. No build, compile, CI, JAR, Paper runtime, MineKeep/live-server operation, deployment, merge or release was performed.

---

## V2-04E2 service-owned configuration reload — 2026-11-15

Implemented the service-owned reload lifecycle on `feature/standalone-core`. Added `ConfigReloadParticipant` with prepare/apply/rollback/verify stages; `ConfigurationEngine` now requires exactly one owner for each SERVICE_RELOAD path, prepares all owners before swapping active config, verifies after apply, and rolls back attempted participants in reverse order before restoring the prior in-memory config on failure. HUD refresh interval is the first registered service-owned setting; the replacement task is scheduled before the prior task is released. Added contract/policy tests and the V2-04E2 report.

This is source-only. Tests are authored but NOT EXECUTED. No build, compile, CI, JAR, Paper runtime, MineKeep/live-server operation, deployment, merge or release was performed. Unknown and unowned settings remain restart-required/blocked; the protected setup reload path is unchanged.

---

## Command argument and marketplace completion pass — 2026-11-15

Continued the command argument audit. The skills handler now rejects excess tokens on its player-inspection path. Marketplace analytics and reconciliation require exact argument counts, and the `/platinum market` root now suggests supported player actions plus staff-only analytics/reconcile actions for senders with the marketplace-management capability.

This is targeted source hardening only; the full 43-root argument, console-use, permission and completion audit remains open. No runtime command acceptance was performed.

---
## Tombstone death-capture to claim/restart service path — 2026-11-15

Refactored the Bukkit death listener to delegate eligible drop capture to a package-private service method used by the event handler itself. Service tests call that same capture path with mutable death-drop lists, assert drops are cleared only after durable save, execute the real claim transaction into a MockBukkit player inventory, and construct a fresh service to verify the persisted receipt. A second case injects partial inventory insertion and proves the pending claim stays locked after restart without automatic replay.

This exercises the service-level death-drop capture path, not a synthetic PlayerDeathEvent or Paper world/chest behaviour. Actual Paper death-event ordering, marker placement, disconnect timing and third-party protection compatibility remain acceptance work. Tests are authored only and not executed.

---
## Tombstone command boundary hardening — 2026-11-15

Closed a concrete command-path issue found during the argument/tab-completion review: Tombstone ID suggestions previously called `getTombstoneService()` directly, which could throw when the optional service had not initialised. Suggestions now fail closed. `/grave` and `/tombstones` also reject excess arguments, require an exact UUID argument for `open`, and use the shared null-safe capability helper for staff review.

Only the Tombstone command surface was hardened in this increment. The repository-wide argument, console-use, permission and tab-completion audit remains open; no runtime command acceptance was performed.

---
## Tombstone service claim/restart harness — 2026-11-15

Added an injectable inventory-adder seam at the real TombstoneService claim boundary and service-level tests that execute durable intent, source removal, Bukkit inventory delivery and receipt persistence. The success case checks actual MockBukkit inventory contents and the persisted post-claim record after constructing a fresh service. The partial-delivery case inserts one stack, reports the other as leftover, then verifies the pending claim remains locked after restart, is absent from the public list, refuses another open and is never automatically replayed.

The production constructor still delegates directly to PlayerInventory.addItem; injection exists only to make uncertain insertion outcomes reproducible in tests. Tests are authored but NOT EXECUTED. This does not exercise the actual Paper death event, physical marker placement, disconnect timing or third-party protection plugins. Tombstone Recovery remains disabled pending build and disposable-Paper acceptance.

---
## Consolidated V1 development batches 1–3 — 2026-11-15

Completed the next three source-development batches on `feature/standalone-core`:

Commits for this pass: `3a7a811` (tombstone delivery seam), `622ffc4` (command and module lifecycle hardening), `7944efa` (three-batch audit documentation), `8117f52` (per-action moderation completion gating), and `346e108` (generated index refresh).

1. **Persistence and transaction reliability:** extracted tombstone inventory insertion behind a narrow, injectable delivery boundary. The service now passes cloned pending items through it and continues to lock uncertain deliveries. New tests cover complete insertion, partial leftovers, null/ambiguous results, defensive cloning, empty payloads and injected runtime failure. This improves failure-injection coverage but does not yet exercise the entire Bukkit death-to-claim-to-restart journey.
2. **Core system and command audit:** corrected moderation tab suggestions to reflect each action's actual capability; added player/waypoint-aware Atlas suggestions; moved the module-owned falling-log visual timer into `ModuleContext`; added tracked visual cleanup and a safe `untrack` lifecycle operation with regression coverage.
3. **Player journey and documentation:** reconciled all 43 descriptor command roots against startup bindings, all 38 individual permission nodes against the capability allowlist, and all declared dependency IDs in the 24 modules that override `dependencies()` against the 32 registered module IDs. Recorded scheduler-search findings and refreshed the generated project index.

Batch 3 static audit findings and limitations are documented in `docs/COMMAND_CAPABILITY_MATRIX.md`. The reconnect/restart source trace confirms profile join/quit save-load, economy snapshot/journal startup recovery, Shop and Marketplace login recovery, Trade login/periodic escrow recovery, and startup Tombstone loading with pending claims held for manual review. Menu dispatch remains 83/83 statically covered.

These are source changes and source inspections only. No tests/build/compile/JAR/Paper/MineKeep/deployment/release activity was performed. The full command argument and runtime permission matrix, complete dynamic player journey, third-party protection compatibility, synchronous storage-impact measurement and live acceptance remain open.

---

## Consolidated one-pass V1 source closeout — 2026-11-15

Development remained on `feature/standalone-core`; no merge from `master` was required. Source-only commits in this pass:
- `57ceb007e82d118a3a77a25c499cbfd238543fe7` — valid MockBukkit plugin harness and additional tombstone recovery cases.
- `b7eb81c6a44752653aadef5cace99332733b94d2` — exact torn-tail preservation assertion and refreshed source index.
- `3b1b47a6bbe451921b26d71ee3d496f8751c740a` — hard-link-safe tombstone temp writes and backup copies.
- `8aada8e4ecbcf44e8ad09378484b6fb059c11d35` — shared receipt validation for Shop, Marketplace Mailbox and Trade.
- `61bc72bd4c080fef48749a904707fbc6fb34e9ee` — distinguish complete, partial and conflicting marked deliveries.
- `daf8308064eecf9f602a697f79b3b39f8250ad36` — remove superseded marker checks.
- `2622d457625ad5c8b79e01b71405c27a5c3354b5` — reconcile all 83 menu pages and the progression/equipment source map.

Source work closed in this pass: tombstone storage/test-harness hardening; exact torn-tail regression coverage for the append-only economy journal; partial inventory delivery/receipt handling across Shop, Marketplace Mailbox and Trade; static menu dispatch reconciliation (83/83); progression/profile/equipment data-ownership trace; and project-index refresh.

Still open and not safe to claim complete from source-only work: full tombstone death/claim/restart harness with actual inventory-transfer failure injection; synchronous storage-impact measurement; third-party protection compatibility; exhaustive repository-wide scheduler/helper and module dependency scan; complete command argument/capability/console/tab-completion audit; remaining Community/Property/Marketplace/Shop/Trade transaction fault injection; and live reconnect/restart, Paper, Java/Bedrock and player-journey acceptance. Player Vitality, Tombstones, Trade, Vehicles and other gated features remain disabled pending separate acceptance.

Verification boundary: no Gradle/test execution, compilation, JAR, Paper runtime, MineKeep/live-server operation, deployment, merge or release was performed. The push for `57ceb007` automatically started two workflows; both failed before any job step because GitHub assigned no runner. Later commits carried the skip-workflow marker and created no additional Actions runs. All authored tests remain unexecuted.

---

## Player journey static source reconciliation — 2026-11-15

The current `PlatinumMenu.MenuPage` enum has 83 pages. A direct comparison of enum constants against the central `switch (holder.page)` found all 83 dispatched: 76 individual page cases plus the shared seven-category `handleCategoryClick` branch. The action matrix was updated with the four newer Adventure status pages (Bestiary, Exploration, Activities and Vehicle Racing), each intentionally read-only apart from its return route.

Progression/equipment source trace:
- Global cumulative XP and level are owned by `ProgressionService` and stored as the profile's progression fields.
- Per-skill XP/levels use long-valued profile statistics through `SkillProgressionService`.
- Character-build unlocks, specialisation, respec count and prestige markers use build-owned profile counters; respec restores only its own keys.
- Equipment mastery XP/level and bounded combat/mining/durability modifiers are stored on item persistent-data metadata; the service listens to the relevant block, melee, projectile, armour and durability events.
- The menu exposes the profile/progression, skills/detail, character build, equipment mastery and profession routes. Existing focused tests cover progression thresholds, skill curves, build points/respec/prestige, equipment categories and bounded bonuses, and profile-store serialization covers progression fields/statistics/counters.

This closes the static menu-route and data-ownership source review only. It does not prove every slot action, permission denial, GUI interaction, inventory mutation or Java/Bedrock rendering at runtime. Reconnect/restart acceptance, real player journeys and gated-feature compatibility remain unverified.

---

## Selected commerce transaction source review — 2026-11-15

Reviewed the existing Community, Property, Marketplace, Shop and Trade transaction/persistence paths alongside their focused test suites. Existing durable intent/settlement/receipt and atomic-store coverage is retained. The concrete cross-service issue found was partial Bukkit inventory insertion being treated inconsistently as a complete receipt in Marketplace Mailbox and Shop, with Trade having a cleanup path but no complete-stack verification. Shared `MarkedInventoryReceipt` now validates exact aggregate item identity and quantity, removes only genuinely partial fragments, and leaves conflicting or player-modified marked items pending for manual review. Removed superseded marker-existence helpers after the shared status inspection replaced them.

This remains a source review, not a runtime acceptance claim. The full repository-wide scheduler scan, all handler capability/argument checks, and live cross-plugin protection compatibility remain open. Tests are authored only and remain unexecuted.

---

## Receipt conflict handling — 2026-11-15

Refined the shared marked-delivery helper to distinguish `NONE`, `COMPLETE`, `PARTIAL` and `CONFLICT`. Shop, Marketplace Mailbox and Trade now retry only genuinely partial deliveries. A marker whose item type/metadata or aggregate quantity conflicts with the durable item snapshot is retained for manual review instead of being deleted or treated as a completed delivery. This avoids losing a player-modified marked item while also preventing partial insertion from being accepted as a full receipt.

Added a no-marker regression case and explicit outcome assertions. Tests remain authored only and unexecuted.

---

## Receipt-verified partial inventory delivery recovery — 2026-11-15

Added shared `MarkedInventoryReceipt` validation for Shop, Marketplace Mailbox and Player Trade. A receipt marker is now accepted as proof of delivery only when all marked inventory fragments together match the complete expected item stack. Partial insertions are removed before retry; if cleanup itself fails, the durable order/parcel/offer remains pending and the marker is rechecked on the next recovery pass rather than being mistaken for a completed delivery.

Added focused tests for complete, partial, split-stack, mismatched and excess-marker cases, plus receipt-scoped cleanup. Tests are authored only and remain unexecuted. No build, CI, JAR, Paper runtime, MineKeep/live-server operation, deployment, merge or release was performed.

---

## Tombstone temporary-file hard-link safety — 2026-11-15

Hardened the tombstone persistence helpers against an existing regular temporary path that is a hard link to an unrelated durable file. Forced snapshot writes now unlink an existing safe destination and recreate it with `CREATE_NEW` plus `NOFOLLOW_LINKS`; backup-copy writes follow the same unlink-and-create-new pattern. This avoids truncating another filename through a hard-link alias while retaining atomic promotion and forced-write behaviour.

Added helper-level regression coverage for both write and copy paths, plus a service-level save/restart test using a hard-linked `.yml.tmp` path. The unrelated file must remain byte-for-byte unchanged. Tests are authored only and remain unexecuted. No build, CI, JAR, Paper runtime, MineKeep/live-server operation, deployment, merge or release was performed.

---

## Consolidated source-only V1 checkpoint — 2026-11-15

Current branch head before this checkpoint: `57ceb007e82d118a3a77a25c499cbfd238543fe7` on `feature/standalone-core`.

- Corrected the TombstoneService load/save test harness to use a MockBukkit-managed lightweight Platinum plugin instance instead of directly constructing JavaPlugin.
- Added backup filename/embedded-identity mismatch preservation coverage and a restart assertion that interrupted claims remain in the recovery queue and never appear in public listings.
- Reviewed the existing EconomyJournal and EconomyJournalReconciliation regression suites. They already cover append/restart, idempotent replay, conflicting IDs, checksums, torn tails, balance continuity, atomic transfer/fee accounting, strict identity decoding and unsafe symlink paths. Tightened the torn-tail test to assert that recovery removes only the incomplete suffix and preserves the complete journal prefix byte-for-byte.
- Refreshed the generated Markdown/JSON project index from the current repository path inventory; the prior index was behind the source tree.

The push for commit `57ceb007` automatically started the build and project-index workflows because their push triggers include `src/**` and `docs/**`. Both completed as failures before any job step ran: GitHub assigned no runner (`runner_name` was empty and each job had an empty step list). No Gradle command, test executor, index script, packaging, or server acceptance step ran. Future source commits in this pass use the GitHub skip-workflow marker to preserve the no-CI boundary.

Still not claimed complete: real Bukkit inventory-transfer failure injection at the service boundary; synchronous storage-impact measurement; third-party protection compatibility; exhaustive service/helper scheduler scan; complete command argument/capability audit; and live menu, progression/equipment, reconnect/restart and Java/Bedrock acceptance. Economy journal history remains append-only. All gated features remain disabled pending their separate acceptance gates.

No build/test execution, JAR, live-server change, deployment, merge or release was performed by this pass.

---

## Tombstone service test-harness correction — 2026-11-15

Replaced direct construction of the JavaPlugin entry point in `TombstoneServiceLoadSaveTest` with a MockBukkit-managed lightweight plugin subclass. The test harness now uses a valid plugin lifecycle without starting Platinum's full application bootstrap. Added service-level coverage that rejects a backup whose embedded tombstone identity does not match its filename, preserves both files for manual review, and confirms an interrupted pending claim remains in the recovery queue and is never exposed in the public tombstone listing after restart.

Tests are authored only and remain unexecuted. No build, CI, JAR, Paper runtime, MineKeep/live-server operation, deployment, merge or release was performed.

---

## Tombstone service load/save test coverage — 2026-11-15

Added `TombstoneServiceLoadSaveTest` covering the service-level startup load and durable save path: empty-directory load, verified primary load, damaged-primary/valid-backup load with both files preserved, both-invalid skip with files preserved, temp/corrupt-archive ignoring, filename-identity rejection, and a save→restart round trip asserting claim-pending state, pending actor and item-stack count. A package-private constructor seam `TombstoneService(Platinum, Path)` was added so tests substitute a temporary storage directory without touching the plugin data folder; production behaviour is unchanged.

Source/test commit: pending. Tests are authored only; execution remains deferred (JAVA_HOME unavailable in this environment). The tombstone feature gate remains disabled.

---

## Owner-approved source-only continuation — 2026-11-15

The Owner has authorised one consolidated V1 source-development pass without mini-reports. Builds, test execution, JAR production, disposable-server acceptance, MineKeep/live-server changes, deployment, merge and release remain deferred. Tests may be authored and reviewed but must be reported as unexecuted.

Latest source checkpoint: `72de625d291e518d5204f96e8a5548bb8bc82267` on `feature/standalone-core`. The native economy provider's full transaction, transfer, receipt and recovery methods are retained alongside the latest storage hardening. Tombstone/economy snapshots now reject malformed UTF-8; known economy storage-path aliases are rejected before writes. Survival food-event ordering, QoL listener lifecycle, and Feedback Centre bounded no-follow storage have also been hardened. Focused regression tests have been authored only; no build or test execution has been performed.

Continue source-only through the remaining player progression/reward, command/menu, persistence and module-readiness work. Keep Player Vitality and Tombstone Recovery disabled until their later acceptance gates pass. The economy journal remains append-only; do not compact or rewrite existing history.

---

## Category-menu feature-gate alignment — 2026-11-15

Aligned category-menu icon visibility with the same readiness requirements enforced by click handlers: Tombstone Recovery is hidden when the death-recovery/tombstone feature gate is off; Kingdom Hub now requires both its module and `core.spawn-village.enabled`; and Player Marketplace now requires both marketplace and economy modules before showing an active icon. Existing click-time checks remain in place for configuration changes while a menu is open.

Source commit: `7ad1ee0494ee838fcd08c9909ffec7887f092e08`. Existing pure availability tests already cover the Kingdom Hub module/config pair and marketplace/economy dependency; tests remain unexecuted.

---

## Tombstone committed-receipt boundary fix — 2026-11-15

Separated the durable final claim receipt from post-commit marker cleanup and player messaging. Previously, a marker-cleanup exception after the final receipt had already been saved could enter the same catch path as a persistence failure and incorrectly restore an in-memory pending claim. The claim is now treated as committed once its final record save succeeds; marker cleanup failures are logged separately and cannot reclassify the completed transfer as pending. Interrupted/ambiguous transfers remain manual-review only.

Source commit: `7f8a1fafa0b249ef088aa64dbcb8a5d16cff0c04`. This is source-reviewed but untested; a focused injectable failure test and full service/Paper acceptance remain outstanding. No live tombstone/player data was changed.

---

## Tombstone persistence alias-safety fix — 2026-11-15

The tombstone bounded copy helper now rejects source/destination aliases before opening the destination with truncation. It checks normalized path identity and existing filesystem identity, including hard links. This closes a destructive edge case where copying a record onto itself (or a hard-link alias) could truncate the source before copying. Added regression tests proving both the original path and hard-link alias remain byte-for-byte unchanged.

Source commit: `b0c0317cac32e106680e746583cc275381cbce44`; test commit: `439d8a8827edce1c5fb6eb5eec38c8fc025960bd`. Tests authored only; execution pending. No live tombstone data was touched.

---

## Tombstone recovery validation follow-up — 2026-11-15

Expanded `TombstoneRecordRecoveryTest` with explicit rejection cases for more than 45 source items, malformed pending-actor UUIDs, pending payloads over the 45-item limit, orphaned pending actor/payload fields when no claim is active, and unsupported schema versions. These complement the existing restart-decoding, interrupted-claim preservation, filename-identity, malformed-YAML and bounded-read coverage.

Source/test commit: `e678a0351ce57133213230d17d3afc0a6cfc4a82`. Tests are authored, not executed. The tombstone feature gate remains disabled; interrupted claims remain manual-review only and are never replayed automatically.

The current economy journal remains append-only. The checkpoint/compaction document is a safety design, not permission to rewrite live journal data. Build/test evidence remains UNVERIFIED until a real Java 25 Gradle workflow run completes. No JAR install, MineKeep/live-server change, deployment, merge, release or player-data migration is authorised.

---

> **Verification status — 2026-11-15:** The latest observed Platinum Core V1 workflow attempt (run [43693040904](https://github.com/platinumsoundz/platinumbridge/actions/runs/43693040904), commit `b3abebfc4e5450d78787611e51e9abe3e4bdb1f9`) failed before any job steps started: GitHub reported no assigned runner name and the job contained no steps. This is an infrastructure/runner-start failure, not evidence of a source compilation or test failure. The later persistence-hardening commits use `[skip ci]`; they have not been compiled or tested in CI yet. Do not mark them verified until a real build/test run succeeds.

> **Moderation recovery candidate hardening — 2026-11-15:** ModerationStore now stages, forces and parses the backup restore candidate before archiving an existing damaged primary. This prevents the primary from being moved aside before a usable replacement is ready; the validated backup remains unchanged. Regression coverage asserts byte-for-byte equality between the restored primary and backup. Commits: source `16db1ca53d604170a48ec1e147c843944a296c79`; test `1aba040c25b047deda367a8db626ded8169cdcc7`. Tests authored; not executed.

> **Dungeon return-point recovery candidate hardening — 2026-11-15:** DungeonInstanceReturnStore now copies the validated backup into its restore temp, forces and decodes that candidate, and only then archives an existing damaged primary and atomically promotes the candidate. The verified backup is never touched. Added byte-for-byte assertions for the restored primary and retained backup. Commits: source `7c0d5bb206370eaf0ca89b1a700ad60dde2a7f24`; test `7a5a2187aba0c17390a2b6dd6fd47989a525e96e`. Tests authored; not executed.

> **Marketplace and Community recovery candidate hardening — 2026-11-15:** MarketplaceLedger and CommunityStore now stage backup restores into dedicated temporary files, force them to disk, parse and validate the staged copy, and only then archive an existing damaged primary and atomically promote the candidate. The known-good backup is left untouched. Added regression assertions that restored primaries match the validated backup byte-for-byte and that the backup itself remains unchanged. Marketplace commits: source `f8daf072d762a03bbbbd9e6119f053c706b7e7e3`, test `f7ba2796028b459ba43b6cd0dd5a0bde4b5e59e7`. Community commits: source `8f51ac06ff04c26b778f1005e757d361edf22d88`, test `e7afb2e8afd8725884c1eefa77bf600a8c2dcbf4`. Tests authored; execution pending.

> **Dungeon corrupt-primary save recovery guard — 2026-11-15:** DungeonRunStore and DungeonInstanceLeaseStore now also refuse to replace a corrupt primary from an uninitialised in-memory snapshot, even when a valid backup exists. The backup must first be loaded and validated; only then can a subsequent save archive the corrupt primary and write recovered state. Added tests proving both original primary and backup remain unchanged when save is attempted before load. Commits: run store `80d7e8f7858971639be241b76db4b6cf8ffd6d11`, lease store `38b6d5270e8f0ac82d874e26ca4e3a9caefc4f79`; tests `ed2396e35430e325e4676a41de0c8fdaf292a11c`, `0d42fabd551087cad356dacf4805070f2e5fee4d`. Tests not run.

> **Dungeon return-point backup-only save guard — 2026-11-15:** DungeonInstanceReturnStore now refuses to save when its primary is missing but a backup exists; callers must load first, which validates and repairs the primary from the backup. Temp snapshots are written through a forced NOFOLLOW_LINKS FileChannel and paths are rechecked after directory creation. Added regression coverage for refusal, recovery repair and subsequent save. Commits: source `1923b46fde657e681ec28a30a084d39daad99c8d`; test `af55c0e3c82f44768916c399bdd2f8cdf4961969`. Tests not run.

> **Dungeon instance backup-only save guard — 2026-11-15:** DungeonInstanceLeaseStore now tracks validated backup recovery and refuses to save if the primary is missing while a backup exists until load() has recovered it. Snapshot writes now use a forced NOFOLLOW_LINKS FileChannel and paths are rechecked after directory creation. Added regression coverage for backup-only refusal, successful recovery, orphaned-state preservation and backup retention. Commits: source `7cae07c44ee9e4ae7acb049e6a4d1a238359473f`; test `dedcdecfa12738b7727cf9456c04177ce8d97d46`. Tests not run.

> **Dungeon run backup-only save guard — 2026-11-15:** DungeonRunStore now records when load() actually recovered a validated backup and refuses to save if the primary is missing but a backup exists until that recovery has occurred. Temp snapshots are now written through a forced NOFOLLOW_LINKS FileChannel, and paths are rechecked after directory creation. Added a regression test for backup-only save refusal followed by successful validated recovery and save. Commits: source `43b1f4a3ae9a4d1352c214e200d237b8a1ea7cf4`; test `2363a95194e9e08ffdc95890979fb23c09b430dd`. Tests not run.

> **Atomic config no-follow write hardening — 2026-11-15:** AtomicConfigStore now serializes config bytes directly into the temporary file through a FileChannel opened with NOFOLLOW_LINKS, forces the data, and strictly parses the candidate before atomic replacement. The shared force helper also refuses symlink following. Commits: `11a219eaafb9cd6703e87569c24137b4d0f6ae13`. Tests not run.

> **Property backup-only save protection — 2026-11-15:** PropertyDataStore now validates the recovery backup immediately before committing, writes and validates the new primary temp before archiving damaged primary data, and refuses a save when the primary is missing but a backup exists until load() has validated recovery. Added a regression test proving backup-only property data cannot be overwritten by an uninitialised store. Commits: source `a5240b521cf76a6347795ee4ce46241209c937f4`; test `1032c156824036db8d1b8b71be31aad2b615f63c`. Tests not run.

> **Persistence validation follow-ups — 2026-11-15:** PopulationNpcRepository now refuses to archive directories or special filesystem objects as corrupt identity files; only a regular file or symlink can be atomically preserved, and a semantically valid backup is mandatory. ShopSaleLedger now rejects fractional slot/quantity values in both schema and runtime reads, in addition to duplicate slots, and exposes its validator to the shared persistence layer. Added tests for fractional/duplicate sale rows. Commits: identity guard `75977345f2d19f018de5d22f8cd4f677b6303a91`; shop validator access `caa8b896f8e9573d03bb424949a41291d2cb10d3`, `d845d8ea84cd3bb3a155ce6add5113e44578e947`; integer validation `c1e08de2dce3f25423c519ff0b1f60b8966d909f`, `dd41c7c95fdd315c8ca8feb05aa07a86b945152c`; tests `0c597fb1dc65844713193b18218daea6bef567e7`, `ad20f1b87d8debb3dc9c350ce6601dfdc28ad8b6`. Tests not run.

> **Atomic config backup rotation — 2026-11-15:** AtomicConfigStore now copies the current valid config to .bak.tmp, forces and strictly validates the candidate, then atomically promotes it to .bak. It rechecks all paths after parent creation and always cleans both temp files. Added coverage for backup-temp symlink rejection and cleanup. Commits: source `5202a4e2e3cd568a9fe85e643e07ef4eeffc9e7d`; test `b89aac3c5b665e69daabf7d5af00603fb6d650d3`. Tests not run.

> **Population persistence validation follow-up — 2026-11-15:** Tightened the unsafe-primary recovery path across identity, life-state, inventory and behaviour repositories: a symbolic-link/non-regular primary is now archived only when the backup is both safe and semantically valid. PopulationSchedule now has value equality so a reloaded schedule can be compared correctly with the in-memory schedule during behaviour snapshot validation. Added a schedule equality regression test. Commits: identity/life/inventory/behaviour guards `66ecb3c657afcf0bd36c858fadb190b05e582656`, `af0702bb4ea2fc8a352068e143c35bc4088d62e4`, `bcafd21c283d6591fcf2da4db4fc2bfb66b50c38`, `5d33f152da603864cca4111b2880bb73ed0c0b26`; schedule equality `8f81a73a4e4fc214da8988992ff1d023d4884fb5`; test `d20336845a9058aa26159ec4768220e10f1c3452`. Tests not run.

> **NPC behaviour persistence — 2026-11-15:** PopulationBehaviourRepository now forces and semantically validates temporary schedule/patrol snapshots, rotates backups through a forced/validated .bak.tmp with atomic promotion, archives damaged primaries before recovery writes, revalidates recovery backups before save, and refuses backup-only saves before load. Added tests for exact damaged archive preservation and backup-only save refusal. Commits: source `d6e7e2784a0ddc3ba8682b50d68cfb0705b756ec`; tests `ee246b56e0d9914fa530be0947d0beefca1f282d`. Tests not run.

> **NPC inventory persistence — 2026-11-15:** PopulationNpcInventoryRepository now forces and validates inventory temp snapshots, rotates backups through a forced/validated .bak.tmp using atomic promotion, archives damaged primaries before recovered writes, revalidates recovery backups immediately before save, and refuses backup-only saves before loadAll. Added regression tests for exact damaged archive preservation and backup-only save refusal. Commits: source `7d7f284dbd716ce7a134fe948017e0f68c1a1424`; tests `57a6306c73219af5a8150f5fe954f9b9ad0654da`. Tests not run.

> **NPC life-state persistence — 2026-11-15:** PopulationNpcLifeRepository now forces and validates temp snapshots, rotates backups through a forced/validated .bak.tmp using atomic promotion, and archives damaged primaries before writing recovered state. It tracks validated backup recovery and refuses backup-only saves before loadAll. Added tests for exact damaged archive preservation and backup-only save refusal. Commits: source `0e2c5d62f4ac226d9605694de005c1cc0ddff6da`; tests `df68782b35354ae1b4822f70a547d4baf99c48a6`, `fcbef1189e5d391d6a134614a492e98631ddc33e`. Tests not run.

> **Living Population identity persistence — 2026-11-15:** NPC identity saves now force and semantically validate the primary temp, rotate backups through a forced/validated .bak.tmp with atomic promotion, and preserve damaged regular primaries in unique atomic archives before recovery writes. Recovery-loaded backups are revalidated immediately before save and are never overwritten by the damaged primary. A missing primary with an existing backup now requires a successful recovery load before save. Added regression tests for damaged-primary archival and backup-only overwrite prevention. Commits: source `9c412cc1f670c0a8279746c2bd5b705c88fa753c`, follow-up `707ed1a1cdca609e03f449a7abfc289dfbb70c72`; tests `9cd58a68d78139dbcef764c9aef3d2bda517c0d1`. Tests not run.

> **Atlas backup-only save guard — 2026-11-15:** AtlasYamlPersistence now refuses a save when the primary is missing but a backup exists and the store has not first loaded/validated that recovery copy. This prevents a newly constructed store that skipped `load()` from replacing recoverable history with an empty or partial snapshot. Added a waypoint-store regression test proving the backup remains byte-for-byte unchanged and no new primary is written. Commits: guard `3dedfbe7a72da4bf16ea75f75ab256d0b2a43a75`; test `31805d54edc2ff93d0126bf8ef80f77a7ad36d65`. Tests not run.

> **Atlas semantic persistence recovery — 2026-11-15:** AtlasYamlPersistence now accepts domain validators and uses them for primary, backup, temp candidate and backup rotation checks. AtlasWaypointStore and DiscoveryStore parse/validate records before accepting a primary or fallback backup; malformed waypoint coordinates, invalid discovery identities, duplicate keys, unexpected structures and record-limit violations now trigger validated-backup recovery or fail closed. Saves validate their domain snapshots before replacing durable files. Added integration tests for semantically invalid waypoint/discovery primaries, backup recovery and exact corrupt archive preservation. Commits: persistence `20f8167f48fd8962289af896e27fee93a31965a5`, waypoint `345237bfdb48f529197c380d2ef1634c90618ba2`/`f758251fc122391d00b0ae2fcb2a811522658bc4`, discovery `702dd744bc5f6e64981b3dc65d0500fb51a4bf16`/`ec10af50c3cd3a4425db7e1e0e860ffd06039b60`, tests `5050889a5d2824e1cc6ba738c63cd96a0c6c6e27`/`57360b4c59f84dda7518b262b96ffd6ed3aac847`. Tests not run.

> **Shop ledger semantic-recovery regression coverage — 2026-11-15:** Added end-to-end tests that replace purchase and sale primaries with syntactically valid but schema-invalid YAML after a newer state had been committed. Both ledgers now demonstrably recover the last semantically valid backup, permit a subsequent valid transition, and archive the exact damaged bytes. Commits: sale validation/root checks `9474af54f36ab688ce894c4d2cd371fd17a5e4a1`, `c248edbe033c72bee1fa11f1e880aba279b4d41c`, `6968d912ab14d559a0ebbd8437488eae0f0fe260`, `bf3237e4aed22697d2ef9c7460b627c331fe23e3`; purchase root check `b606a1edc024cef1cf7c386e0678c4b7bffadfe4`; tests `45bcdee149b219fd6f02371a5a33cebd9752ccc5`. Tests not run.

> **Shop transaction ledger semantic recovery — 2026-11-15:** ShopLedgerPersistence now accepts a schema validator and uses it for primary, backup, replacement and backup-candidate reads. A YAML-valid but semantically invalid primary can now recover from a semantically valid backup; invalid backup data fails closed. Saves force and validate temp files, atomically rotate validated backups, archive damaged primaries by atomic move, revalidate recovery backups immediately before commit, and recheck paths after directory creation. Shop order/sale validators are now used by the persistence layer. Shop sale validation additionally rejects blank transaction IDs, non-positive or over-precision amounts, duplicate/out-of-range inventory slots, and unexpected root fields. Tests cover semantic recovery, invalid replacement preservation, invalid backup rejection and exact corrupt archive bytes. Commits: persistence `36b6ad2332db13d0799121974c1062904450501f`, order validator `942a19e53c4d9490623247c8a653f5cb5774ebeb`, sale validation `9474af54f36ab688ce894c4d2cd371fd17a5e4a1`/`c248edbe033c72bee1fa11f1e880aba279b4d41c`/`6968d912ab14d559a0ebbd8437488eae0f0fe260`, order root validation `b606a1edc024cef1cf7c386e0678c4b7bffadfe4`, sale root validation `bf3237e4aed22697d2ef9c7460b627c331fe23e3`, tests `b3646008c4a8782931c631b260dbcfb13ed2c402`/`f3e30b79e14b6726270573f62e5af164e762b4f6`. Tests not run.

> **Atlas discovery structure validation — 2026-11-15:** DiscoveryStore now rejects non-section entries instead of silently skipping them. Previously a malformed scalar record could be omitted from the loaded history and disappear on the next save. Added a regression test confirming the invalid source remains unchanged. Commits: source `c63f86fb620c90fdd332b26958efc125a6f2a382`; test `61b9bfb4a75399e363f459b8e4f8320b59749039`. Tests not run.

> **Atlas waypoint overflow protection — 2026-11-15:** AtlasWaypointStore now rejects a waypoint file containing more than 100,000 records instead of silently loading the first 100,000 and later overwriting the source with a truncated subset. Added a regression test with 100,001 entries; it verifies the original file remains byte-for-byte unchanged and no partial records are exposed. Commits: source `f64c59d6e1a40dea04fabccc2a4da8ea386ae99c`; test `40e464f6e07b4474d3eb6f02bcbde1e8924dbd59`. Tests not run.

> **Marketplace ledger recovery hardening — 2026-11-15:** Marketplace startup now rechecks every storage path after creating the parent directory. When a validated backup is used to recover a corrupt regular primary, the damaged primary is preserved with an atomic move to a unique archive instead of a potentially partial copy; the verified backup remains untouched. Existing recovery tests already assert byte-for-byte archive preservation. Source commit `e1e04c3219102f8bcacdbee172ec77a79d5a6792`. Tests not run.

> **Community store backup rotation — 2026-11-15:** `CommunityStore.rotateBackup` now copies to a dedicated backup temp, forces it to disk, validates the YAML, and atomically promotes it to `.bak`; the temp is always cleaned up. It rechecks the parent after directory creation and no longer directly overwrites the backup with an unverified copy. Added a regression test confirming the current primary becomes the verified backup and no temp remains. Commits: source `d01c93c238d8bdace271ecef477957f2a702baeb`; test `7746ba0fed75306728e9602b761f7d40a0455df2`. Tests not run.

> **Tombstone record-cap accounting — 2026-11-15:** Tombstone creation now counts distinct record IDs across both primary and backup files. A backup-only tombstone (for example, after primary loss) therefore still consumes one of the 2,000 record slots, and a primary plus its backup count as one record. Added focused regression tests for primary/backup deduplication, backup-only records, and ignored temp/corrupt archives. Commits: implementation `fa3573425c10d646fa5599aa5fb7af242b775142`, helper `f9da3c77d0648bfdc2c5ade6284a4c0882fb4e0c`, tests `e21e4cada4f0a7a56c47331f2b926fbbea61bd7b`. Tests not run.

> **Configuration backup source-race check — 2026-11-15:** The raw-file backup path now reads with NOFOLLOW_LINKS and compares file type, size, modification time and (when available) file identity before and after reading. It refuses to create a backup if the source changed during capture. Source commit `16af6acb7c22c41b650203f3a2a3ad09c8ca97ad`. Tests not run.

> **No-follow force-channel hardening — 2026-11-15:** Added NOFOLLOW_LINKS to durability/force FileChannel opens across NativeEconomyProvider, PlayerProfileStore, ModerationStore, RewardTransactionLedger, SpawnVillageBlueprintStorage, DungeonRunStore, DungeonInstanceLeaseStore, DungeonInstanceReturnStore and EventDirectorStore. This complements the no-follow temporary writes, preventing a replaced temp path from being followed during the force step. Commits: Economy `f92ec45a5ce03822e64e5e7430754cb8170a1d1c`; Profile `a60865552ac7c5dd50133287963264f83bb0df72`; Moderation `cfd69f0563313b5dd58d744ac24db7a40414c606`; Reward ledger `843f6a57619c99ae82fa1602bb7fcae0f41b36c6`; Spawn Village `e88484369807aab8c24c16e814089a8d1a8cc58b`; Dungeon run `4dc98e01ab1dd80fc4f68952d1207b8512e65af7`; Dungeon lease `d0bf1e153e08db864190c21c1d91229dce26d5b1`; Dungeon return `65eeeb51c3dfc376237c5d97d5885dd2df5fdcb5`; Event Director `5fd6dffee0b5b33c828c9309a34be293073ae462`. No tests run.

> **No-follow temp-write hardening — 2026-11-15:** Added `NOFOLLOW_LINKS` to the final temporary-file write channels for NativeEconomyProvider, PlayerProfileStore, PropertyDataStore, CommunityStore and SpawnVillageBlueprintStorage. TombstoneService now serializes to bounded bytes and writes through a no-follow FileChannel, forces once, validates by read-back, and rejects oversized serialization before creating the temp. Commits: Spawn Village `5a0953802c0b361d629e8585f604d5d6aff1f0dc`; Economy `29adc6b38e7f8bdbfa9b683127f3940325ea214e`; Profile `2081a128f38f24dc905138596a8d8d03bbd16f54`; Property `01b48d2bd1da465737324ba57a7cc5a78f74fd62`; Community `2cc3121cd8d7cbdd06b68fc6a55986c7a24a69e1`; Tombstone `d8451c7567a04a3cb902f6fc1a742d11ab969a59`, `64ba22dcd9a2d5d893c1d3ae7eae09ee3b4ed2cf`, `c3cc1522c85200ba8a3551f0c0489bb53b1ebcce`. No tests run.

> **Economy journal path hardening — 2026-11-15:** EconomyJournal now rechecks path safety after parent directory creation and opens append/truncate channels with NOFOLLOW_LINKS. Added tests rejecting a symlinked parent and symlinked journal file without creating or modifying external files. Commits: source `acf4fad62f0fb0a2149032e877c39df430acd3f7`; tests `cfb5e408cc6a464742dcc7589e1148148ce1d096`. Tests not executed.

> **Spawn Village backup-temp path test — 2026-11-15:** Added coverage proving that a symlinked blueprint backup-temp path is rejected before a new primary file is created and without modifying the external target. Test commit `865fa50a336611555ff32ffe5d99f05d479c3ef8`. Not executed.

> **Economy startup path-preflight test — 2026-11-15:** Added a regression proving that an unsafe symlinked backup-temp path is rejected before startup recovery archives or replaces a corrupt primary; the primary and external symlink target remain byte-for-byte unchanged. Test commit `26eb573b4503e1a80c954d35467e9b29985da7ea`. Not executed.

> **Spawn Village path test expansion — 2026-11-15:** Added coverage proving a regular file used as a parent component is rejected before the blueprint storage directory can be created. Test commit `e204bab7ddb11452b702077f7e57a7a3a175d668`. Not executed.

> **Tombstone path test expansion — 2026-11-15:** Added a regression proving that a regular file used as a parent component is rejected as a non-directory ancestor before any child path can be created. Test commit `fd41416b7ce895396d77836db31e84c51e804845`. Not executed.

> **Event Director archive path guard — 2026-11-15:** Corrupt-primary archival now only moves an existing regular file or symbolic link; it refuses directories and other non-regular objects, while still moving a symlink itself without following its target. Source commit `454e7f6ba6f6c0a74451658642f963820817e5ab`. No new test added.

> **Economy journal legacy opening balance coverage — 2026-11-15:** Added a regression test confirming that the first journal entry for an account may begin from a non-zero balance already captured in a pre-journal snapshot; continuity is enforced from subsequent entries. This preserves upgrade compatibility while still detecting gaps. Test commit `97fbaffade6e5783244d264124ef531b64f8968e`. Not executed.

> **Economy recovery fail-closed tests — 2026-11-15:** Added integration coverage proving that a corrupt primary remains byte-for-byte untouched when no verified backup exists, and that both primary and backup remain untouched when both are invalid; no corrupt archive is created in either case. Commits: `0ca1c54a3c6c5f1860e87659bb84c882ba63fb6f`, `f8ef92982cb56bdf5ed675a145ec77525e5e0ee5`. Tests authored only; not executed.

> **Profile candidate validation — 2026-11-15:** PlayerProfileStore now parses and validates the newly written temp profile against the expected player UUID before any primary replacement, for both normal saves and imports. Invalid candidates are rejected while the previous primary/backup remain intact. Source commit `8f20532dbd84e88d079280e9fcb7a89fa4622fd7`. No new test added.

> **Tombstone candidate validation — 2026-11-15:** Newly serialized tombstone records are now forced and read back through the full decoder, including item serialization, schema, and filename/ID checks, before backup rotation or primary replacement. Invalid candidates are deleted and rejected. Source commit `0eba75696633dc4eba82969c120a90ad20bcf1dc`. No new test added; runtime/build verification pending.

> **Event Director recovery preservation — 2026-11-15:** When EventDirectorStore loads a validated backup after primary corruption, its next save now atomically archives the damaged regular primary before promoting the recovered state. The validated backup is not overwritten by the corrupt file. Added an archive assertion to the existing invalid-primary recovery test. Commits: source `87a37422bff54b04abc71c079b498d2db3e91f64`; test `05611599c69aaff6cd8025e14447e0a23236a176`. Tests not executed.

> **Tombstone archive accounting — 2026-11-15:** Corrupt-primary archives are now included in tombstone aggregate byte and file-count accounting, preventing repeated recovery archives from bypassing the storage ceiling. The per-record count allowance was adjusted to account for primary, backup, temp, backup-temp and archived copies. Source commit `b3089c77aac1b952f5a564d6bf67eb99c2db516e`. No new test added.

> **Tombstone missing-primary recovery fix — 2026-11-15:** Corrected the backup-recovery save path so a missing primary with a valid backup can be recreated without attempting to archive a file that does not exist. Corrupt existing primaries are still archived; missing primaries are written directly from the validated in-memory backup record. Source commit `ef349b3d5e4a33d3f9257b01fced47d88a644163`. No test added in this step.

> **Spawn Village blueprint metadata validation — 2026-11-15:** Blueprint loading now rejects non-integer latest-version values and version history without a valid latest-version index, rather than silently interpreting malformed metadata as an empty blueprint. Added regression tests for both cases. Commits: source `db847fa623f4ceb418d361de97f8562d278be92b`; tests `8225c1d26391f0c6e1c7b404020aa4ebc7714e8f`. Tests not executed.

> **Economy backup candidate validation — 2026-11-15:** Native economy backup rotation now forces, size/path-checks, parses and balance-validates the backup temp before atomic promotion, and always removes the temp after success/failure. Startup validates primary, backup, snapshot temp and backup temp paths before any recovery operation. Commits: `79fd4f04281c4561fa574685c1d2fac1d508a4cc`, `17600ec43060678248e6113523eda462b8f74adb`, `80c21c8b253bb255a8c3ccba01c6731823905389`. No new tests; build remains unverified.

> **Native economy snapshot recovery preservation — 2026-11-15:** The provider now verifies the backup before preserving a corrupt primary, then atomically moves the damaged snapshot to a unique .corrupt-UUID archive before restoring. If no verified backup exists, the primary is left untouched and startup fails closed. Runtime snapshot replacement follows the same rule: an invalid primary is only archived when a verified backup exists. Candidate snapshots are parsed and balance-validated before promotion. Added an archive assertion to the backup-recovery integration test. Commits: source `befcf907178468cf1cb1f10d47507dfc7d25afcc`, follow-up `667f9fa41d8c619e30728afe0bb4fc073ddc56b6`; test `339e049ad8c38a07049670eb57583f843d705e7a`. Tests authored only; runner unavailable.

> **Property/profile persistence follow-up — 2026-11-15:** PropertyDataStore now atomically moves damaged primaries to unique UUID archives instead of copying potentially oversized corrupt files; replacement snapshots are parsed/validated before atomic promotion and parent paths are rechecked after creation. PlayerProfileStore now uses forced, validated backup-temporary candidates with atomic backup promotion for normal saves and imports; corrupt regular primaries are archived by atomic move before recovery writes. Added a byte-for-byte assertion for the damaged property archive. Commits: Property source `04b181acffe27cb93dee57d1a16d1cd38ba2d650`, test `79d6243d87f5492d67931e7680129d8b733f75e8`; Profile source `dcf330fcbd3016de28b3738ddab266cb3d32fd0b`, import backup update `52d380d7bd7b0d26ae01937b75c2056fdee00874`. Existing tests not executed; runner unavailable.

> **Dungeon persistence recovery preservation — 2026-11-15:** Added atomic archival of corrupt regular primaries before backup-based repair in DungeonRunStore, DungeonInstanceLeaseStore and DungeonInstanceReturnStore. The verified backup remains untouched; return-point loading archives the damaged primary before repairing it, while run/lease save paths archive it before promoting the recovered state. Added archive assertions to the existing run, lease and return-point recovery tests. Commits: Run source `276867e0661a2d3fb2fde813313b20b10f07cfb5`, test `fc734df2c854a95e0ae54b76c9fb9c63e05f08b9`; Lease source `fefe030a49b1b7d1e2827f22cca54104960dd3cd`, test `7f053dd1b842597f3584bc68eceef77f0234b483`; Return-point source `323991c5431dc76fb261012d151bf90090073880`, test `bd47acb148768fba3442f2a4e99c8936a0feafad`. Tests authored only; runner unavailable.

> **Community and moderation recovery preservation — 2026-11-15:** CommunityStore and ModerationStore now atomically archive a corrupt primary before restoring a validated backup. If the primary itself is a symlink, the link is moved as a link (never followed), leaving its external target untouched. Added assertions for corrupt-primary archives and a symlinked ModerationStore primary recovery case. Commits: Community source `4b9b8561f7fb82e078f55be5f1aa30b1453438cc`, test `e335b4a4ba67d05a44b5e6e1975bc90421697f76`, symlink-safe archive `f597c6632b97eccceb789087ed7031554b8c5e2c`; Moderation source `3234c5e07339b18a75e9f455c676df0877515613`, symlink-safe archive `12e596ab80412f2dbadac09f5e5bc9fcff0bc336`, test `4b275715ef10b8b6ab2779fa3daa93dac9ed9a24`, symlink recovery test `068d4e1de286cbc64e74fb381e68b8809cce6da0`. Tests authored only; runner unavailable.

> **Tombstone corrupt-primary preservation — 2026-11-15:** Tombstone save now validates the current primary against its filename identity before backup rotation. If the primary is corrupt but the backup validates, the damaged primary is atomically moved to a unique .corrupt-UUID archive before the new record is promoted. The last-good backup remains untouched. Source commit `a84b4dde56ba4cf1fe5bb8d58e090a9e66205cbb`. No new test added; not executed.

> **Tombstone backup durability follow-up — 2026-11-15:** Tombstone save now writes the previous valid record to a dedicated .yml.bak.tmp, forces it, validates its tombstone identity/content, and atomically promotes it to .yml.bak. Corrupt primaries are only replaced when a validated backup exists; backup content is validated before use. Backup temp files are included in storage safety/aggregate accounting. Source commit `0c04d7da0e3a9c7ec6780bfda11c5473e1083461`. No tests added in this step; existing path tests remain unexecuted.

> **Reward ledger recovery preservation follow-up — 2026-11-15:** When a valid backup is used to replace a corrupt regular primary, the old primary is now atomically moved to a unique .corrupt-UUID archive before the new snapshot is promoted. This avoids silently discarding damaged evidence and avoids copying an unbounded corrupt file. Added an assertion to the existing recovery test. Commits: source `3ff8bb887cfa4653dd9edb72b25978cff4c8b89a`; test `e5367c762512f913314a806d68873bcdb67272e6`. Tests authored only; runner unavailable.

> **Moderation and reward ledger persistence hardening — 2026-11-15:** Removed non-atomic fallbacks from ModerationStore save/restore and RewardTransactionLedger persistence. Both now force snapshot/backup temporary files, validate candidates before promotion, and require atomic moves. Moderation backup rotation now uses a forced .bak.tmp candidate instead of copying directly over the last-good backup; path checks include that temp path and recheck parents after creation. Reward ledger now validates the temporary snapshot and rotates through a forced .bak.tmp; unsafe backup temp symlinks fail closed. Commits: Moderation `dcaf8ad12db009d9758345816b8238adcf97d255`, `8f11465a438020c63de4bac1629142e9fadf2ab0`, test `03b2fb946a8f101b1d72e726b1d7545575330d4a`; Reward ledger `93fbfb9c190aeb505ccfad38c8db558f9a244e6e`, test `f6572ef9a7b3cfca49a890d81539c4d38df5848c`. Tests authored only; runner unavailable.

> **Atlas persistence hardening — 2026-11-15:** Removed the non-atomic fallback in `AtlasYamlPersistence`. Snapshot and backup temporary files are now forced to disk before atomic replacement; parent paths are rechecked after directory creation. Corrupt primaries are moved to unique archive names instead of copied unboundedly, and symlinked primary replacement remains an atomic replacement of the link itself (never a write through it). Existing Atlas persistence tests cover symlink recovery, backup preservation, corrupt primary recovery and path rejection. Commits: `5848ff411b570f4bea766123677de722ab42f72f`, `c37aa46f295b86f0c224b91605ed4d90400a0ac4`. Tests not executed; runner unavailable.

> **Spawn Village blueprint persistence hardening — 2026-11-15:** Added `SpawnVillageBlueprintStorage` with bounded YAML validation, symlink-ancestor checks, verified primary/backup recovery, atomic-only writes, forced temporary files, and preservation of corrupt/pre-restore files. The service now loads/validates before rotating the backup, so corrupt primary data cannot overwrite the last good backup. Missing primaries recover from backup; invalid primary+backup fails closed instead of silently returning an empty blueprint. Added storage tests for save/load, backup recovery, corrupt backup protection, explicit restore, and symlink ancestry. Commits: helper `173d00c7726b2af276d29238ffee0ac9f258bce7`; service integration `9103138120b73fc83e9b0c560d63fa19bf378e01`; preservation fix `2984363d71c20f50d6685e70caaf17fa4aa40693`; backup recovery order `f1e35df5e479c600443f19960eb691d93146db90`; error handling `d886b1bb874a5f604846d009c3e03048c168d144`; import cleanup `2f008a4b6383be47b6295bc0d818e5d58cac0bcd`; tests `5913bec4f517a4c0605812fbb75450fc84fd523a`. Tests authored only; no runner available.

> **Tombstone storage path hardening — 2026-11-15:** Added `TombstoneStoragePaths` to reject symlinked ancestors and non-directory components before directory creation, and to reject symlink/non-regular record, backup and temp paths. Applied the checks to load, record read and save paths. Added focused path tests for missing safe directories, symlinked parents/files and directory-as-record paths. Commits: helper `61bc9756fce7bb2e341c0272f191ed5aeebf6299`; service integration `87200d40a7819ea468d9ac48639022b6f39b916a`; tests `f090cb2c83f67e48fb07153efac041083a37f0fb`. Tests authored only; runner unavailable.

> **Economy storage path hardening — 2026-11-15:** Native economy storage now checks every existing path component for symlinks and non-directory ancestors before creating its storage directory or touching snapshot/backup/temp files. Snapshot validation now uses no-follow regular-file checks. Added a regression test proving a symlinked parent is rejected before the child economy directory is created. Source commit `cc679565f93fbc1fd15f939a470d01e2395c9d73`; test `07a220b2ad14b51a0e69d2a90093f716148851a4`. Tests authored only; no runner available.

> **Journal append-time chain enforcement — 2026-11-15:** The append-only journal now tracks each account's latest durable balance and rejects a new transaction whose before-balance does not continue that history before writing any bytes. Startup also validates the complete persisted chain before repairing a torn tail. Added tests for append rejection without file mutation and fail-closed recovery of a non-contiguous but individually checksummed history. Source commit `e6bbe55a42f356b2814080c7ff2f3b8c59474a43`; tests `d72e6fcaf594a4e9b603e9206095a4089b8503bf`. Tests authored only; runner allocation still unavailable.

> **Economy concurrency/replay hardening — 2026-11-15:** Added a 16-worker integration test that concurrently commits single-account deposits, checks the final balance and transaction count, then reconstructs the provider to verify restart consistency. Added per-account journal transition-chain validation before replay: every later transaction's before-balance must equal the previous journaled after-balance, including each account in atomic transfers. This catches overlapping/lost-update histories even if the snapshot's final balance happens to match the last record. Commits: chain helper `d8234b96af549ef63dac888a92e2d6ec40a38066`; provider integration `50a4eab08260476082324faa482e3a8ccaaf02c2`; chain tests `bec7acb3943cfde08faf8134f88ab992a3cd1e4f`; concurrency test `965e93c6f6fc318e9d83d63aac62273a93b00681`, import correction `e26aa21f9d3f92eff4c282b89745f5f9cd40b4d4`. Tests authored only; CI runner unavailable.

> **Native economy provider recovery batch — 2026-11-15:** Added an isolated storage-directory constructor seam and MockBukkit integration tests covering journal replay into a missing snapshot, rejection of a snapshot whose balance conflicts with already-recorded transaction metadata, and restoration from a verified backup followed by replay of the journal tail. Source commit `3beb30be5e2d4f0ae43f22e2ef01d3d33429f869`; tests `df3739e0d617f5d287d07a19e565bd945c0a6631`. Tests authored only; CI runner assignment remains unavailable.

> **Task registry cleanup follow-up — 2026-11-15:** Extended `ModuleContext` cleanup so a repeating task cancelled before module shutdown can immediately release its registered cleanup handle via `cancelTask(BukkitTask)`. Repeating-task failures use the same path; one-shot completion still auto-releases. Updated Spawn Village blueprint jobs and Survival medical-station treatment cancellation. Added MockBukkit tests for manual cancellation and failure cleanup, plus an early-execution registration-race guard. Audit update: `e58c41e1c9e9850d68aa79d2a10a44146a4a20e4`. Tests authored only; not executed.

> **Service scheduler ownership batch — 2026-11-15:** Moved delayed/synchronous scheduler callbacks in five module-owned services into their owning `ModuleContext`: DungeonChallengeService, MarketplaceService, CommunityService, QuestService and SpawnVillageService. This brings dungeon respawn cleanup, marketplace join recovery, async chat callbacks, quest dialogue callbacks, spawn first-join routing, blueprint apply ticks and block-edit recording under module cleanup/diagnostics. Source commits are recorded in `V1_MODULE_DEPENDENCY_TASK_OWNERSHIP_REVIEW_2026-11-15.md`, audit commit `5a3e59ccda89ef166cc21f3e307daaf200764ecb`. No build/tests run; CI runner allocation remains unavailable.

> **Module audit follow-up — 2026-11-15:** Inspected scheduler call sites in all 38 registered module entry classes. Every scheduler call found there uses the owning `ModuleContext`; no direct Bukkit scheduler call was found in those module classes. The previously found direct Trade service bypass remains fixed. Service/helper classes outside module entry classes still need a full repository-wide scan. Optional cross-module service lookups were reviewed and found guarded/fail-closed or best-effort; no new required dependency edge was added. Audit update `4fc5723e8fde23254519d79acddac38bb3d3a881`.
>
> **CI diagnosis:** Recent Gradle and project-index workflow runs fail before any job steps execute: GitHub reports `runner_id: 0`, empty step lists and no downloadable logs. This is a runner-allocation/startup failure, not evidence of a Java compilation or test failure. Do not mark the source verified. Latest observed Gradle run: [43666710100](https://github.com/platinumsoundz/PlatinumBridge/actions/runs/43666710100). Latest observed project-index run: [43666710181](https://github.com/platinumsoundz/PlatinumBridge/actions/runs/43666710181).

> **Module lifecycle reliability batch — 2026-11-15:** Fixed an unbounded cleanup-registry retention issue in `ModuleContext.runTaskLater`: completed or failed one-shot tasks now remove their cancellation handle from the owning module's resource registry. Pending one-shot tasks remain cancelled during module shutdown. Added MockBukkit lifecycle tests for successful completion, exception completion and shutdown cancellation. Source commit `fd62db8ab66b9931ecdc8bc546754b995829543d`; tests `044dfff37e0b8991da94d569211bb40f6d518a70`, API-compatible assertion adjustment `4e9d7bcdd868a03231691806f7c53233d4871fe6`. Tests authored only; not executed.

> **Reliability batch — 2026-11-15:** Extracted the tombstone inventory-fit simulation into side-effect-free `TombstoneInventoryCapacity` and added focused tests for partial-stack filling, multiple incoming stacks, insufficient capacity, unlike items, invalid items and no-mutation guarantees. Commits: service extraction `10bdea1fb3cda7c64c6377347c5dd231e6e016cb`; helper `19738899a85818606906c4dfa8a6f19e51a17b61`; tests `b59098836e9cd8e15b15719131759ff109ce0018`, fixture correction `00fd21fafb2b63a2fb8afc24c9c997618c083437`.
>
> Also serialized native economy balance reads, transaction lookups and single-account mutations on the same provider monitor used by transfers, preventing concurrent stale-balance WAL commits. Added a reflection-based synchronization contract test. Commits: source `cb76d107fda9129b91a7a7f80aaebdd00a23b582`; test `abafcb4bef5f4475cb75e5d238a348bb13398241`.
>
> Added final snapshot-to-journal balance reconciliation. Startup now checks the latest journal-derived balance for every touched account after replay and fails closed if the snapshot's balance field disagrees, even when transaction metadata appears valid. Commits: helper `9ed12aece0bae45807a97ad12d677bfca4f44cd5`; provider integration `599d05f2973e7f2d47a91c719f3048dd631acbe3`; tests `773b4221a0aaedccd0665e2fb04b67b804da504b`. Authored only; no build/tests executed. No live data or server files touched.

> **Module dependency inventory expanded — 2026-11-15:** The declared required-module dependency table now covers all 38 modules registered in `Platinum.java`. Audit update commit `f975b203dd7249040a0ec0af454295d0dad84de0`; snapshot update `8dc128fd5fafd184921de9b64f87e6a40685e145`. This closes the declared-dependency inventory only. Comparing every direct cross-module service access against declarations and scanning the full repository for scheduler bypasses remain open. No dependency declarations were changed.

> **Module task ownership repair — 2026-11-15:** Focused module review found a direct scheduler bypass in `PlayerTradeService`: failed escrow-cancellation retries used Bukkit's scheduler instead of the owning `ModuleContext`. The service now receives `ModuleContext` and schedules retries through `runTaskLater`, so cleanup and diagnostics remain module-owned. Commits: `e0f6bf466da52b814d96e44182c9cec06ba24715`, `01b63f11403b46392693df529ec6269d17118290`. Added [V1 Module Dependency and Task Ownership Review](V1_MODULE_DEPENDENCY_TASK_OWNERSHIP_REVIEW_2026-11-15.md), commit `614374a9079f3efac66542b12a1d52d8ce8c29ce`. Focused review only; full inventory of all registered modules remains open. Trade remains disabled behind its existing acceptance gate. No build/tests run.

> **Economy journal compaction design checkpoint — 2026-11-15:** Added [V1 Economy Journal Checkpoint and Compaction Design](V1_ECONOMY_JOURNAL_CHECKPOINT_COMPACTION_DESIGN_2026-11-15.md), commit `7c832671d7bd4ba27ec2cba0e5273c14608325ee`. This is design-only: current journal remains append-only with its 64 MiB fail-closed limit; no truncation, rotation, retention change or migration was implemented. The design requires generation/sequence metadata, a durable idempotency index, checkpoint and journal digests, a crash matrix and copy-only recovery simulation before any future compaction can be considered.

> **Economy journal input hardening — 2026-11-15:** Journal recovery now decodes transaction IDs and transfer-change payloads with strict UTF-8 validation. Malformed byte sequences are rejected instead of being silently converted to replacement characters, preventing distinct invalid byte sequences from collapsing into the same transaction identity. Added a checksummed malformed-UTF-8 regression test that also asserts the journal bytes remain unchanged. Source commit `9c840f6fa754f0ea1c7e4a50bb3da1e8c9ec287d`; test commit `05e85a8711b184638d1e6e01e879f0eaa63d6e05`. Authored only; not executed. No journal compaction or truncation behaviour was changed.

> **Reliability test follow-up — 2026-11-15:** Added one more economy-journal recovery regression: a complete corrupt record followed by a torn tail must fail closed without truncating or otherwise changing the original journal bytes. Commit: `4fe581065dd05b6a96754625b6e5cdfbfd4fde60`. Test authored only; not run. Latest source-test sequence: tombstone boundary tests `c9f95b2de85047939f76b0eb9139e96acb2069c9`; journal duplicate/conflicting replay tests `255a023b9441a9379d9f1cd6ac56fa9a157f7fe7`; corruption-before-tail preservation test `4fe581065dd05b6a96754625b6e5cdfbfd4fde60`. Documentation recovery snapshot is being maintained separately. No build/test execution or runtime changes.

> **Autonomous source session checkpoint — 2026-11-15:** Latest session commit: `255a023b9441a9379d9f1cd6ac56fa9a157f7fe7`. Starting head was `56d84914ecdc23aac17c4e11003b62ddd4f474d1`. Added regression coverage for extreme tombstone clock boundaries, indefinite public access after the 10-minute protection window, idempotent replay of an identical persisted economy transaction, and fail-closed recovery for conflicting transaction-ID reuse. These are authored tests only; no Gradle/build/test execution was performed. The service-level tombstone storage/claim/restart harness remains open. Next priority: extract/test storage and claim transitions without changing item authority or ambiguous-claim policy; then native economy provider recovery tests and a read-only journal compaction design. All feature gates remain unchanged.

> **Current handover — 2026-11-15:** The authoritative branch is `feature/standalone-core`, now at the reliability merge baseline `807329afc82a640aad16f29045f2f2d519f61917`. Tombstone validation/recovery, economy snapshot safeguards, module task ownership/coalescing and runtime diagnostic refresh changes have been merged. A consolidated snapshot is saved at [Platinum Core V1 Snapshot — 2026-11-15](PLATINUM_CORE_V1_SNAPSHOT_2026-11-15.md). GitHub Actions build/test and project-index workflows failed on the merge commit; build verification is therefore **UNVERIFIED**, not a source-failure diagnosis or a pass. Owner-discovery behaviour remains as agreed: first logged-in/saved player can become owner, and the owner can later configure an explicit UUID. Keep all existing feature gates unchanged. Overnight preparation is source-only on this same branch: continue ready V1 reliability work in dependency order, commit coherent checkpoints, update current docs, avoid mini-reports, and finish with one consolidated handover. No new branches, JAR installation, MineKeep/live-server changes, deployment, release or live-data changes. Build/JAR verification remains deferred until explicitly reopened.

> **Phone-session handover — 2026-11-14:** Owner is stopping phone work and will resume the extended source-only session on a laptop (target window around five hours; laptop should remain awake/plugged in). Current branch `feature/standalone-core`, latest confirmed commit `6068efbd7599659da79ce2288ada3c0719d4ebd6`. This phone session completed a read-only source audit of the existing Emergency Respawn/Tombstone implementation, saved as [V1 Tombstone Source Audit](V1_TOMBSTONE_SOURCE_AUDIT_2026-11-14.md), and updated [Overnight Source-Build Roadmap](OVERNIGHT_BUILD_ROADMAP_2026-11-14.md). Batch 1.1 is now recorded as **Implemented (unverified); source audit complete**. Batch 1.2 is next: add service/storage/claim tests, failure/restart coverage, malformed pending-record review, external claim-provider boundary review and synchronous storage impact assessment. Keep all death-recovery/tombstone feature gates disabled until the deferred build and disposable-Paper acceptance pass. No code build, test execution, JAR, MineKeep/live-server change, deployment, merge or release occurred in this phone session. Owner's next-session instruction: “Run the PlatinumBridge overnight build session from the current roadmap. Continue through every ready batch in order, without stopping for mini-reports. Stay source-only, commit coherent checkpoints, update the docs, and give me one final report.” Do not resume work until the Owner starts the laptop session.
> **Overnight source-build roadmap — 2026-11-14:** Owner-approved execution protocol and phased/batched plan added in [Overnight Source-Build Roadmap](OVERNIGHT_BUILD_ROADMAP_2026-11-14.md). Future long sessions should continue through every ready approved source batch without routine mini-reports, commit coherent checkpoints, update docs/indexes and provide one final report. Build/JAR verification remains deferred until Owner instruction; no live server, deployment, merge or release authority is implied. Next approved implementation: Emergency Respawn and Permanent Tombstones (owner-only retrieval for 10 minutes, public thereafter, no automatic expiry). Player Vitality remains disabled pending later build and disposable-Paper acceptance.

> **V1 player quality-of-life and Feedback Centre — 2026-11-14:** Added low-health/hunger/thirst/stamina warnings with per-warning cooldowns; level-up notices; post-consumption hunger/saturation feedback; `/vitals`; safe-zone boundary notices using configured safe-zone regions; and a Feedback Centre in the Player menu plus `/feedback` good/bad submissions. Feedback is stored in bounded daily append-only files under the plugin data folder, with message length/cooldown limits and staff-only recent review. Source implementation is committed; build and disposable Paper acceptance are not yet verified. No live server/JAR changes. See [Player Quality-of-Life and Feedback Centre Spec](V1_PLAYER_QUALITY_OF_LIFE_AND_FEEDBACK_SPEC_2026-11-14.md). Player Vitality remains disabled pending its separate verification gate.

> **V1 Player Vitality implementation — 2026-11-14:** Source implementation now exists on `feature/standalone-core`: `PlayerVitalityMath`, `PlayerVitalityModule`, profile-backed hunger/saturation/exhaustion, level-derived health scaling, native HUD percentage mapping, food nutrition translation, join/respawn/reconnect handling, configuration and focused calculation tests. Default vitality cap is level 100; feature remains disabled (`core.vitality.enabled: false`) pending verification. GitHub Actions jobs are failing before runner allocation (runner ID 0, no steps), so no compile/test result is available. Disposable Paper gameplay acceptance is still required; do not deploy or enable yet. See [V1 Player Vitality Progression Spec](V1_PLAYER_VITALITY_PROGRESSION_SPEC_2026-11-14.md).

> **Player menu command repair — 2026-11-14:** The live Paper 26.2 test exposed that the Nether Star, `/menu` and `/platinum` did not open the player menu. Both commands are declared under the single plugin identity `platinum-core`; the repair binds them to the same `PlatinumCommand` handler, removes manual namespace registrations that produced startup warnings, and routes the Nether Star directly to the shared menu service instead of re-dispatching a command. A descriptor contract test checks the shared plugin namespace. Build/test and a fresh MineKeep gameplay retest are required before this is considered verified.

> **Build pipeline preparation update — 2026-11-14:** Weekly Gradle JAR verification now matches `platinum-core-v1-*.jar`; Maven comparison is retained as manual-only; generated project index files were independently verified byte-for-byte against the repository generator. Workflow success is still unverified. See [Test Build Readiness Checkpoint](TEST_BUILD_READINESS_CHECKPOINT_2026-11-14.md).

> **Test-build checkpoint — 2026-11-14:** Preparation saved. Gradle is the intended authoritative candidate build; Maven remains a competing secondary path. Recent CI failures have no usable job-step/log evidence, the weekly JAR filename check mismatches Gradle output, and plugin/data-folder identity needs confirmation. No build, JAR, runtime test, merge or deployment has been performed. See [Test Build Readiness Checkpoint](TEST_BUILD_READINESS_CHECKPOINT_2026-11-14.md).

> **Owner direction — survival-RPG priority — 2026-11-14:** Prioritise a coherent survival/RPG playable loop over further minigame or dungeon expansion. Minigames and dungeon development are on hold; preserve existing source and roadmap records without deleting or extending them until reactivated. Keep native Minecraft health/hunger as the only health/hunger HUD; Platinum sidebar focuses on visual ten-segment thirst and stamina bars, with coloured warning states. The V1 HUD source and focused tests have been updated, but remain unbuilt/unrun. Delivery scope and playtest sequence: [Survival RPG Playable Priority](SURVIVAL_RPG_PLAYABLE_PRIORITY_2026-11-14.md).

> **PB-STAB-01 initial read-only findings — 2026-11-14:** The first build-pipeline inspection found two active build paths (Gradle and Maven), inconsistent archive naming between the Gradle and weekly workflows, and a plugin identity mismatch: `plugin.yml` declares `platinum-core` while the private test checklist describes the data folder as `Platinum`. Latest inspected CI jobs report failure with no step details (`steps: null`), so this is not proof of a Java compilation failure. Do not change/delete build files or rename plugin identity until the comparison and data-folder implications are documented. Details and next actions are in [Foundations-First Stabilisation and Playtest Plan](FOUNDATIONS_FIRST_STABILISATION_AND_PLAYTEST_PLAN_2026-11-14.md).

> **Owner strategy pivot — 2026-11-14:** Delivery is now foundations-first and playtest-oriented. Do not wait for every V2 phase or advanced feature to finish before preparing a private playable candidate. Prioritise shared foundations, integration, honest source inventory, build-tool/CI diagnosis, visible-menu safety and a small testable gameplay loop. Keep advanced work documented but defer it where it does not block the first candidate. The current status remains unverified: no current-branch build/test/Paper acceptance is claimed. See [Foundations-First Stabilisation and Playtest Plan](FOUNDATIONS_FIRST_STABILISATION_AND_PLAYTEST_PLAN_2026-11-14.md). Immediate work package: PB-STAB-01, a read-only candidate foundation/build-readiness audit; the build/test run follows as a separate gate.

> **V2-16 P8-01 checkpoint — 2026-11-14:** Added deterministic single-elimination bracket policy for 2–64 entrants: unique player/seed validation, top-seed byes, high-versus-low opening pairings, validated match winners, round-completion gating and deterministic subsequent-round pairing that keeps opposing bracket halves apart. Pure rules only; tournament persistence, registration, scheduling, disconnect handling, commands/GUI, rewards and synchronized multiplayer remain separate slices. Focused test source authored but not run; no build/CI/runtime verification. See [P8-01](PLATINUMBRIDGE_V2_16_P8_01_TOURNAMENT_BRACKET_RULES_2026-11-14.md).

> **V2-16 P3-07 checkpoint — 2026-11-14:** Added read-only orphan listing/inspection and explicit staff-confirmed quarantine or absent-folder reconciliation. Quarantine verifies an unloaded world, matching ownership marker, bounded symlink/special-file-free folder tree and a new destination, then requires an atomic move into plugin recovery storage; world data is preserved, never deleted. Registry/provider startup now supports recovery-only mode with dungeon gameplay disabled and no approved templates; new allocation remains allow-list gated. Build/tests/Paper acceptance remain owner-run. See [P3-07](PLATINUMBRIDGE_V2_16_P3_07_STAFF_REVIEWED_ORPHAN_RECOVERY_2026-11-14.md).
> **V2-16 P3-06 source checkpoint — 2026-11-14:** Added bounded atomic `DungeonInstanceReturnStore` records (player/run/lease/world UUID+name/exact location), persisted before instance entry and cleared only after successful return. Restarted participants return to the original loaded world or safe non-managed spawn; if none is available, their record remains. Added store tests (not run). P3-05 now rejects unrelated CUSTOM creature spawns outside the encounter service's scoped spawn call. P3-01–P3-07 are source-authored, not runtime-certified. Broad third-party plugin/API and external claim-system isolation, Paper acceptance and build/CI diagnosis remain open. Common player command paths have targeted guards; this is not a universal sandbox. Instance mode stays disabled by default. See [P3-06](PLATINUMBRIDGE_V2_16_P3_06_DURABLE_INSTANCE_RETURN_POINTS_2026-11-14.md).

> **V2-16 P3 recovery hardening — 2026-11-14:** Replaced unsafe raw fallback teleports during restart-orphan evacuation and durable return recovery with a safe-spawn resolver. It selects only non-managed worlds whose spawn chunk is already loaded, validates floor/feet/head space and hazards, never force-loads a chunk, and retains the durable return record if no safe fallback is available. Source only; owner build/tests and Paper acceptance remain outstanding.
> **V2-16 P3-05 protection expansion — 2026-11-14:** Added first-party managed-world guards for fluid flow, block spread, pistons, leaf decay, block/entity block formation, fertilisation and structure growth. This reduces common vanilla world mutations but does not claim a universal plugin/claim/command sandbox. Source only; build/tests/Paper acceptance remain owner-run.
> **V2-16 P3-05 checkpoint — 2026-11-14:** Added managed-world protection against block breaking/placing, buckets, explosions, fire, entity block changes and non-CUSTOM creature spawns. Existing participant-only teleport and encounter checks remain. This is first-party protection, not a guarantee against every third-party plugin or admin command. Build/tests/Paper runtime remain unverified. See [P3-05](PLATINUMBRIDGE_V2_16_P3_05_MANAGED_INSTANCE_WORLD_PROTECTIONS_2026-11-14.md).
> **V2-16 P3-04 checkpoint — 2026-11-14:** Connected both dungeon start paths to opt-in template-backed instance leases, checked party teleports, stored return points, rollback, completion/failure return handling, death-respawn return handling and participant teleport boundaries. Missing templates fail closed; defaults remain disabled. That initial checkpoint's in-memory return-map limitation was superseded by P3-06 durable return records and P3-07 staff-reviewed orphan recovery. Broad third-party plugin/API and external claim-system isolation and Paper acceptance remain open; build/tests/runtime not verified. See [P3-04](PLATINUMBRIDGE_V2_16_P3_04_DUNGEON_RUN_INSTANCE_ROUTING_2026-11-14.md).
> **V2-16 P3-02 checkpoint — 2026-11-14:** Added bounded atomic YAML persistence for dungeon instance leases and a durable state machine for reserve/load/use/release. Every persisted lease becomes ORPHANED after restart (including interrupted release) and still consumes capacity; a narrow reconciliation path only clears records after the adapter proves both world and folder absent with zero players/entities. Store/registry tests authored, not run. The Paper provider, template copying/loading, routing and first-party protections were added in later P3-03–P3-07 slices; broad third-party isolation and Paper acceptance remain open. See [P3-02](PLATINUMBRIDGE_V2_16_P3_02_DURABLE_INSTANCE_LEASE_REGISTRY_2026-11-14.md).
> **V2-16 P3-01 checkpoint — 2026-11-14:** Added fail-closed policy rules for approved dungeon templates, managed instance naming, party capacity, lease expiry and release only after the world is empty and unloaded. Policy tests authored but not run. This is not a world allocator/provider; P3 remains incomplete. See [V2-16 P3-01](PLATINUMBRIDGE_V2_16_P3_01_BOUNDED_INSTANCE_LEASE_POLICY_2026-11-14.md).
> **V2-16 CI checkpoint — 2026-11-14:** Recent branch pushes trigger immediate failures in both Maven Paper Build and project-navigation validation. Maven logs are unavailable (`BlobNotFound`) and a rerun failed immediately; cause unknown. Do not mark V2-16 verified until CI is diagnosed and build/tests complete.
> **V2-16 P7-02 checkpoint — 2026-11-14:** Added weekly Dungeon Delver (two successfully rewarded cooperative expeditions) using the existing `complete_dungeon` objective and QuestService reward path; Activity Board has a new display slot. No new dungeon counter or instance isolation. Source only; build/tests/runtime not run. See [V2-16 P7-02](PLATINUMBRIDGE_V2_16_P7_02_WEEKLY_DUNGEON_CHALLENGE_2026-11-14.md).
> **V2-16 master progress snapshot — 2026-11-14:** Consolidated the V2-16 implementation state, explicit unfinished scope, source baseline, verification limits and branch-safety rules. Continue on `feature/standalone-core`; no master merge, release, deployment or live-server change. See [V2-16 Progress Snapshot](PLATINUMBRIDGE_V2_16_PROGRESS_SNAPSHOT_2026-11-14.md).
> **V2-16 P7-01 checkpoint — 2026-11-14:** Connected successful existing operator-marked minecart races to the quest activity system and added a weekly Racer challenge (three completions). The Activity Board now has a slot for it. Tournament brackets, on-foot parkour and synchronized multiplayer races remain separate work. Allowlist test authored but not run; no build/runtime verification. See [V2-16 P7-01](PLATINUMBRIDGE_V2_16_P7_01_MARKED_RACE_CHALLENGE_2026-11-14.md).
> **V2-16 P5-04 checkpoint — 2026-11-14:** Added a 120-second reconnect grace for non-leader dungeon participants. Rejoin within the window retains membership; late rejoin or expiry removes the participant from the active run and its completion reward. Leader disconnect still cancels the run. Policy tests authored but not run; no build/runtime verification. See [V2-16 P5-04](PLATINUMBRIDGE_V2_16_P5_04_RECONNECT_GRACE_2026-11-14.md).
> **V2-16 P5-03 checkpoint — 2026-11-14:** Added one checkpoint revival per participant after the first wave. The respawn is redirected to a safe, already-loaded location near the group; a second death, missing checkpoint or unsafe location fails the run without reward. Revival anchors are in-memory only and do not restore dropped inventory. Revival policy tests authored but not run; no build/runtime verification. See [V2-16 P5-03](PLATINUMBRIDGE_V2_16_P5_03_CHECKPOINT_REVIVAL_2026-11-14.md).
> **V2-16 P6-01 checkpoint — 2026-11-14:** Added weekly Fishing Trial, Marksman and Night Watch survival challenges. Fishing reuses the existing catch event; archery counts only non-cancelled, positive-damage player-fired Arrow hits against hostile Monsters; Night Watch reuses the sleep-through-night objective. Activity Board now has enough slots to show every current rotating challenge. Timed tournaments, parkour/races, target ranges, treasure/puzzle and survival challenges remain open. Tests authored/updated but not run. See [V2-16 P6-01](PLATINUMBRIDGE_V2_16_P6_01_ARCHERY_FISHING_CHALLENGES_2026-11-14.md).
> **V2-16 P5-02 checkpoint — 2026-11-14:** Added bounded atomic dungeon run persistence with validated backup fallback/repair. Startup converts any saved LOBBY/ACTIVE runs to INTERRUPTED (never resumes mobs or replays rewards); lobby membership and wave transitions persist, and storage failures interrupt active runs/remove tracked mobs/suppress rewards; startup also removes plugin-tagged orphan mobs even if the feature is disabled or storage is unavailable. Objective checkpoints and private invites remain session-scoped; non-leader reconnect preserves membership with a 120-second grace period; after expiry the participant is removed and cannot receive the run reward, while leader disconnect cancels. One safe checkpoint revival per participant is available after the first cleared wave; durable revival state remains open. Tests authored but not run. See [V2-16 P5-02](PLATINUMBRIDGE_V2_16_P5_02_DURABLE_RUN_INTERRUPTION_2026-11-14.md).
> **V2-16 P4 checkpoint — 2026-11-14:** Added bounded objective tracking and in-memory checkpoints; connected the existing three waves to shared enemy-defeat objectives and added a named 120-health Ravager champion with a separate boss objective in the final wave. Rewards now require objective-ledger completion as well as run completion. Objective/checkpoint state is not durable; boss abilities/loot and isolated instances remain open. Tests authored but not run. See [V2-16 P4](PLATINUMBRIDGE_V2_16_P4_OBJECTIVES_BOSS_CHECKPOINTS_2026-11-14.md).
> **V2-16 P3 boundary audit — 2026-11-14:** Confirmed there is no dungeon instance allocator or world executor. Existing DungeonChallengeService uses already-loaded shared terrain; V2-23 world profile/path/preflight helpers are read-only and cannot create/load/clean instance worlds. Do not represent shared-world spawn areas as private instances. P3 requires a managed-world executor, approved immutable templates, bounded allocation/recovery and disposable Paper acceptance. See [V2-16 P3 audit](PLATINUMBRIDGE_V2_16_P3_INSTANCE_BOUNDARY_AUDIT_2026-11-14.md).
> **V2-16 P2 checkpoint — 2026-11-14:** Added player-facing Activity Board matchmaking for public/private dungeon lobbies: create, discover/join public lobbies, accept private invitations, select nearby invitees, leader start and cancellation. Coordinator now exposes pending private invitations; join/invite/start recheck proximity and world presence. Tests authored but not run. Dedicated instances, durable objective checkpoints, revival/restart continuation and expanded challenge types remain open; safe restart interruption and member reconnect handling have partial coverage. See [V2-16 P2](PLATINUMBRIDGE_V2_16_P2_PLAYER_MATCHMAKING_LOBBIES_2026-11-14.md).
> **V2-16 P1 checkpoint — 2026-11-14:** DungeonRunCoordinator now distinguishes PUBLIC and PRIVATE lobbies. Existing create calls remain PUBLIC; private lobby joins require a leader-issued invitation, with duplicate/self/non-leader/post-start/full-run invitations rejected and invitation consumed on join. Focused tests authored but not run. This is coordinator-only: no player-facing lobby discovery/invite UI, dedicated instance-world allocator, checkpoints, reconnect recovery, revival/restart or broader challenge catalogue. See [V2-16 P1](PLATINUMBRIDGE_V2_16_P1_PUBLIC_PRIVATE_LOBBIES_2026-11-14.md).
> **V2-15 P1–P6 party travel checkpoint — 2026-11-14:** Implemented leader-initiated, per-member 60-second consent invitations, accept/decline service APIs, Community Groups → Party Travel UI, and shared five-second TeleportCountdownService integration. Countdown completion rechecks feature enablement, party membership, leader online state, combat state and destination safety. Existing countdown cancellation covers movement, damage, inventory opening, disconnect and competing teleport; failed/cancelled attempts leave a still-valid invitation available for retry. Pending invitations are intentionally session-scoped. Policy tests authored but not run. Build, full test suite, Paper runtime, Java/Bedrock acceptance and deployment remain unverified. See `PLATINUMBRIDGE_V2_15_P1-P6_PARTY_TRAVEL_IMPLEMENTATION_2026-11-14.md`.
> **V2-15 P1 checkpoint — 2026-11-14:** Added pure fail-closed party-travel eligibility policy. Party leaders can only offer to current online members; duplicate offers are rejected; accept and completion gates require current membership, online status, consent, no combat tag and safe destination. Focused tests authored but not run. This is policy foundation only: no pending-offer storage, UI, command, countdown execution or teleport integration yet. See `PLATINUMBRIDGE_V2_15_P1_PARTY_TRAVEL_ELIGIBILITY_2026-11-14.md`.
> **V2-18 P3 / V2-25 P2 checkpoint — 2026-11-14:** Added read-only Marketplace SETTLING inspection to `/platinum recovery marketplace` (also included in `all`). It reports exact transfer receipt evidence and audits the inspection; it does not reconcile, retry, refund, deliver or mutate listings. Verification pending. See `PLATINUMBRIDGE_V2_18_P3_MARKETPLACE_RECOVERY_INSPECTION_2026-11-14.md`.
> **V2-26 P2 checkpoint — 2026-11-14:** Added optional namespaced `content-packs/<pack>/pack.yml` loading into the existing frozen ContentRegistry. Manifest/schema/namespace/path/symlink/size/count checks are enforced; invalid packs and definitions are isolated. Data-only; no scripts/classes/hot reload. Focused tests authored, not run. See `PLATINUMBRIDGE_V2_26_P2_NAMESPACED_CONTENT_PACKS_2026-11-14.md`.
> **V2-23 P8 checkpoint — 2026-11-14:** Export preflight now blocks worlds with active property claims or Event Director/Encounter Director activity, because those records are stored outside the world folder. Focused policy tests authored, not run. No export executor. See `PLATINUMBRIDGE_V2_23_P8_EXPORT_STATE_SAFETY_2026-11-14.md`.
> **V2-24 P4 checkpoint — 2026-11-14:** `/platinum platform` now reports canonical server ID, proxy-route detection, durable cross-server transport readiness and global transaction-authority readiness. It is read-only; the configured provider remains standalone/local-only. No build/test/runtime verification. See `PLATINUMBRIDGE_V2_24_P4_NETWORK_READINESS_DIAGNOSTICS_2026-11-14.md`.
> **V2-17 P6 checkpoint — 2026-11-14:** Connected committed boss-defeat events to the existing quest system. Added the Endgame Champion quest, a weekly Boss Hunter challenge, and per-player/per-boss UUID deduplication. Only recorded contributors who are online when the event fires receive progress. Objective test updated but not run. See `PLATINUMBRIDGE_V2_17_P6_BOSS_CONTRACTS_AND_WEEKLY_HUNT_2026-11-14.md`.
> **V2-19 P16 checkpoint — 2026-11-14:** Monthly town/nation tax and upkeep now persist PREPARED treasury-ledger intents before transfers and final status afterward. Duplicate transaction IDs require exact receipt proof before COMMITTED; ambiguous outcomes remain REVIEW_REQUIRED. Treasury History includes TAX and UPKEEP. No refunds or automatic journal clearing. Source only; verification pending. See `PLATINUMBRIDGE_V2_19_P16_MONTHLY_TREASURY_LEDGER_2026-11-14.md`.
> **V2-21 P3 checkpoint — 2026-11-14:** Added bounded private block/unblock history (latest 1,000 per account) and a paginated Block History view from Manage Blocks. Entries use UUID targets and timestamps; only the owning account can read them. No build/test/runtime verification. See `PLATINUMBRIDGE_V2_21_P3_PRIVATE_BLOCK_HISTORY_2026-11-14.md`.
> **V2-21 P2 checkpoint — 2026-11-14:** Party and guild chat delivery now filters each recipient through the bilateral social-block policy. Blocked pairs do not receive each other's private group messages; group membership is not silently changed. Existing pure policy tests remain authored/unrun. See `PLATINUMBRIDGE_V2_21_P2_PRIVATE_CHAT_BLOCK_ENFORCEMENT_2026-11-14.md`.
> **V2-19 P15 checkpoint — 2026-11-14:** Settlement treasury deposits/withdrawals now write PREPARED intent before EconomyService transfer, then persist COMMITTED/FAILED/REVIEW_REQUIRED. Ambiguous provider outcomes remain reviewable; no auto-retry/refund. Added bounded recent history with exact receipt evidence and a Towns & Nations Treasury History UI. Source only; tests/build/runtime not run. See `PLATINUMBRIDGE_V2_19_P15_DURABLE_TREASURY_HISTORY_2026-11-14.md`.
> **V2-23 P6 checkpoint — 2026-11-14:** Added `/platinum world preview <create|import|export|reset|delete> <world>` behind `admin.panel`. The command composes managed-path validation with live Paper loaded/player/claim/event snapshots and records read-only audit. Unknown world-scoped transaction coverage and absent verified backups deliberately block export/reset/delete; import remains blocked pending a dedicated source resolver. No world mutations or executor. Tests authored, not run. See `PLATINUMBRIDGE_V2_23_P6_PAPER_READ_ONLY_WORLD_PREVIEW_COMMAND_2026-11-14.md`.
> **V2-23 P5 checkpoint — 2026-11-14:** Added a composed read-only lifecycle preview service binding safe managed paths to runtime snapshots, failing closed on unsafe paths, stale existence and unavailable snapshots. Focused tests authored, not run. See `PLATINUMBRIDGE_V2_23_P5_COMPOSED_READ_ONLY_WORLD_PREVIEW_2026-11-14.md`.
> **V2-03H checkpoint — 2026-11-14:** `/platinum recovery` now displays exact Forge debit/refund and Guild Bank transfer receipt evidence from the active durable economy provider. Unsupported receipt providers and failed lookups are distinguished from a missing receipt. This remains read-only; no retry, refund, completion or balance mutation is exposed. Inventory/profile state still requires human inspection before any future compensation. Source authored; no tests/build/CI/runtime verification. See `PLATINUMBRIDGE_V2_03H_READ_ONLY_ECONOMY_RECEIPT_EVIDENCE_2026-11-14.md`.
> **V2-19 P14 checkpoint — 2026-11-14:** Siege capture now requires the same attacking player to remain in the target chunk continuously for five minutes. Crossing a chunk boundary, changing worlds or disconnecting cancels the siege; server restart resets it because continuous presence cannot be proven. Added pure chunk-boundary rules and focused JUnit tests (authored, not run). Existing defender contest, spawn protection and territory caps remain. No build/test/CI/runtime/JAR/live-server/deployment/merge/release verification performed. See `PLATINUMBRIDGE_V2_19_P14_CONTINUOUS_SIEGE_PRESENCE_2026-11-14.md`.
> **V2-19 final integration checkpoint — 2026-11-14:** P8–P12 source slices and Community Hub wiring are committed. Guild progression, guild item storage, faction membership/territory, town/nation governance, diplomacy, and monthly settlement tax/upkeep now share existing role, property and economy authorities. Remaining gaps: town/nation territory integration; war-to-PvP/siege/capture effects; richer treasury workflows; service/Paper integration tests; V2-24 shared-state transport before cross-server consistency. Tests authored but not run; no build/CI/runtime/Java-Bedrock/live-server/deployment/merge/release work performed; master untouched. See `PLATINUMBRIDGE_V2_19_FINAL_INTEGRATION_2026-11-14.md`.
> **V2-19 P12 checkpoint — 2026-11-14:** Added shared diplomacy for guilds, factions, towns and nations: alliance proposal/acceptance, war declaration and peace. Added town/nation tax rates and monthly upkeep with zero defaults, native EconomyService transfers, deterministic monthly transaction IDs, hourly retry scheduling and delinquency status. Tax calculation tests authored but not run. Wars are recorded states and do not yet change PvP/siege/territory capture. Cross-server consistency depends on V2-24 shared-state transport. See `PLATINUMBRIDGE_V2_19_P12_DIPLOMACY_ECONOMY_2026-11-14.md`.
> **V2-19 P11 checkpoint — 2026-11-14:** Added durable town/nation records, town creation and membership invites, mayor/officer roles, town elections, nation formation from towns, town-to-nation invitations and nation leadership elections. Towns/nations use the shared owner/officer/member policy; nation membership is town-based. Election tie/empty-vote rules preserve current leadership; helper tests authored but not run. Town/nation territory, taxes, upkeep, diplomacy and wars remain open for P12/final integration. See `PLATINUMBRIDGE_V2_19_P11_TOWNS_NATIONS_2026-11-14.md`.
> **V2-19 P10 checkpoint — 2026-11-14:** Added durable faction creation, invites, membership, owner/officer/member ranks, leadership transfer and succession. Faction territory uses existing PropertyService chunk claims/protection with faction membership access; owners/officers manage claims, and the final member cannot disband while territory remains. Community Hub includes faction creation/invites/leave/territory controls. Faction-specific tests and runtime acceptance remain outstanding. See `PLATINUMBRIDGE_V2_19_P10_FACTIONS_TERRITORY_2026-11-14.md`.
> **V2-19 P9 checkpoint — 2026-11-14:** Added dedicated per-guild 54-slot shared item storage, separate from the existing Guild Bank treasury. Access is limited to current guild members; inventory views are bound to the opening player and membership is rechecked during interaction. Storage uses bounded, schema-checked YAML and atomic saves; invalid data fails closed and save failures return remaining items to the player where possible. Policy tests authored but not run; Paper/runtime acceptance pending. Cross-server storage is deferred to V2-24 shared-state transport. See `PLATINUMBRIDGE_V2_19_P9_GUILD_STORAGE_2026-11-14.md`.
> **V2-19 P8 checkpoint — 2026-11-14:** Reused the existing cumulative guild XP/level system and daily/weekly guild challenges; added level-crossing calculation and post-save level-up notifications for online guild members from direct XP awards and challenge rewards. Focused helper tests authored but not run. No build/test execution, runtime, deployment, merge or release work performed. See `PLATINUMBRIDGE_V2_19_P8_GUILD_PROGRESSION_MILESTONES_2026-11-14.md`.
> **V2-01O checkpoint — 2026-11-14:** Split quest-only progression from challenge advancement and made unique event/landmark receipts commit with their weekly challenge progress. Event participation still advances the accepted Community Spirit quest without double-counting its weekly challenge. Existing objectives/rewards are unchanged; integration tests remain pending. See `PLATINUMBRIDGE_V2_01O_UNIQUE_ACTIVITY_PROGRESS_CONSISTENCY_2026-11-14.md`.  
> **V2-01N checkpoint — 2026-11-14:** Shared QuestService reward commits now emit post-commit audit records for quest, weekly challenge and landmark challenge XP grants. ProfileRewardTransaction remains authoritative; audit failure cannot alter or duplicate rewards. Existing helper tests authored but not run. See `PLATINUMBRIDGE_V2_01N_QUEST_REWARD_POST_COMMIT_AUDIT_2026-11-14.md`.  
> **V2-01M checkpoint — 2026-11-14:** Companion marketplace GRANTED, recovery, REVIEW_REQUIRED and refund journal transitions now emit post-commit audit through AdventureModule/PostCommitAudit. Purchase journal/profile state remains authoritative; audit failure cannot alter purchases or refunds. Integration tests remain pending. See `PLATINUMBRIDGE_V2_01M_COMPANION_MARKETPLACE_AUDIT_2026-11-14.md`.  
> **V2-19 P7 checkpoint — 2026-11-14:** Added owner-verified guild leadership transfer through CommunityService and the Community Hub. The selected existing member becomes owner, the former owner becomes officer, all other member roles are preserved, and the canonical owner UUID is updated in the same save/audit path. Owner-only UI uses an online guild-member picker and explicit confirmation/cancel screen; ownership and target membership are rechecked on confirmation. Success messages are sent to both players. Guild role-policy tests authored but not run. No build, test execution, runtime, deployment, merge or release work performed. See `PLATINUMBRIDGE_V2_19_P7_GUILD_LEADERSHIP_TRANSFER_2026-11-14.md`.
> **V2-01L checkpoint — 2026-11-14:** PlayerTradeService now audits both participants after durable session commit and cancellation, with bounded reason text. PostCommitAudit isolates audit failures from escrow state and item delivery; currency remains excluded. Existing helper tests authored but not run. See `PLATINUMBRIDGE_V2_01L_TRADE_POST_COMMIT_AUDIT_2026-11-14.md`.  
> **V2-01K checkpoint — 2026-11-14:** Property claim/trust/home saves, home teleport completion, public visits and furniture placement/removal now use PostCommitAudit. Audit failure is logged separately and cannot undo or misreport a committed property action. Existing helper tests authored but not run. See `PLATINUMBRIDGE_V2_01K_PROPERTY_POST_COMMIT_AUDIT_2026-11-14.md`.  
> **V2-01J checkpoint — 2026-11-14:** Native ShopService purchases and sales now emit post-commit audit records with order/sale IDs, economy transaction IDs, product and inventory state. Pending deliveries/reconciliations are recorded distinctly; recovery transitions are audited. PostCommitAudit isolates audit failure from committed commerce. Tests remain unrun. See `PLATINUMBRIDGE_V2_01J_SHOP_POST_COMMIT_AUDIT_2026-11-14.md`.  
> **V2-01I checkpoint — 2026-11-14:** Native EconomyService transfers and account deposit/withdraw mutations now use PostCommitAudit. Audit queue rejection/writer failure is logged separately and cannot turn an already-committed payment into a reported failure or trigger a retry. Existing helper tests authored but not run. See `PLATINUMBRIDGE_V2_01I_ECONOMY_POST_COMMIT_AUDIT_2026-11-14.md`.  
> **V2-24 P2 checkpoint — 2026-11-14:** Added adapter-neutral server identity provider and standalone fallback, canonical server-scoped player identities, `core.network.server-id` and plugin-level identity service. Proxy transport remains explicitly unavailable; no shared storage or cross-server synchronization was added. Tests authored but not run. See `PLATINUMBRIDGE_V2_24_P2_SERVER_IDENTITY_CONTEXT_2026-11-14.md`.  
> **V2-19 P6 checkpoint — 2026-11-14:** Added opt-in guild invitation expiry using the shared expiry policy. Default `0` preserves non-expiring behaviour; legacy invites without timestamps remain valid. Party and guild expiry are independently configurable. Shared policy tests authored but not run. See `PLATINUMBRIDGE_V2_19_P6_GUILD_INVITE_EXPIRY_2026-11-14.md`.  
> **V2-19 P5 checkpoint — 2026-11-14:** Added opt-in party invitation expiry with per-invite timestamps and safe cleanup/rejection. Default `0` preserves existing non-expiring behaviour; legacy invites without timestamps remain valid. Added expiry boundary/fail-safe tests, authored but not run. See `PLATINUMBRIDGE_V2_19_P5_PARTY_INVITE_EXPIRY_2026-11-14.md`.  
> **V2-23 P4 checkpoint — 2026-11-14:** Added a read-only managed-world path resolver. It rejects unsafe names, symlinked roots/targets, non-directory path components and unreadable/non-directory targets; it reports missing targets without creating them. Focused tests authored but not run. No filesystem or world mutation added. See `PLATINUMBRIDGE_V2_23_P4_MANAGED_WORLD_PATH_RESOLVER_2026-11-14.md`.  
> **V2-23 P3 checkpoint — 2026-11-14:** Tightened world lifecycle preflight so import/export/reset/delete require the source world to be readable and inside the managed root; export also rejects online players, and inconsistent loaded/missing snapshots fail closed. Added focused tests, authored but not run. No world executor or filesystem mutation added. See `PLATINUMBRIDGE_V2_23_P3_MANAGED_ROOT_PREFLIGHT_2026-11-14.md`.  
> **V2-23 P2 checkpoint — 2026-11-14:** Added read-only preflight rules for world create/import/export/reset/delete. Destructive previews require an unloaded, empty, unclaimed, event-free, transaction-clean, unprotected world and a verified backup; Owner confirmation is explicitly required. No world executor or mutation was added. Tests authored but not run. See `PLATINUMBRIDGE_V2_23_P2_WORLD_LIFECYCLE_PREFLIGHT_2026-11-14.md`.  
> **V2-19 P4 checkpoint — 2026-11-14:** Added owner-initiated party leadership transfer through the Community Hub. The selected current member becomes owner, the former owner becomes officer, and all other roles are preserved. Added role-policy regression tests, authored but not run. See `PLATINUMBRIDGE_V2_19_P4_PARTY_LEADERSHIP_TRANSFER_2026-11-14.md`.  
> **V2-19 P3 checkpoint — 2026-11-14:** Added session-scoped private guild chat through the Community Hub. Party/guild channels are mutually exclusive; messages are sanitized and bounded, with mute/compose precedence and disconnect/leave cleanup. No cross-server chat or durable archive was added. See `PLATINUMBRIDGE_V2_19_P3_GUILD_CHAT_2026-11-14.md`.  
> **V2-17 P5 checkpoint — 2026-11-14:** Added a bounded, idempotent vanilla landmark discovery adapter for Nether Fortresses, Bastion Remnants, End Cities, End Gateways and Strongholds, plus a separate weekly Landmark Explorer challenge. Landmark markers and weekly challenge progress now share one profile commit; failed save/reward commits roll back all changed fields. Unknown/custom advancements are ignored. Rule tests authored but unrun; event/profile restart acceptance pending. See PLATINUMBRIDGE_V2_17_P5_VANILLA_LANDMARK_DISCOVERY_2026-11-14.md.
> **V2-19 P2 checkpoint — 2026-11-14:** Added session-scoped private party chat through the Community Hub, with plain-text sanitization, 300-character limit, mute/compose precedence and cleanup on party leave/disconnect. Policy tests authored but not run; guild chat and cross-server messaging remain separate work. See `PLATINUMBRIDGE_V2_19_P2_PARTY_CHAT_2026-11-14.md`.  
> **V2-17 P4 checkpoint — 2026-11-14:** Added opt-in, default-off Wither stewardship on the shared world-scoped boss ledger, ModuleContext-owned listener registration, read-only admin /platinum wither status, separate Dragon/Wither entity receipts and boss-specific diagnostic labels. Focused Wither tests are authored but unrun; vanilla skull/Nether Star drops and beacon crafting remain untouched. See PLATINUMBRIDGE_V2_17_P4_WITHER_STEWARDSHIP_2026-11-14.md.
> **V2-01H checkpoint — 2026-11-14:** MarketplaceService now audits committed listing creation, offer creation/decline, cancellation and payment settlement; staff reconciliation also isolates post-commit audit failure. The shared PostCommitAudit tests are authored but unrun; Marketplace integration tests and runtime recovery remain pending. See PLATINUMBRIDGE_V2_01H_MARKETPLACE_MUTATION_AUDIT_2026-11-14.md.
> **V2-23 P1 audit checkpoint — 2026-11-14:** Confirmed that world profiles are read-only policy labels for existing worlds, not world creation/reset/import/export support. Added a safe lifecycle implementation sequence and recorded the Owner decision gate for destructive reset/delete policy. No world operations were performed. See `PLATINUMBRIDGE_V2_23_P1_WORLD_LIFECYCLE_SOURCE_AUDIT_2026-11-14.md`.  
> **V2-24 P1 audit checkpoint — 2026-11-14:** Confirmed that typed server/network-player identities exist but no runtime proxy adapter, shared state transport or cross-server transaction authority is implemented. Recorded the proxy-target and shared-storage decisions required before network integration. No external dependencies or services added. See `PLATINUMBRIDGE_V2_24_P1_PROXY_BOUNDARY_SOURCE_AUDIT_2026-11-14.md`.  
> **V2-01G checkpoint — 2026-11-14:** Added a reusable post-commit audit isolation helper and applied it to admin balance, XP, level and ability mutations. The /platinum money route now checks Economy module readiness and records committed adjustments with transaction details. Four focused tests authored but not run. No build/CI/runtime/deployment/merge/release verification. See PLATINUMBRIDGE_V2_01G_POST_COMMIT_ADMIN_AUDIT_2026-11-14.md.
> **V2-17 P3 checkpoint — 2026-11-14:** Hardened the opt-in Dragon stewardship ledger: forced UTF-8 temporary snapshots, bounded/revalidated writes, atomic-only promotion and fail-closed handling when atomic replacement is unavailable. Added symlinked-temp regression coverage, authored but not run. No vanilla drop/reward behaviour changed. See `PLATINUMBRIDGE_V2_17_P3_DRAGON_LEDGER_ATOMICITY_2026-11-14.md`.  
> **V2-19 P1 checkpoint — 2026-11-14:** Added durable party owner/officer/member roles, owner-only rank management, officer invitations, deterministic leadership succession preserving remaining ranks, and Community Hub rank management. Policy tests authored but not run; service-level and runtime acceptance remain open. See `PLATINUMBRIDGE_V2_19_P1_PARTY_OFFICER_ROLES_2026-11-14.md`.  
> **V2-25 P1 checkpoint — 2026-11-14:** Consolidated the admin-panel-gated read-only `/platinum recovery` and `/platinum dragon status` routes. They expose unresolved operations and dragon stewardship without retry/refund/clear mutations. Staff reconciliation and wider operations tooling remain open. See `PLATINUMBRIDGE_V2_25_P1_READ_ONLY_STAFF_RECOVERY_2026-11-14.md`.  
> **V2-27 P1 checkpoint — 2026-11-14:** Recorded the source-declared Java 25 / Paper 26.1.2 build target, MockBukkit target, plugin metadata and outstanding release gates. No runtime/Bedrock compatibility is claimed; release remains NOT READY. No build/tests/JAR/CI/runtime/deployment/merge/release actions were performed. See `PLATINUMBRIDGE_V2_27_P1_RELEASE_COMPATIBILITY_SNAPSHOT_2026-11-14.md`.  
> **V2-26 P1 checkpoint — 2026-11-14:** Published `PlatinumBossDefeatedEvent` as an additive public extension contract and bumped `PlatinumApi.VERSION` to 1.1. API contract test and extension/API documentation updated. Tests not run. See `PLATINUMBRIDGE_V2_26_P1_PUBLIC_API_1_1_BOSS_EVENT_2026-11-14.md`.  
> **V2-22 P1 checkpoint — 2026-11-14:** EventDirectorStore now rotates backups through a forced, validated temporary snapshot and atomic promotion. Failed backup rotation aborts before primary replacement; unsupported atomic primary replacement fails closed. Symlink-path regression test authored but not run. See `PLATINUMBRIDGE_V2_22_P1_EVENT_DIRECTOR_BACKUP_ATOMICITY_2026-11-14.md`.  
> **V2-21 P1 checkpoint — 2026-11-14:** Added persistent UUID-based social blocks, Community Hub block/unblock flows and bilateral enforcement across friend requests, party/guild invitations, mail and teleport requests. Blocking removes friend links/requests and pending direct mail/teleport requests, but does not remove shared groups or disable reporting. Policy tests authored but not run. See `PLATINUMBRIDGE_V2_21_P1_SOCIAL_BLOCKS_2026-11-14.md`.  
> **V2-20 P1 checkpoint — 2026-11-14:** PropertyDataStore now rotates a valid primary through a forced, validated temporary backup and atomic promotion. Unsafe/symlinked backup-temp paths fail closed; existing recovery-from-backup behaviour is preserved. Regression test authored but not run. See `PLATINUMBRIDGE_V2_20_P1_PROPERTY_BACKUP_ATOMICITY_2026-11-14.md`.  
> **V2-18 P2 checkpoint — 2026-11-14:** Marketplace now refuses new settlements unless the active economy provider supports durable transfer receipts. Recovery leaves SETTLING listings reserved for manual review when payment outcome cannot be proven; exact durable receipt still decides complete versus restore. Rule tests authored but not run. See `PLATINUMBRIDGE_V2_18_P2_MARKETPLACE_PAYMENT_RECEIPT_GATE_2026-11-14.md`.  
> **V2-18 P1 audit correction — 2026-11-14:** Deeper review confirmed Marketplace markDelivered already calls Player.saveData() before the durable mailbox receipt is committed. Removed the redundant extra save; no lasting behaviour change. Runtime crash-window acceptance remains open. See `PLATINUMBRIDGE_V2_18_P1_MARKETPLACE_PARCEL_DURABILITY_2026-11-14.md`.  
> **V2-18 P1 checkpoint — 2026-11-14:** Fixed Marketplace Mailbox delivery ordering: parcel item receives its persistent delivery marker, enters inventory, player data is explicitly saved, and only then is the mailbox receipt marked delivered. Restart recovery can therefore recognise an already-saved parcel without inserting a duplicate. Runtime crash-window acceptance remains open. See `PLATINUMBRIDGE_V2_18_P1_MARKETPLACE_PARCEL_DURABILITY_2026-11-14.md`.  
> **V2-17 P2 refinement — 2026-11-14:** Added admin-panel-gated, read-only `/platinum dragon status [world-uuid]` with audit logging. It exposes the current world-scoped stewardship record without mutating it.  
> **V2-17 P2 checkpoint — 2026-11-14:** Added opt-in `core.endgame.dragon.enabled` (default off), a world-scoped Dragon Stewardship ledger, and a listener for committed boss-defeat snapshots. First/repeat dragon defeats are counted by world UUID; each dragon entity UUID is retained as a duplicate receipt. Bounded/corrupt/unsafe storage fails closed and issues no rewards. Tests authored but not run. Vanilla dragon drops, egg, XP, gateways and terrain remain untouched. See `PLATINUMBRIDGE_V2_17_P2_DRAGON_STEWARDSHIP_2026-11-14.md`.  
> **V2-17 P1 checkpoint — 2026-11-14:** Added immutable `PlatinumBossDefeatedEvent` with boss type, entity/world identity and bounded contribution snapshot. It fires only after Encounter Director completion commits; existing boss XP/loot remains unchanged. Contract tests authored but not run. See `PLATINUMBRIDGE_V2_17_P1_BOSS_DEFEAT_EVENT_2026-11-14.md`.  
> **V2-17 P1 checkpoint — 2026-11-14:** Added immutable `PlatinumBossDefeatedEvent` with boss type, entity/world identity and bounded contribution snapshot. It fires only after Encounter Director completion commits; existing boss XP/loot remains unchanged. Contract tests authored but not run. See `PLATINUMBRIDGE_V2_17_P1_BOSS_DEFEAT_EVENT_2026-11-14.md`.  
> **V2-03G checkpoint — 2026-11-14:** Added `/platinum recovery [all|forge|guildbank]`, a read-only admin-panel-gated view of unresolved Forge and Guild Bank operations. Journal-unavailable states are explicit; no retry/refund/clear action is exposed. See `PLATINUMBRIDGE_V2_03G_READ_ONLY_RECOVERY_INSPECTION_2026-11-14.md`.  
> **V2-03F checkpoint — 2026-11-14:** Guild Bank menu and command paths now share durable per-member/guild request IDs, explicit confirmation, saved receipts and exact economy transfer reconciliation. Reconnects reuse the same request ID; ambiguous provider outcomes enter MANUAL_REVIEW. Removed direct transfer bypass methods. Added journal tests, authored but not run. See `PLATINUMBRIDGE_V2_03F_GUILD_BANK_DURABLE_REQUEST_RECEIPTS_2026-11-14.md`.  
> **V2-03F checkpoint — 2026-11-14:** Guild Bank now uses durable per-member/guild request IDs, a confirm/receipt flow and exact economy transfer receipt reconciliation. Reconnects reuse the same request ID; unresolved provider outcomes enter MANUAL_REVIEW and cannot be retried by players. Added journal tests, authored but not run. See `PLATINUMBRIDGE_V2_03F_GUILD_BANK_DURABLE_REQUEST_RECEIPTS_2026-11-14.md`.  
> **V2-03E checkpoint — 2026-11-14:** Added a durable, bounded Forge operation/compensation journal with PREPARED → DEBITED → COMMITTING → COMMITTED and COMPENSATION_PENDING → REFUNDED / MANUAL_REVIEW paths. Unresolved records block further Forge upgrades; no automatic refund is issued while Bukkit inventory persistence is uncertain. Added journal tests, authored but not run. See `PLATINUMBRIDGE_V2_03E_FORGE_COMPENSATION_JOURNAL_2026-11-14.md`.  
> **V2-03E safety refinement — 2026-11-14:** Forge compensation is now left in durable `COMPENSATION_PENDING` for staff review; no automatic refund is issued, because Bukkit inventory persistence cannot be proven across a crash. Paid Forge remains blocked until unresolved operations are reconciled.  
> **V2-03E checkpoint — 2026-11-14:** Added a durable, bounded Forge operation/compensation journal with PREPARED → DEBITED → COMMITTING → COMMITTED and COMPENSATION_PENDING → REFUNDED / MANUAL_REVIEW paths. Unresolved records block further Forge upgrades; restart recovery does not auto-refund ambiguous inventory state. Added journal tests, authored but not run. See `PLATINUMBRIDGE_V2_03E_FORGE_COMPENSATION_JOURNAL_2026-11-14.md`.  
> **V2-01F checkpoint — 2026-11-14:** Admin/RPG menu configuration changes now share success-audit recording. Combat settings were routed through the transactional save helper; Survival setting changes record audit only after config persistence and recipe refresh succeed. Existing rollback behaviour retained. Source-only, unverified. See `PLATINUMBRIDGE_V2_01F_ADMIN_MENU_CONFIGURATION_AUDIT_2026-11-14.md`.  
> **V2-01E checkpoint — 2026-11-14:** Focused command-route review found and fixed two audit/readiness gaps: staff medical supply issuance now checks Survival module readiness and records a success audit event; denied moderation capability checks now record permission-denied audit events. Changes are source-only and unverified. See `PLATINUMBRIDGE_V2_01E_COMMAND_SECURITY_AUDIT_SLICE_1_2026-11-14.md`.  
> **V2-01D checkpoint — 2026-11-14:** Audited the 29 registered built-in NPC actions. Each action ID and permission maps to a matching `CapabilityService` capability. Added a whole-registration regression test; test authored only, not run. See `PLATINUMBRIDGE_V2_01D_NPC_ACTION_AUTHORIZATION_CROSSWALK_2026-11-14.md`.  
> **V2-01C checkpoint — 2026-11-14:** Added a whole-registry regression test ensuring all 67 standard capabilities map to permission nodes declared in `plugin.yml`. Static comparison found 46 distinct mapped nodes, all declared; the extra descriptor node is the moderator parent role. Test authored only, not run. Detailed scope and remaining action-route audit: `PLATINUMBRIDGE_V2_01C_CAPABILITY_DESCRIPTOR_CONSISTENCY_2026-11-14.md`.  
> **Source-only boundary unchanged:** no tests/builds/compilation/CI/JAR/Paper/client/server/MineKeep/deployment/merge/release operations. Active branch `feature/standalone-core`; `master` remains legacy/reference.

> **V2-01F checkpoint — 2026-11-14:** Admin/RPG menu configuration changes now share success-audit recording. Combat settings were routed through the transactional save helper; Survival setting changes record audit only after config persistence and recipe refresh succeed. Existing rollback behaviour retained. Source-only, unverified. See `PLATINUMBRIDGE_V2_01F_ADMIN_MENU_CONFIGURATION_AUDIT_2026-11-14.md`.  
> **V2-01E checkpoint — 2026-11-14:** Focused command-route review found and fixed two audit/readiness gaps: staff medical supply issuance now checks Survival module readiness and records a success audit event; denied moderation capability checks now record permission-denied audit events. Changes are source-only and unverified. See `PLATINUMBRIDGE_V2_01E_COMMAND_SECURITY_AUDIT_SLICE_1_2026-11-14.md`.  
> **V2-01D checkpoint — 2026-11-14:** Audited the 29 registered built-in NPC actions. Each action ID and permission maps to a matching `CapabilityService` capability. Added a whole-registration regression test; test authored only, not run. See `PLATINUMBRIDGE_V2_01D_NPC_ACTION_AUTHORIZATION_CROSSWALK_2026-11-14.md`.  
> **V2-01C checkpoint — 2026-11-14:** Added a whole-registry regression test ensuring all 67 standard capabilities map to permission nodes declared in `plugin.yml`. Static comparison found 46 distinct mapped nodes, all declared; the extra descriptor node is the moderator parent role. Test authored only, not run. Detailed scope and remaining action-route audit: `PLATINUMBRIDGE_V2_01C_CAPABILITY_DESCRIPTOR_CONSISTENCY_2026-11-14.md`.  
> **Source-only boundary unchanged:** no tests/builds/compilation/CI/JAR/Paper/client/server/MineKeep/deployment/merge/release operations. Active branch `feature/standalone-core`; `master` remains legacy/reference.

> **V2-01E checkpoint — 2026-11-14:** Focused command-route review found and fixed two audit/readiness gaps: staff medical supply issuance now checks Survival module readiness and records a success audit event; denied moderation capability checks now record permission-denied audit events. Changes are source-only and unverified. See `PLATINUMBRIDGE_V2_01E_COMMAND_SECURITY_AUDIT_SLICE_1_2026-11-14.md`.  
> **V2-01D checkpoint — 2026-11-14:** Audited the 29 registered built-in NPC actions. Each action ID and permission maps to a matching `CapabilityService` capability. Added a whole-registration regression test; test authored only, not run. See `PLATINUMBRIDGE_V2_01D_NPC_ACTION_AUTHORIZATION_CROSSWALK_2026-11-14.md`.  
> **V2-01C checkpoint — 2026-11-14:** Added a whole-registry regression test ensuring all 67 standard capabilities map to permission nodes declared in `plugin.yml`. Static comparison found 46 distinct mapped nodes, all declared; the extra descriptor node is the moderator parent role. Test authored only, not run. Detailed scope and remaining action-route audit: `PLATINUMBRIDGE_V2_01C_CAPABILITY_DESCRIPTOR_CONSISTENCY_2026-11-14.md`.  
> **Source-only boundary unchanged:** no tests/builds/compilation/CI/JAR/Paper/client/server/MineKeep/deployment/merge/release operations. Active branch `feature/standalone-core`; `master` remains legacy/reference.

> **V2-01D checkpoint — 2026-11-14:** Audited the 29 registered built-in NPC actions. Each action ID and permission maps to a matching `CapabilityService` capability. Added a whole-registration regression test; test authored only, not run. See `PLATINUMBRIDGE_V2_01D_NPC_ACTION_AUTHORIZATION_CROSSWALK_2026-11-14.md`.  
> **V2-01C checkpoint — 2026-11-14:** Added a whole-registry regression test ensuring all 67 standard capabilities map to permission nodes declared in `plugin.yml`. Static comparison found 46 distinct mapped nodes, all declared; the extra descriptor node is the moderator parent role. Test authored only, not run. Detailed scope and remaining action-route audit: `PLATINUMBRIDGE_V2_01C_CAPABILITY_DESCRIPTOR_CONSISTENCY_2026-11-14.md`.  
> **Source-only boundary unchanged:** no tests/builds/compilation/CI/JAR/Paper/client/server/MineKeep/deployment/merge/release operations. Active branch `feature/standalone-core`; `master` remains legacy/reference.

> **V2-01C checkpoint — 2026-11-14:** Added a whole-registry regression test ensuring all 67 standard capabilities map to permission nodes declared in `plugin.yml`. Static comparison found 46 distinct mapped nodes, all declared; the extra descriptor node is the moderator parent role. Test authored only, not run. Detailed scope and remaining action-route audit: `PLATINUMBRIDGE_V2_01C_CAPABILITY_DESCRIPTOR_CONSISTENCY_2026-11-14.md`.  
> **Source-only boundary unchanged:** no tests/builds/compilation/CI/JAR/Paper/client/server/MineKeep/deployment/merge/release operations. Active branch `feature/standalone-core`; `master` remains legacy/reference.

> **V2-13 P4-03 checkpoint — 2026-11-13:** Mob rank selection now validates finite individual weights and a total probability budget of 100%; malformed/overcommitted weights fail closed to Common. Existing configured weights and stored rank identities are unchanged. Tests authored only. See `PLATINUMBRIDGE_V2_13_BATCH_P4_03_MOB_RANK_WEIGHT_SAFETY_2026-11-13.md`.  
> **Source-only boundary unchanged:** no tests/builds/compilation/CI/JAR/Paper/client/server/MineKeep/deployment/merge/release operations. Active branch `feature/standalone-core`; `master` remains legacy/reference.

> **V2-16 P5-01 checkpoint — 2026-11-13:** Dungeon run join/leave/start/fail/expiry now enforce monotonic timestamps; joining updates the run timestamp, and expiry cannot be converted into a rewardable failure. Tests authored only. See `PLATINUMBRIDGE_V2_16_BATCH_P5_01_DUNGEON_LIFECYCLE_SAFETY_2026-11-13.md`.  
> **V2-15 P5-01 checkpoint — 2026-11-13:** Teleport destination guards fail closed on provider exceptions; transfer/callback exceptions are isolated; optional HUD failure cannot strand the countdown. Atlas waypoint loads are now staged and fully validated before replacing in-memory state, with missing/non-numeric coordinates rejected. Tests authored only. See `PLATINUMBRIDGE_V2_15_BATCH_P5_01_TRAVEL_AND_ATLAS_SAFETY_2026-11-13.md`.  
> **V2-14 P5-01 checkpoint — 2026-11-13:** Expired guide dialogue no longer consumes a normal chat message; expiry is checked before interpreting the response. See `PLATINUMBRIDGE_V2_14_BATCH_P5_01_DIALOGUE_EXPIRY_SAFETY_2026-11-13.md`.  
> **Source-only boundary unchanged:** no tests/builds/compilation/CI/JAR/Paper/client/server/MineKeep/deployment/merge/release operations. Active branch `feature/standalone-core`; `master` remains legacy/reference.

> **V2-12 P4-02 checkpoint — 2026-11-13:** Active profession identity now uses a stable deterministic ID instead of the sorted-catalogue index. Added a one-time migration using the exact historical 13-profession order, preserving existing active jobs and XP. Tests authored only. See `PLATINUMBRIDGE_V2_12_BATCH_P4_02_STABLE_PROFESSION_IDENTITY_2026-11-13.md`.  
> **V2-11 P4-01 checkpoint — 2026-11-13:** Survival stamina eligibility now clamps stored stamina to the existing 0–100 range before action-cost checks; invalid values fail closed. No stamina balance values changed. Tests authored only. See `PLATINUMBRIDGE_V2_11_BATCH_P4_01_STAMINA_SAFETY_2026-11-13.md`.  
> **V2-10 P3-02 checkpoint — 2026-11-13:** Built-in Platinum Sword and Grappling Hook definitions now carry canonical schema-v2 display names and classification tags while preserving legacy IDs. No combat/rarity/durability balance was invented. Tests authored only. See `PLATINUMBRIDGE_V2_10_BATCH_P3_02_CANONICAL_ITEM_DEFINITIONS_2026-11-13.md`.  
> **Source-only boundary unchanged:** no tests/builds/compilation/CI/JAR/Paper/client/server/MineKeep/deployment/merge/release operations. Active branch `feature/standalone-core`; `master` remains legacy/reference.

> **V2-09 P3-01 checkpoint — 2026-11-13:** Ability cooldowns now use overflow-safe monotonic deadlines and reject unrepresentable durations. CombatService caches its immutable ordered modifier pipeline between registration changes. No damage/ability balance or derived-stat effects were changed. Tests authored only. See `PLATINUMBRIDGE_V2_09_BATCH_P3_01_COMBAT_ABILITY_SAFETY_2026-11-13.md`.  
> **V2-08 P2-03 checkpoint — 2026-11-13:** Added validated per-skill definitions, optional per-skill XP curves/caps, display/category metadata, linked-attribute and known reward-source metadata; retained existing skill IDs/counters/shared-curve defaults. Updated skill UI and fixed final-slot click mapping. Current UI capacity is 12 and larger catalogues fail closed pending pagination. Tests authored only. See `PLATINUMBRIDGE_V2_08_BATCH_P2_03_CONFIGURABLE_SKILL_CATALOGUE_2026-11-13.md`.  
> **Source-only boundary unchanged:** no tests/builds/compilation/CI/JAR/Paper/client/server/MineKeep/deployment/merge/release operations. Active branch `feature/standalone-core`; `master` remains legacy/reference.

> **V2-08 P2-02 checkpoint — 2026-11-13:** Added the canonical read-only `CharacterStatProvider` over existing CharacterBuildService formulas, with typed units, immutable snapshots and a disabled-feature no-bonus state. Character Build menu now consumes the shared provider. Leaderboard totals now use the live configured skill/profession catalogues; Woodcutter was added to the 13-profession default total. Tests authored only. See `PLATINUMBRIDGE_V2_08_BATCH_P2_02_CHARACTER_STAT_PROVIDER_2026-11-13.md`.  
> **V2-07B21 checkpoint — 2026-11-13:** Added an owner-only guided setup draft: profile → spawn mode → respawn mode → read-only preview. Sessions are memory-only, UUID-bound and expire after 15 minutes. Preview reuses the existing preset and spawn validators; individual approvals and the protected apply transaction remain separate. No new config/world/module apply routes. Tests authored only. See `PLATINUMBRIDGE_V2_07_BATCH_B21_GUIDED_OWNER_SETUP_WIZARD_2026-11-13.md`.  
> **Source-only boundary unchanged:** no tests/builds/compilation/CI/JAR/Paper/client/server/MineKeep/deployment/merge/release operations. Active branch `feature/standalone-core`; `master` remains legacy/reference.

> **V2-03D checkpoint — 2026-11-13:** Store-specific recovery acceptance matrix completed across profiles, economy, marketplace, shop, trade, Guild Bank, Forge, properties, community/mail and profile rewards. Forge refund identity now uses a typed deterministic compensation TransactionId, with source tests authored. Known gaps remain: no durable Forge compensation journal and no Guild Bank request/receipt identity across reconnects. Service-level Bukkit inventory/world fault injection and all test/build/runtime verification remain pending. See `PLATINUMBRIDGE_V2_03_BATCH_D_STORE_RECOVERY_ACCEPTANCE_2026-11-13.md`. Next phase: V2-04 shared permissions, events, API and configuration.

> **V2-02C2 / C3 source checkpoint — 2026-11-13:** Server-profile presets now cover Survival/SMP, RPG, Town & Community, Minigames, Hardcore, Prison, Skyblock/OneBlock, Creative and Custom. `/platinum setup preview` includes read-only module recommendations, dependency/readiness impacts, current feature states, world ownership assumptions, menu effects, unsupported capabilities and a deterministic fingerprint. No setup apply path was expanded. Module resource ownership review covered all 35 registered module entry points; two direct scheduler escapes were fixed (HUD join callback and Survival medical treatment) by routing them through `ModuleContext`. Tests are authored, not run. See `PLATINUMBRIDGE_V2_02_BATCH_C2_SERVER_PROFILE_PRESETS_2026-11-13.md` and `PLATINUMBRIDGE_V2_02_BATCH_C3_MODULE_RESOURCE_OWNERSHIP_2026-11-13.md`. **V2-02D module-feature adoption is COMPLETE:** 90 stable feature IDs across 21 feature-owning modules are registered/migrated; all 35 module entry points have been reviewed. Fourteen modules expose only module switches or tuning values in their entry points; bootstrap-owned systems remain outside the module registry by design. See `PLATINUMBRIDGE_V2_02_BATCH_D_FEATURE_LEVEL_ADOPTION_2026-11-13.md`. **Next: V2-03D persistence/recovery acceptance design.** Deeper nested-service ownership tracing, runtime fault injection and Java/Bedrock acceptance remain open. Source-only restrictions unchanged.

> **V2-01B exit — 2026-11-13:** Source-level feature-row reconciliation is COMPLETE for all 30 V2 feature-register families. The family crosswalk records source/module, configuration gates, player/staff routes, capability boundaries, durable state, representative test-source anchors and limitations. Static inventory now matches across 35 bootstrap registrations, 35 config switches and 35 expected-default test rows; 47 permission nodes / 67 named capabilities are cross-referenced. Three source corrections in this pass: remove excluded 5 Sleeves menu/command routes while preserving prototype data; explicitly declare Population module default; add Equipment Mastery to module-default test map; plus a clean optional Profession→Economy payout guard and unrun source test. See `PLATINUMBRIDGE_V2_01B_FEATURE_RECONCILIATION_2026-11-13.md`, `PLATINUMBRIDGE_V2_01B_FEATURE_CROSSWALK_2026-11-13.md` and `PLATINUMBRIDGE_V2_01B_MODULE_DEPENDENCY_RECHECK_2026-11-13.md`. **Next batch: V2-02C2 — server-profile preset model and read-only preview.** Broader V2-01 action-level/resource/runtime/Java-Bedrock audit remains open. Source-only restrictions unchanged; no tests/builds/CI/JAR/runtime/server/deployment/merge/release performed.

> **V2-01B family crosswalk added — 2026-11-13:** Added `PLATINUMBRIDGE_V2_01B_FEATURE_CROSSWALK_2026-11-13.md`, mapping all 30 V2 feature families to current owner modules, primary configuration gates, player/staff routes, durable state and representative test-source anchors. Linked the current CORE-05/06/07/08/11/12 evidence and refreshed historical V2-01 Part 3/5 notes to distinguish their 2026-11-12 snapshot from the active branch. This remains a family-level crosswalk, not a claim that all nested features or test assertions are audited. **V2-01B remains IN PROGRESS.** No tests/builds/CI/runtime/server actions were performed.

> **V2-01B progress — 2026-11-13:** Active-branch source reconciliation has continued. Added [Source Package Evidence Index](PLATINUMBRIDGE_V2_01B_SOURCE_PACKAGE_EVIDENCE_2026-11-13.md), corrected the inventory to 35 registered modules / 35 explicit module switches / 47 declared permission nodes, removed the held 5 Sleeves player-menu/developer-menu/`/platinum sleeves` routes while preserving prototype code and stored profile fields, and added the missing explicit `core.modules.population.enabled: true` default plus its configuration test row. Refreshed [Menu Action Matrix](MENU_ACTION_MATRIX.md) and linked CORE-05/06/07/08/11/12 cross-cutting evidence into V2-01B. **Tests remain unrun; no build, CI, JAR, runtime, Java/Bedrock client or live-server action was performed.** V2-01B is still IN PROGRESS; detailed per-feature config/route/capability/persistence/test/compatibility mapping remains open. Latest source checkpoint before this handover update: `c5b128850a5bbf997f73202b25a305bfde35b02f`.

> **V2 source programme resumed — 2026-11-13:** Owner instruction: proceed from V2-01 through V2-27 without routine pauses, stopping only for a genuine Owner decision or necessary user verification. Active branch: `feature/standalone-core`; source head before this documentation update: `e93c3ced9919c9bd341897845990b44983906bb1`. Current batch: **V2-01B — feature-row and evidence reconciliation (IN PROGRESS)**. The active-branch inventory was rechecked: 35 registered modules and 47 declared `platinum.*` permission nodes; see `PLATINUMBRIDGE_V2_01B_FEATURE_RECONCILIATION_2026-11-13.md`. Work boundary remains source/docs only: tests may be authored but not run; no build, compilation, CI, JAR, Paper runtime, Java/Bedrock client, MineKeep/live server, deployment, merge or release.

> **CORE-12 closeout — 2026-11-13:** Declared Paper API 26.1.2 / Java 25 target and release evidence/compatibility gates documented in `docs/CORE_12_RELEASE_EVIDENCE_COMPATIBILITY_MATRIX_2026-11-13.md`. Bedrock remains UNKNOWN without an optional provider; no Geyser/Floodgate adapter or Java/Bedrock acceptance is claimed. Release remains NOT READY; builds/tests/CI/JAR/server/client verification were not run. CORE-05 through CORE-12 source/documentation pass is now closed.
> **CORE-11 closeout — 2026-11-13:** Public API v1.0, four wired Bukkit events, legacy RewardProvider boundary and canonical content contract reviewed/documented in `docs/CORE_11_PUBLIC_API_CONTENT_EXTENSION_CONTRACT_2026-11-13.md`. Hardened content schema ceiling, YAML directory/file bounds and symlink checks; froze the content registry after startup and added source tests (not run). Separate API-only artifact and third-party/Java-Bedrock compatibility acceptance remain open. CORE-12 is next.
> **CORE-10 closeout — 2026-11-13:** Added optional six-step player onboarding with persisted progress and status/complete/skip/resume commands. Added bounded same-UUID profile export/import; export is server-side, import is staff-only and requires the target offline/unloaded, validates UUID/schema and preserves the existing primary as backup. Setup recovery remains the CORE-09 journal workflow. See `docs/CORE_10_ONBOARDING_PROFILE_TRANSFER_RECOVERY_2026-11-13.md`. Tests authored, not run. CORE-11 is next.
> **CORE-09 closeout — 2026-11-13:** Read-only setup preview, per-setting owner approvals, 15-minute expiry, readiness gate, durable journal, backup fingerprints and recovery block were source-reviewed and documented in `docs/CORE_09_SERVER_SETUP_PREVIEW_AND_APPROVAL_2026-11-13.md`. Hardened approval storage against symlinked parent directories and added an authored test (not run). Current profile names remain descriptive; only the explicit spawn/respawn allowlist is proposed. Wizard polish/runtime acceptance pending. CORE-10 is next.
> **CORE-08 closeout — 2026-11-13:** UI/HUD ownership, inventory safety and accessibility foundations reviewed; added a bounded client-locale MessageCatalog with English fallback and migrated category tabs/close-menu labels. Added locale/placeholder test source (not run). See `docs/CORE_08_UI_ACCESSIBILITY_LOCALIZATION_2026-11-13.md`. Full translation coverage and client acceptance remain pending. CORE-09 is next.
> **CORE-07 closeout — 2026-11-13:** Configuration transaction policy reviewed and documented in `docs/CORE_07_CONFIGURATION_TRANSACTION_POLICY_2026-11-13.md`. AtomicConfigStore now fails closed without atomic moves, and ConfigurationEngine's save path uses validated atomic storage. Existing preview, changed-path, restart-required and protected setup reload boundaries remain intact. Runtime apply/rollback acceptance pending; no tests/builds run. CORE-08 is next.
> **CORE-06 closeout — 2026-11-13:** Command/menu/NPC/property capability cross-reference completed and documented in `docs/CORE_06_PERMISSION_CAPABILITY_MATRIX_2026-11-13.md`. The 67 named capabilities cover every individual permission node in the descriptor; the moderator parent is an explicit five-child composite. Added plugin.yml permission coverage and 29 built-in NPC action coverage tests (not run). Third-party adapter inspection remains read-only; no provider is trusted to grant Platinum permissions. Real permission-group and protection-provider acceptance remains pending. CORE-07 is next.
> **CORE-05 closeout — 2026-11-13:** Store-by-store persistence/recovery matrix completed in `docs/CORE_05_PERSISTENCE_RECOVERY_MATRIX_2026-11-13.md`. Profile, property and Living Population identity snapshots now force temporary-file contents before atomic replacement; non-atomic fallbacks were removed from profile, property, community, marketplace, shop and Living Population identity stores. Existing extraction/setup/tombstone/inventory/life-state paths already fail closed. Cross-store exactly-once is not claimed; Guild Bank durable retry identity, Forge compensation recovery and audit logger's 20-tick queue durability remain explicitly documented. Fault-injection/restart/runtime acceptance remains pending; no tests/builds run. CORE-06 is next.
> **Repository cleanup audit closeout — 2026-11-13:** The sole active development branch is `feature/standalone-core`; do not create more branches. `master` remains a preserved legacy/reference branch. The branch comparison found only a separate tombstone foundation and its tests/progress note among master-only changed files; the integrated active tombstone service remains authoritative. Two hardening corrections were selectively ported: malformed marker PDC values remain protected, and tombstone replacement fails closed when atomic move is unsupported. No other missing master-only gameplay system was identified. CORE-04 is already implemented; CORE-05 remains the next core slice, focused on the outstanding cross-store persistence/recovery matrix (not repeating the audit-log work already completed). Source-only restrictions remain in force; no tests/builds/CI/server/merge/deploy.
> **CORE-05 audit follow-up — 2026-11-13:** Audit append now repairs only an incomplete trailing line before retrying a failed append, preventing a partial tail from being followed by a new JSONL record. Added audit metadata bounds/redaction and oversized-action source tests. No tests were run.
> **CORE-09 server-profile preview review — 2026-11-13:** Existing preview-only Survival/RPG/Town & Community/Minigames/Custom profiles, explicit proposal builder, immutable plan fingerprints, individual owner approvals and 15-minute approval expiry are present. Readiness rechecks the latest snapshot and spawn constraints; no profile selection applies changes. User-facing onboarding polish remains open.
> **CORE-10–CORE-12 readiness:** Player onboarding/import-export and reversible first-run recovery remain open; Platinum API v1/content-definition foundations exist but extension compatibility acceptance remains open; release matrix and readiness evidence remain open. Current source-only restrictions prohibit builds/tests/CI/runtime verification.
> **V2 roadmap clarification — 2026-11-13:** The nine-phase view is only a summary. The approved Universal Modular Platform Master Plan has 23 catalogue domains (A–W), the Phases and Batches document has V2-00–V2-27 plus dependency sub-batches, and the Universal Feature Register tracks 30 feature families. The focused V1 readiness track supplements these documents; it does not shrink or replace them.
> **CORE-07 configuration transaction review — 2026-11-13:** Existing AtomicConfigStore validates and backs up config before atomic replacement; ConfigSaveTransaction preserves original/rollback failures; ConfigurationEngine offers read-only previews, refuses general changed-path reloads and limits protected setup reloads to an exact allowlist plus snapshot fingerprint. Existing source tests were not run.
> **CORE-08 inventory safety review — 2026-11-13:** Main menu protects its access item against dropping, hand swaps, clicks and storage; drag handling preserves the intentional sell-preview flow while blocking other menu inventory changes. Tombstone inventory clicks/drags are blocked and YAML remains authoritative. Accessibility/localization and broader UI acceptance remain open.
> **CORE-06 permission capability foundation — 2026-11-13:** Central CapabilityService now maps tombstone recovery review, VIP Ender Chest, World Atlas, the seven Living Population base nodes and all 29 built-in friendly-NPC action permissions. Grave/population command gates, VIP/Atlas menu gates, the admin-menu developer indicator and NPC interaction menu use central capability IDs. Added tests for dedicated-node mapping and isolation from moderator/other staff permissions; not run. Cross-reference of remaining command roots, menus, module listeners and third-party protection adapters remains open.
> **CORE-01 persistent-data compatibility expansion — 2026-11-13:** Extended the stable `platinum-core-v1` PDC helper to all additional identified key families: companions, vehicles, spawners, equipment mastery, mob profiles/behaviours, survival/event markers, population actions, encounters, dungeons, trades, spawn-village tools, property furniture, forge and shop markers. This keeps existing world/entity/item metadata readable under the `platinum-core` plugin descriptor. Added a focused helper test; not run.
> **Current working checkpoint — 2026-11-13:** Active source changes in this continuation are on `feature/standalone-core`. `master` was not changed, no branch was merged, and no deployment or server action was performed.
> **CMD-01 / CORE-01 — source complete, unverified:** `plugin.yml` now uses `name: platinum-core`; `/population`, `/grave` and `/tombstones` are registered; `/platinum:menu` is the preferred short alias; `/platinum-core:menu` is the plugin namespace; `/platinum-core-v1:menu` remains a compatibility alias. The old data folder is moved only when the new folder is absent/empty; if both contain data, startup fails closed and preserves both. Persistent data keys retain the legacy namespace to preserve item/NPC/world identity.
> **ER-01–ER-05 — source complete, unverified:** Emergency Respawn uses the confirmed menu flow; death drops are durably saved before vanilla drops are cleared; owner-only retrieval lasts exactly 10 minutes, then public access; tombstones never expire. A safe loaded chest marker has an adjacent sign showing player name/cause/date-time, and right-clicking either opens the tombstone view. Durable records are authoritative; ambiguous interrupted claims remain locked for manual review and are never auto-replayed. Feature gates default off.
> **CORE-04 feature readiness review — 2026-11-13:** Existing FeatureRegistry provides atomic feature registration, stable IDs, independent configuration gates, cross-module dependencies, cycle/missing-dependency blocking and immutable readiness snapshots with reasons. Existing tests cover these paths and were not run.
> **CORE-05 audit persistence hardening — 2026-11-13:** Added bounded JSONL segment storage (64 MiB/segment, 32 segments/day), record size bounds, path/symlink checks, forced append writes, caught-write rollback and startup repair of an incomplete final line. Audit record fields are capped. Added tests, not run. Audit records remain queued in memory for up to the 20-tick flush interval; this is not strict synchronous write-through durability.
> **CORE-03 module lifecycle hardening — 2026-11-13:** Existing dependency-ordered startup, isolated module failure, reverse-order shutdown and resource cleanup were reviewed. ModuleContext now registers listener cleanup before registration (covering partial registration failures), and scheduled tasks check a context-wide active gate so late callbacks cannot execute after context shutdown. Module state lookup safely accepts null/blank IDs. Existing source tests were not run. No builds/tests/CI/server changes.
> **ER-01–ER-05 follow-up hardening — 2026-11-13:** Added public tombstone discovery only after the fixed 10-minute owner-only window, with paginated owner/public lists (20 per page); recovery review remains read-only and exposes pending actor/item summaries. Added drag-insertion and fluid-flow protection, schema-version validation, and aggregate storage accounting across primary records, backups and interrupted temp files on load and every save. No expiry or automatic claim replay. Source only; no build/test/CI/server actions.
> **CMD-01 and CORE-01 identity migration — source complete, unverified — 2026-11-13:** `/population` is a direct root; `/grave` and `/tombstones` share the permanent tombstone handler; `/platinum:menu` is the preferred short alias; the plugin's automatic namespace is `/platinum-core:menu`; `/platinum-core-v1:menu` remains as a collision-checked compatibility alias. `plugin.yml` now names the plugin `platinum-core`. On next enable, the old data folder is moved intact only if the new folder is absent or empty; if both folders contain data, startup stops safely and leaves both untouched. All existing item, sleeve, NPC, menu and tombstone PDC keys retain the stable `platinum-core-v1` namespace. No builds/tests/CI/server/deployment actions.
> **V1 continuation direction — 2026-11-13:** The Owner wants V1 to continue through small, self-contained upgrades while preparing shared infrastructure/core systems for future expansion. The 28-batch V2 roadmap and 30-family feature register remain intact. The new [V1 Core and Expansion Readiness Track](V1_CORE_AND_EXPANSION_READINESS_TRACK_2026-11-13.md) maps the next infrastructure slices to existing V2 batches. Equipment Mastery, tree felling, safe vein mining and Woodcutter/Forager source must be reconciled as active-source work, not treated as abandoned archive items.
> **ER-01–ER-05 Emergency Respawn and Permanent Tombstones — source implementation checkpoint — 2026-11-13:** Added the confirmed Emergency Respawn player-menu flow; durable UUID-owned death records; save-before-clear death-drop capture; bounded YAML storage with atomic replacement/backup; safe loaded-chunk chest/sign markers; owner-only first 10 minutes and public access thereafter; permanent retention; tombstone view and per-stack/claim-all retrieval; protected markers; `/grave` and `/tombstones` commands; and a durable pending-claim state that locks ambiguous interrupted claims for manual review instead of replaying them. Feature gates default off. The chest is a visual marker and YAML is the sole item authority. Manual recovery is still operator-led; no automatic replay. Existing access-rule test source is present but was not run. No build/test/CI/server/deployment actions.

> **Roadmap correction — 2026-11-13:** Setup batches B1–B41 are source-complete: B1–B39 original setup sequence, B40 protected transaction executor, B41 final source/readiness audit. The wider V2 roadmap remains the authoritative Universal Platform Plan, phases/batches and 30-family feature register; the nine-phase summary is only a high-level index. Reconcile every previously requested upgrade into the main V1/V2 register; do not label owner-requested work as abandoned archive.
> **CP-03 companion management — source batch complete — 2026-11-13:** Closed the remaining source scope for owner-bound companion management: roster inspection, summon/stable/rename/release, FOLLOW/STAY/DEFEND stances, owner-defence response and safe line-of-sight attack orders are wired through commands and menus. Runtime acceptance remains deferred under the source-only instruction; no tests/builds/server changes.
>
> **LP-07 population configuration diagnostics — 2026-11-13:** Invalid configured NPC caps, tick budgets, spawn radius, respawn delay, gathering cooldown and movement speed now produce startup warnings and fall back to safe defaults. Missing settings remain quiet. Focused test source authored only; no tests/builds/server changes.
>
> **LP-04 respawn scheduling and bounded reconciliation — 2026-11-13:** Added a rotating bounded due-respawn page so each coordinator pass processes no more than the configured update cap without starving later due NPCs. Registered a primary-thread repeating task only behind the independent `respawning` feature gate. Unsafe/unloaded areas and ambiguous identities remain deferred or manual-review; exact-once world/entity persistence is not claimed. Test source authored only; no tests/builds/server changes.
>
> **CP-02 owner-scoped purchase history — 2026-11-13:** Added a read-only history query limited to the requesting owner's newest 21 transactions and a companion-menu page showing catalogue, status, in-game Platinum cost, UTC update time and receipt UUID. No other player's records are visible and no transaction controls are exposed. Test source authored only; no tests/builds/server changes.
>
> **LP-05 resource extraction recovery — 2026-11-13:** Added durable extraction transaction records/journal, receipt-backed inventory commits, guarded natural-resource block extraction, chunk-load reconciliation and safe restoration when an uncommitted extraction cannot be deposited. The module exposes the path behind the gathering gate and applies its cooldown and protection checks. Ambiguous block states remain for manual review; no automatic replay. Test source authored only. No tests/builds/server changes performed.

> **CP-02 friendly-NPC recruitment — 2026-11-13:** Added live-entity-bound recruitment actions for wolf and horse companions to friendly NPC service menus. The action context carries the clicked entity UUID; the population module resolves it without loading chunks and revalidates stable NPC identity, role and faction before dispatch. Both base interaction and action-specific permissions are checked. Recruitment records retry-safe, player-profile evidence keyed to the friendly NPC and grants a STABLED companion through the existing idempotent acquisition service; it never captures or transforms the NPC. A separate rescue encounter trigger remains open. Tests/builds not run.

> **LP-06 NPC service interaction menu — 2026-11-13:** Added a right-click service menu for registered Mannequins, enabled only by the interactions feature gate. It verifies the live role/faction markers against the durable NPC identity, requires the player's stable interact permission, displays only role-allowed actions for which the player has permission, and revalidates the NPC identity and menu owner before executing. The four current services are read-only guidance; no arbitrary commands, rewards or world mutations. Tests/builds not run.

> **LP-03 friendly/neutral solo roaming — 2026-11-13:** Added a separate coordinator for FRIENDLY and NEUTRAL inhabitants, deriving a deterministic four-point loop from each durable home anchor. It requires a matching durable identity/role/faction, rejects patrol membership, follows explicit ROAM schedule windows and shares the same loaded-entity movement adapter and per-tick budget as hostile patrols. Both coordinators remain caller-driven and dormant; no entity scanning, chunk loading or repeating task was enabled. Region-check exceptions now fail closed. Tests authored, not run.

> **CP-03 owner-commanded attack targets — 2026-11-13:** Added `/platinum companions attack <instance-uuid>` and an Attack Target button on active companion details. The command validates the caller's own active companion, ray-traces only a hostile mob within 16 blocks and line of sight, and checks both the configured Spawn Village safe region and owner property-claim permissions before setting the target. Claim/safe-zone lookup failures block the attack. This is a one-shot command; FOLLOW/STAY/DEFEND remain persistent stances. Tests authored, not run.

> **CP-02 companion marketplace source — 2026-11-13:** Added a bounded backup-protected purchase journal, strict purchase state machine, EconomyService-backed debit/refund workflow, purchase-linked stable ownership records, restart reconciliation on the owner's next join, and a two-step in-game catalogue purchase confirmation. It uses Platinum currency only; marketplace and prices remain disabled/unset by default. Ambiguous profile-save outcomes are held for a fresh-runtime reconciliation, never blindly refunded. Tests authored, not run. See [Living Population progress](V1_LIVING_POPULATION_PROGRESS_2026-11-13.md).

> **LP-07 read-only population diagnostics — 2026-11-13:** Added `/platinum population status`, protected by `platinum.population.debug`, plus declared stable view/interact/manage/spawn/remove/debug/admin and guide-action permissions in `plugin.yml`. The report shows stored identities, schedules, patrols, inventories, pending/review respawns, remaining tick allowance and feature gates; it clearly does not claim a live entity count and makes no changes. Tests/builds not run.

> **LP-04 due-respawn coordinator — 2026-11-13:** Added a separately gated coordinator that waits for an already-loaded home search area, checks for the same durable NPC UUID before spawning, uses the safe spawn planner, and removes a newly spawned entity if the life-state save fails. Conflicting entities move to manual review. The coordinator is exposed but not scheduled; Bukkit chunk persistence and YAML life-state persistence are not atomic, so exact-once spawn durability remains open. Tests authored, not run. See [Living Population progress](V1_LIVING_POPULATION_PROGRESS_2026-11-13.md).

> **LP-03 bounded patrol movement — 2026-11-13:** Added per-NPC patrol route cursors, a movement result summary and a bounded coordinator that verifies durable NPC identity, hostile role, scheduled PATROL action and one same-faction route before steering loaded Paper Mannequins. It shares the per-tick budget, stops scanning when exhausted, and never loads chunks. Exposed behind the roaming feature flag but deliberately not scheduled yet; friendly solo roaming and an efficient loaded-entity index remain. Tests authored, not run. See [Living Population progress](V1_LIVING_POPULATION_PROGRESS_2026-11-13.md).

> **LP-06 read-only guide services — 2026-11-13:** Added four bounded friendly guide actions (welcome, quests, exploration and dungeons), then wired the frozen registry into PopulationModule. Dispatch now requires the interactions feature gate and an exact match against the durable NPC identity directory. No arbitrary commands, world mutations, rewards, entity spawning or live interaction listener were enabled. Tests authored, not run. See [Living Population progress](V1_LIVING_POPULATION_PROGRESS_2026-11-13.md).

> **CP-02 evidence-gated companion acquisition — 2026-11-13:** Added source-specific proof checks against completed quest, achievement, exploration and event-participation profile flags; a durable one-use evidence ledger for trusted recruitment/rescue handlers; and an idempotent acquisition service with ownership limits and profile-save rollback. Direct roster creation is now package-scoped so normal callers use the verified grant service. Marketplace remains blocked pending its own EconomyService purchase/refund journal. Tests authored, not run. See [Living Population progress](V1_LIVING_POPULATION_PROGRESS_2026-11-13.md).

> **CP-03 companion stance controls — 2026-11-13:** Added persistent FOLLOW/STAY/DEFEND stance, owner-only command/menu controls, and a bounded loaded-entity response that lets nearby DEFEND companions target a hostile mob only after it successfully damages their owner. Cancelled damage does not trigger defence; no chunks are force-loaded. Tests authored, not run. See [Living Population progress](V1_LIVING_POPULATION_PROGRESS_2026-11-13.md).

> **CP-03 companion roster management — 2026-11-13:** Added read-only roster summaries, inspect/summon/stable/rename/release APIs and /platinum companions commands for catalogue, roster, inspect, summon, stable, rename and explicitly confirmed release. Stable ownership is separate from the single active slot; commands act only on the player's own roster and never force-load entity chunks. Existing sit/follow and item-based controls remain. Defend/attack stances and direct menu actions remain open. Tests authored, not run. See [Living Population progress](V1_LIVING_POPULATION_PROGRESS_2026-11-13.md).

> **LP-07 configuration/performance framework — 2026-11-13:** Added independent master/child feature switches (all child features default off), bounded runtime limits, a shared per-tick work budget and stable permission IDs. PopulationModule now loads these controls and only registers defeat capture when the master and combat gates are both enabled. Full admin diagnostics, metrics and final acceptance wiring remain open. Tests authored, not run. See [Living Population progress](V1_LIVING_POPULATION_PROGRESS_2026-11-13.md).

> **LP-06 action framework — 2026-11-13:** Added a bounded, freeze-before-use NPC action registry with player-only contexts, exact permission/action ID binding, role allowlists, optional owner checks, safe-zone/protected-target restrictions for world mutations, and fail-closed permission/handler results. The framework does not dispatch arbitrary commands or impersonate console. Built-in guide/banker/quest/recruiter handlers and menu integration remain open. Tests authored, not run. See [Living Population progress](V1_LIVING_POPULATION_PROGRESS_2026-11-13.md).

> **CP-02 companion acquisition foundation — 2026-11-13:** Added the wolf/cat/horse/parrot catalogue, approved acquisition-source model (recruitment, rescue, marketplace, achievement, quest, exploration, event), pure acquisition rules and durable owned/stabled roster registration for non-marketplace unlocks. Vanilla wild taming no longer auto-registers Platinum companions. The initial active limit is now one; stable ownership is separate. Marketplace prices remain unset and purchases are blocked until an EconomyService-backed transaction/refund/reconciliation flow exists. Player menus and verified unlock triggers remain open. Tests authored, not run. See [Living Population progress](V1_LIVING_POPULATION_PROGRESS_2026-11-13.md).

> **LP-05 inventory/gathering foundation — 2026-11-13:** Added bounded persisted NPC inventory snapshots, a fixed 42-slot carried/equipment layout, validated inventory storage, persist-before-publish deposits with stack merging/leftover reporting, and a conservative natural-resource gathering policy. Inventory storage is loaded by the dormant population module. No blocks are mined and no loot is dropped; crash-safe extraction/loot transactions must be built first. Tests authored only, not run. See [Living Population progress](V1_LIVING_POPULATION_PROGRESS_2026-11-13.md).

> **LP-04 combat/defeat source continuation — 2026-11-13:** Added role/faction-aware NPC combat decisions, safe-zone/protected-target blocks, no default player kill rewards or carried-inventory drops, and an opt-in death listener that persists defeat state while suppressing vanilla XP/drops. Added a safe loaded-home respawn planner that avoids nearby players/living entities and refuses unloaded-chunk proximity checks. `core.population.enabled` defaults off; the listener is not registered unless explicitly enabled. No respawn entity is spawned yet; transactional spawn reconciliation is still required to avoid duplicate NPCs across crash windows. Tests authored, not run. See [Living Population progress](V1_LIVING_POPULATION_PROGRESS_2026-11-13.md).

> **LP-04 NPC life-state foundation — 2026-11-13:** Added immutable ACTIVE/RESPAWN_PENDING/RECOVERY_REVIEW state, overflow-safe bounded respawn deadlines, death location/cause, backup-protected YAML persistence and a persist-before-publish directory. The directory validates stable NPC identity references and only exposes due pending records; review-required records never auto-respawn. PopulationModule loads the life-state store but does not spawn/respawn entities or register a death listener. Source tests authored, not run. LP-04 remains partial pending combat policy, death capture and safe loaded-home respawn coordination. See [Living Population progress](V1_LIVING_POPULATION_PROGRESS_2026-11-13.md).

> **LP-03 behaviour persistence continuation — 2026-11-13:** Added bounded, schema-versioned, backup-protected storage for NPC daily schedules and patrol groups, plus a validated behaviour directory. The directory requires NPC identities to load first, checks schedule actions against NPC roles, validates every patrol member/faction/world, and persists mutations before publishing them. PopulationModule now loads this data but remains dormant: no NPC spawn or AI loop was enabled. Source tests authored, not executed. LP-03 remains partial until a collision-aware movement adapter is available for the chosen entity representation. See [Living Population progress](V1_LIVING_POPULATION_PROGRESS_2026-11-13.md).

> **Owner instruction — source-only delivery (2026-11-13):** Continue implementation and documentation only. Do not run builds, compilation, unit tests, CI, server connections, installations, deployments or live configuration/data changes. For this phase, a batch is complete when its source implementation is finished; runtime verification is tracked separately and must not be attempted unless the Owner changes this instruction.

> **Living Population / Companion source progress — 2026-11-13:** LP-01 and LP-02 source are complete; LP-03 now has shared faction relations, daily NPC routines, bounded patrol-group and routine data models plus safe loaded-waypoint planning (group/schedule persistence and actual movement remain open) because Paper Mannequin is a `LivingEntity`, not a `Mob` with a public pathfinder. CP-01 source is complete: owner-bound roster recovery, delayed safe respawn, pre-lethal health snapshot, equipment/horse-inventory preservation and duplicate-drop prevention. These foundations also prepare V2 NPC-01 schedules/patrols, MOB-01 faction rules, PROF-01 gathering routines and settlement residents without duplicating the later service/economy systems. Population remains dormant and spawns no NPCs. See [phase progress](V1_LIVING_POPULATION_PROGRESS_2026-11-13.md). No builds, tests, CI, compilation, server operations, deployment or live changes under the Owner's source-only instruction.

> **Owner direction — Living Population and Companions phase started (2026-11-13):** Begin the new V1 phase covering player-like world NPC inhabitants and player-owned companions. The scope is split into ten batches (LP-01–LP-07 and CP-01–CP-03). Hostile NPCs roam in groups; neutral and friendly NPCs roam alone; NPCs are world-only with visible nametags and must not use player slots or appear in the tab list. They must participate in combat, gather real resources, retain inventory, drop eligible carried loot when hostile, and respawn at their home/camp. Companions are obtained by recruitment, rescue, in-game marketplace, achievements or exploration and are managed through Platinum menus with recoverable defeat. See [feature specification](V1_LIVING_POPULATION_AND_COMPANIONS_SPEC_2026-11-13.md) and [progress report](V1_LIVING_POPULATION_PROGRESS_2026-11-13.md). LP-02 identity and durable-storage source is complete on the isolated working branch; LP-01 entity/runtime source and all other gameplay batches remain open.


> **Owner direction — read-only tombstone information and standalone commands (2026-11-13):** Clarified that tombstone details are informational only: show owner/death details/location/status and item contents, with no redeem/withdraw/collect action. Actual item retrieval remains through the physical tombstone interaction under the existing protection and transaction rules. Recorded the owner-approved direction for short standalone root commands (for example `/admin`, `/moderate`, `/balance`, `/shop`, `/skills`, `/grave`, `/debug`) and future configurable NPC actions that invoke the same permission-checked Platinum handlers without privilege escalation or arbitrary command execution. See [V1 command register and NPC action standard](V1_COMMAND_REGISTER_AND_NPC_ACTIONS_2026-11-13.md). Documentation only; no command aliases, NPC interactions, build/tests, deployment or live-server changes performed.

> **Owner direction — V1 incremental expansion (2026-11-13):** Pause starting larger V2 feature batches. Continue improving Platinum Core V1 with small, self-contained features and reliability fixes before resuming larger V2 work. The next approved feature is Emergency Respawn and Permanent Tombstones; its owner-approved behaviour and acceptance checks are in [V1 feature specification](V1_EMERGENCY_RESPAWN_TOMBSTONES_SPEC_2026-11-13.md). This changes development priority, not the existing source history or release-readiness evidence. No deployment or live-server changes are authorised.

> **Working policy update — 2026-11-13:** The current source has been consolidated onto the default branch, `master`. Continue all normal work on `master`; do not create feature branches for ordinary batches. V1/V2 are roadmap stages, not separate long-lived branches.

> **V2-01B source reconciliation — 2026-11-13:** First pass completed for 30 feature families. Fixed duplicate profession-linked skill awards, optional reward-ledger null handling, missing mob-to-HUD dependency, missing skill-catalogue hook guard, enchanting leaderboard omission, missing profession menu slot, incorrect quest/vehicle XP wording and Forge tier integer overflow. See [V2-01B report](PLATINUMBRIDGE_V2_01B_FEATURE_RECONCILIATION_2026-11-13.md). Full sub-feature reconciliation and verification remain open.

> **V1/V2 closeout and branch reconciliation — 2026-11-13:** The active tracked source sequence B1–B41 is complete (41/41); historical original B1–B39 is complete (39/39); V2-08 B21–B41 is separately complete (21/21). V1 is the initial Platinum Survival product generation, not the entire numbered batch range. The main/default development branch is `master`. The consolidated working line was promoted to `master`, which is now the default branch. PR #1/#2/#7/#8/#9 were closed after useful content was integrated or superseded; PR #3/#4/#10 remain historical merged records. There are no open pull requests. The old working branch is no longer used for normal development. See [V1 Closeout and V2 Handover](V1_CLOSEOUT_AND_V2_HANDOVER_2026-11-13.md). Next: finish V2-01B — feature-row and evidence reconciliation; V2-02C2 follows only after the audit exit criteria are met.

> **V2-08B41 — final source/readiness audit (2026-11-13):** Audited B21–B40 against the protected execution acceptance criteria. Confirmed B29/B40 source wiring is complete; documented remaining audit integrity/cross-process locking, parent-directory durability, backup retention, stale-temp and manual recovery limitations for V2-25/V2-27. No builds/tests/CI/runtime/client checks, merge, release, deployment or live changes. V2-08 source sequence B21–B41 is 21/21 complete; operational verification remains open. See [B41](PLATINUMBRIDGE_V2_08_BATCH_B41_FINAL_SOURCE_READINESS_AUDIT_2026-11-13.md).

> **V2 roadmap rebaseline — post-setup upgrade work (2026-11-13):** The original B1–B39 source backlog is complete; V2-08 B40 (protected transaction executor) and B41 (final source/readiness audit) are also complete, closing the V2-08 source sequence B21–B41 (21/21) and the active tracked source sequence B1–B41 (41/41). The next feature work follows the already Owner-approved V2 Universal Platform Plan, now rebaselined in [Post-setup V2 upgrade roadmap](PLATINUMBRIDGE_V2_POST_SETUP_UPGRADE_ROADMAP_2026-11-13.md). Canonical phase plan updated; feature register now reflects V2-01 Parts 1–9 consolidated while individual feature-row reconciliation remains open. Next planned source batch: **V2-01B — feature-row and evidence reconciliation**; V2-02C2 follows only after V2-01B exits. No builds/tests/CI/runtime/client verification or live changes; The 5 Sleeves and deferred companion/mount/vehicle expansion remain excluded/on hold.

> **V2-08B29 — protected owner execution implementation (2026-11-13):** Completed the previously blocked source integration. Added strict exact-byte YAML parse/serialize, durable versioned transaction journal with startup classification and independent backup verification, setup-allowlist-scoped primary-thread reload, live safe-spawn checks, one orchestrator for owner/approval/backup/final-gate/atomic-save/runtime-verify/rollback/audit, configured-owner-only `/platinum setup apply`, and read-only `/platinum setup journal`. Added codec and journal tests; authored only, not run. No build/Gradle/test/CI/Paper/Java/Bedrock runtime or live-server verification; no config, permission, player-data, merge, release or deployment action. Original source roadmap is now 39/39 batches complete (100%); verification and release acceptance remain open. See [B29 implementation](PLATINUMBRIDGE_V2_08_BATCH_B29_PROTECTED_EXECUTION_IMPLEMENTATION_2026-11-13.md) and [V2-08 progress](V2_08_PROGRESS.md).

> **V2-08B39 — focused category-routing tests (2026-11-13):** Extracted B38 availability decisions into pure `CategoryMenuAvailability` and wired `PlatinumMenu` to pass live module/configuration/trading/permission state. Added focused tests for all guarded slots, disabled modules, spawn gates, trading blockers, economy dependencies, VIP/developer permissions, unrelated slots and invalid inputs. Confirmed referenced capability IDs exist. Tests authored only and not run; no build/CI/Paper/client checks, config/permissions/player-data/live-server changes, merge, release or deployment. B39 closes the B38 routing-test source task. B29 protected execution is now wired in source; `/platinum setup apply` exists but must not be used on a live server until the consolidated owner verification pass succeeds. See [B39 routing tests](PLATINUMBRIDGE_V2_08_BATCH_B39_CATEGORY_ROUTING_TESTS_2026-11-13.md).

> **V2-08B38 — defensive category-menu routing (2026-11-13):** Updated `PlatinumMenu.handleCategoryClick` to recheck live module/configuration/permission availability before navigation. Unavailable entries now explain why and leave the player on the current category page. Existing destination checks remain in place. Added the B38 change record and updated V2-08 progress. Source/docs were fetched after writes. Not built or tested; no CI/runtime/client checks, permission/config/player-data/live-server changes, merge, release or deployment. Next: add focused tests where the existing test architecture permits. B29 transaction lifecycle remains the critical setup-apply blocker. See [B38 routing record](PLATINUMBRIDGE_V2_08_BATCH_B38_DEFENSIVE_CATEGORY_ROUTING_2026-11-13.md).

> **V2-08B37 — final release-readiness review (2026-11-13):** Consolidated B21–B36 source, documentation and verification status. PlatinumBridge is not certified release-ready: authored tests remain unrun, the B29 transaction executor still lacks production parser/serializer wiring, durable journal/startup recovery, settings-owner-safe reload lifecycle and complete orchestration, and the B36 disabled-category click-routing fix remains outstanding. Added a safe release gate covering owner-run build/tests, Paper runtime, Java/Bedrock compatibility, permissions, persistence, spawn and documentation checks. The `/platinum setup apply` command remains unavailable. Documentation only; no source, permissions, descriptor, config, player data or live server changed. No build/test/CI/runtime/client tests/merge/release/deployment/live-server action. See [B37 final release-readiness review](PLATINUMBRIDGE_V2_08_BATCH_B37_FINAL_RELEASE_READINESS_REVIEW_2026-11-13.md) and [V2-08 progress](V2_08_PROGRESS.md).

> **V2-08B36 — permissions and player-experience access review (2026-11-13):** Reviewed the central fail-closed capability allowlist, public player menu, and admin/developer/moderator/Atlas/VIP permission boundaries. Confirmed existing click-time checks for economy/trading, spawn return and VIP access. Recorded an inconsistent disabled-state route: some grey category entries still route to destination methods without repeating the module-state check. This is documented as a defensive-routing/player-feedback gap, not a proven permission bypass. Recommended explicit enabled-state checks and clearer disabled/unavailable/permission messages. Review/documentation only; no source, permissions, descriptor, config, player data or live server changed. Verification deferred. See [B36 access review](PLATINUMBRIDGE_V2_08_BATCH_B36_PERMISSIONS_PLAYER_ACCESS_REVIEW_2026-11-13.md) and [V2-08 progress](V2_08_PROGRESS.md).

> **V2-08B35 — player onboarding (2026-11-13):** Added player-facing guidance for first-join welcome, returning profiles, backup recovery and profile-load failure. Explains the `/platinum` menu route and current spawn/respawn behaviour without promising forced tutorials, starter rewards or guaranteed custom teleports. Keeps owner-only setup and approval controls out of the player guide. Documentation only; no source, permissions, configuration, player data or live server changed. Verification deferred. See [B35 player onboarding](PLATINUMBRIDGE_V2_08_BATCH_B35_PLAYER_ONBOARDING_2026-11-13.md) and [V2-08 progress](V2_08_PROGRESS.md).

> **V2-08B34 — owner onboarding (2026-11-13):** Added owner-facing guidance for configured UUID identity, read-only preview interpretation, individual 15-minute approvals, exact plan/snapshot binding and readiness review. Clearly states that approval does not apply/save changes and that `/platinum setup apply` is unavailable. Includes an owner checklist and safe responses to stale plans, backup failures, external edits, reload/runtime failures, audit errors and restart ambiguity. Documentation only; no production source, permissions or live configuration changed. Verification deferred. See [B34 owner onboarding](PLATINUMBRIDGE_V2_08_BATCH_B34_OWNER_ONBOARDING_2026-11-13.md) and [V2-08 progress](V2_08_PROGRESS.md).

> **V2-08B33 — operator guide (2026-11-13):** Added plain-language guidance for the current read-only preview/review and individual approval workflow; explicitly states that `/platinum setup apply` is unavailable. Covers exact-byte capture, backups, guarded rollback primitives, missing durable journal/startup recovery, module-safe reload gaps, audit ambiguity, backup retention limit and incident response. No production source changed. Tests/build/CI/runtime remain deferred. See [B33 operator guide](PLATINUMBRIDGE_V2_08_BATCH_B33_OPERATOR_GUIDE_2026-11-13.md) and [V2-08 progress](V2_08_PROGRESS.md).

> **V2-08B23 — protected allowlisted configuration writer (2026-11-13):** Added a two-stage writer that prepares only allowlisted changes after the recent per-setting owner-approval/readiness gate, then applies them only to an isolated in-memory candidate whose full allowlisted snapshot still matches. Converts only known mode/respawn/world strings and finite coordinate numbers; rejects unsupported paths, stale candidates and expired/future prepared writes. No file save, reload or live config mutation. During source review, restored the missing documented immutable `ServerSetupSnapshot` model required by the existing reader and tests, with regression tests. Added writer tests. Verification deferred; no build/test/CI/runtime, merge/release or live-server actions. See [V2-08B23](PLATINUMBRIDGE_V2_08_BATCH_B23_PROTECTED_CONFIG_WRITER_2026-11-13.md) and [V2-08 progress](V2_08_PROGRESS.md).

> **V2-08B22 — exact configuration capture and backup binding (2026-11-13):** Added bounded, read-only configuration capture that reads one byte sequence, checks file identity/metadata before and after, hashes those bytes and requires the supplied snapshot parser to derive its snapshot from those same bytes. Added a capture-based backup-store overload that consumes the captured bytes without rereading the live file and rejects changed file identity/metadata. Added source tests for capture integrity, parser failure, defensive copies, symlink rejection, backup-byte equality and changed-source rejection. Parser callback production wiring must parse only the supplied bytes. Tests/build/CI/runtime verification deliberately deferred. No configuration writes or live-server changes. See [V2-08B22](PLATINUMBRIDGE_V2_08_BATCH_B22_EXACT_CONFIG_CAPTURE_2026-11-13.md) and [V2-08 progress](V2_08_PROGRESS.md).

> **V2-07B20 final setup transaction preflight boundary (2026-11-13):** Added a read-only final preflight that combines configured owner identity, fresh plan/snapshot readiness, exact recent per-setting approvals, spawn validation and an independently verified backup for the expected live config filename. Returns an immutable report with blockers and plan/snapshot/backup fingerprints. Rejects unsafe live-config symlink paths and backup verification failures. Added source tests. Deliberately does not create backups, write/reload/restore config, append audit outcomes or issue an executable apply token. A Paper-specific transaction writer/reloader/rollback coordinator remains unimplemented and must close source-byte/snapshot race conditions before any apply command is considered. Tests/build/CI/runtime verification deferred. See [V2-07B20](PLATINUMBRIDGE_V2_07_BATCH_B20_FINAL_TRANSACTION_PREFLIGHT_2026-11-13.md).

> **V2-07B19 setup audit history foundation (2026-11-13):** Added a bounded, versioned local audit store for future setup transaction outcomes, binding each event to owner ID, exact plan/snapshot fingerprints and optional backup filename. Records are validated and capped at 1,000 entries/2 MiB; writes use a synced same-directory temporary file and required atomic replacement; corrupt/truncated/trailing data and symbolic-link path components fail closed. Added source tests. This is audit storage only: no config write, reload, restore, approval, owner authentication, plugin lifecycle wiring or apply command. Tests/build/CI/runtime verification deliberately deferred. See [V2-07B19](PLATINUMBRIDGE_V2_07_BATCH_B19_SETUP_AUDIT_HISTORY_2026-11-13.md).

> **V2-07B17 individual owner approval workflow (2026-11-13):** Added a workflow that rechecks the exact current snapshot and spawn validation, then persists one approval for one effective setting bound to the exact plan/snapshot fingerprints and configured owner UUID. Added owner-only `/platinum setup approve <profile> <spawn-mode> <respawn-mode> <setting-path>`; configured UUID identity, not OP status, authorizes this approval path. Approval storage must succeed before success is reported. No config apply/reload/restore command or full apply lifecycle is enabled. Tests/build/CI/runtime verification deliberately deferred. See [V2-07B17](PLATINUMBRIDGE_V2_07_BATCH_B17_INDIVIDUAL_APPROVAL_WORKFLOW_2026-11-13.md).

> **V2-07B16 configuration backup and integrity foundation (2026-11-13):** Added a source-only backup primitive that captures exact configuration bytes, enforces an 8 MiB bound and 10-backup retention, records SHA-256 integrity metadata, rejects symlinked/non-regular paths, and requires atomic backup creation. Verified reads reject malformed, truncated, trailing or tampered data and return defensive byte copies. Added source tests. This is not a restore/apply workflow: no live config writes, reload, owner approval, audit integration or server wiring. Tests/build/CI/runtime verification deliberately deferred. See [V2-07B16](PLATINUMBRIDGE_V2_07_BATCH_B16_CONFIG_BACKUP_FOUNDATION_2026-11-13.md).

> **V2-07B15 atomic local setup approval store (2026-11-13):** Added a versioned, bounded file-backed store for individual setup approvals. Loading validates records and rejects malformed, duplicate, truncated, trailing or symbolic-link-backed data. Saving uses a same-directory temporary file, flush/sync and required atomic replacement; unsupported atomic moves fail closed. Added source tests. The component is not yet wired into plugin startup or approval commands, does not authenticate owners or apply configuration, and assumes the plugin data directory is trusted. Source-only; verification deferred. See [V2-07B15](PLATINUMBRIDGE_V2_07_BATCH_B15_ATOMIC_APPROVAL_STORE_2026-11-13.md).

> **V2-07B14 configured setup owner identity (2026-11-13):** Added a blank-by-default `core.setup.owner-uuid` trust setting, an identity resolver that matches an authenticated in-game player's UUID exactly, and read-only `/platinum setup owner` verification. Missing, malformed or mismatched identifiers fail closed; OP status, display names and console names are not owner identity. The command cannot set the trust UUID, approve changes or apply configuration. Added source tests. Source-only; verification deferred. See [V2-07B14](PLATINUMBRIDGE_V2_07_BATCH_B14_CONFIGURED_OWNER_IDENTITY_2026-11-13.md).

> **V2-07B13 time-bounded setup approvals (2026-11-13):** The read-only readiness gate now rejects approvals older than 15 minutes and future-dated approval records. Matching still requires the exact owner, setting, plan fingerprint and current snapshot fingerprint. Added a deterministic clock-injected check and source tests for valid, expired and future-dated approvals. The older identity-only helper is deprecated and explicitly cannot authorize applying changes. This does not authenticate the owner, persist approvals or apply configuration. Source-only; verification deferred. See [V2-07B13](PLATINUMBRIDGE_V2_07_BATCH_B13_TIME_BOUNDED_APPROVALS_2026-11-13.md).

> **V2-07B12 structured approval identity hardening (2026-11-13):** Replaced delimiter-concatenated duplicate-approval keys with a structured immutable key containing owner, plan fingerprint, snapshot fingerprint and setting path. Approval matching rules remain unchanged. Source-only; verification deferred. See [V2-07B12](PLATINUMBRIDGE_V2_07_BATCH_B12_APPROVAL_IDENTITY_HARDENING_2026-11-13.md).

> **V2-07B11 explicit setup profile input validation (2026-11-13):** Added a supported-alias check so the setup command rejects unknown/typo profile names instead of silently treating them as Custom. The tolerant parser still falls back to Custom for safe programmatic use. Added source tests. Profile selection remains descriptive and read-only. Source-only; verification deferred. See [V2-07B11](PLATINUMBRIDGE_V2_07_BATCH_B11_PROFILE_INPUT_VALIDATION_2026-11-13.md).

> **V2-07B10 read-only in-game setup preview command (2026-11-13):** Added `/platinum setup preview <profile> [spawn-mode] [respawn-mode]`, protected by the existing `admin.config` capability. It captures the allowlisted settings, displays explicit proposed differences and fingerprints, validates spawn settings, and clearly states that each effective change needs separate approval. Profiles remain descriptive and no automatic module/profile mapping is applied. The command cannot approve, save or apply changes. Added command usage to plugin metadata. Source-only; verification deferred. See [V2-07B10](PLATINUMBRIDGE_V2_07_BATCH_B10_READ_ONLY_SETUP_COMMAND_2026-11-13.md).

> **V2-07B9 owner-bound setup apply-readiness gate (2026-11-13):** Approval checks now require the expected owner identifier; approvals from a different identifier do not count. Added read-only `ServerSetupPlanReadiness` preflight to compare planned current values against a fresh snapshot, rerun spawn proposal validation and require individual approvals for every effective change. Stale values, invalid proposals and missing/wrong-owner approvals block readiness. No-op plans need no approval. This does not authenticate the owner, persist approvals, back up or write configuration, or apply changes. Added source tests. Source-only; verification deferred. See [V2-07B9](PLATINUMBRIDGE_V2_07_BATCH_B9_APPROVAL_READINESS_GATE_2026-11-13.md).

> **V2-07B8 spawn setup preview validation (2026-11-13):** Added pure validation for existing spawn modes and respawn modes, requiring a configured world and finite location/rotation values whenever custom arrival is selected. Invalid modes are rejected rather than silently falling back. Live world/chunk/border/floor/clearance/hazard checks remain with the existing runtime safe-spawn service. Added source tests. Source-only; verification deferred. See [V2-07B8](PLATINUMBRIDGE_V2_07_BATCH_B8_SPAWN_PREVIEW_VALIDATION_2026-11-13.md).

> **V2-07B7 per-setting owner approval evidence (2026-11-13):** Added immutable approval records bound to one setting path, exact plan fingerprint, exact snapshot fingerprint, owner identifier and approval time. An approval set covers a plan only when every effective change has its own matching record from the expected owner; stale plan/snapshot approvals do not count. No-op plans need no approval. This is evidence modelling only: trusted owner authentication, confirmation UI/command, persistence and applying settings remain unimplemented. Added source tests. Source-only; verification deferred. See [V2-07B7](PLATINUMBRIDGE_V2_07_BATCH_B7_PER_SETTING_APPROVAL_MODEL_2026-11-13.md).

> **V2-07B6 read-only Bukkit configuration snapshot adapter (2026-11-13):** Added `ServerSetupSnapshotReader` to capture only allowlisted setup keys from a Bukkit `ConfigurationSection`; missing keys remain missing and no values are set or saved. Added in-memory YAML source tests including a before/after no-mutation check. No command/GUI integration. Source-only; verification deferred. See [V2-07B6](PLATINUMBRIDGE_V2_07_BATCH_B6_READ_ONLY_CONFIG_ADAPTER_2026-11-13.md).

> **V2-07B5 explicit setup preview generation (2026-11-13):** Added `ServerSetupPlanBuilder`, which combines an immutable snapshot with explicit proposed values to produce a sorted, read-only preview. Unsupported keys and proposals missing from the snapshot are rejected; no-op plans require no approval. No profile defaults or automatic module changes are inferred. Added source tests. Live configuration adapter and owner-reviewed profile proposals remain open. Source-only; verification deferred. See [V2-07B5](PLATINUMBRIDGE_V2_07_BATCH_B5_SETUP_PREVIEW_BUILDER_2026-11-13.md).

> **V2-07B4 read-only setup snapshot model (2026-11-13):** Added immutable `ServerSetupSnapshot` with an explicit allowlist of spawn/respawn mode and configured spawn-location fields, defensive copying, unknown-key/null rejection and deterministic snapshot fingerprint. This is a data model only; no Bukkit/YAML/file reader or writer. Module toggles are excluded. Added source tests. Live read adapter remains open. Source-only; verification deferred. See [V2-07B4](PLATINUMBRIDGE_V2_07_BATCH_B4_READ_ONLY_SETUP_SNAPSHOT_2026-11-13.md).

> **V2-07B3 stable setup preview fingerprint (2026-11-13):** Added deterministic SHA-256 identity to immutable setup plans. Fingerprints include profile, setting paths, current/proposed values and reasons; change ordering does not affect identity, while content changes do. Added source tests. Fingerprint is not approval or authorization; future approval must be bound to the exact fingerprint and rechecked immediately before applying. Server identity/config revision binding and approval persistence remain open. Source-only; verification deferred. See [V2-07B3](PLATINUMBRIDGE_V2_07_BATCH_B3_PREVIEW_FINGERPRINT_2026-11-13.md).

> **V2-07B2 immutable setup preview model (2026-11-13):** Added immutable `ServerSetupChange` and `ServerSetupPlan` models containing setting path, current/proposed values and reason; unchanged values are distinguished from effective changes; duplicate paths are rejected; plans defensively copy their change list and require owner confirmation for effective changes. These are pure preview models with no config/Bukkit writes or apply method. Added source tests. Also corrected literal friendly aliases for `mini-games`, `mini games`, `Town & Community` and `town-community`. Configuration snapshot, preview fingerprint, approval workflow, minimal-diff apply, rollback and audit remain open. Source-only; verification deferred. See [V2-07B2](PLATINUMBRIDGE_V2_07_BATCH_B2_SETUP_PREVIEW_MODEL_2026-11-13.md).

> **V2-07B1 preview-only setup profile foundation (2026-11-13):** Added descriptive SURVIVAL, RPG, TOWN_COMMUNITY, MINIGAMES and CUSTOM archetypes with alias parsing, safe CUSTOM fallback and display names. The model is explicitly preview-only and performs no configuration/world/module mutations. Added source tests. Interactive wizard, configuration diff/preview, owner confirmation, minimal-diff apply and rollback remain open. Source-only; verification deferred. See [V2-07B1](PLATINUMBRIDGE_V2_07_BATCH_B1_SETUP_PROFILE_FOUNDATION_2026-11-13.md).

> **V2-07A3 first-join and opt-in respawn routing (2026-11-13):** First-time players are routed to a configured CUSTOM/VILLAGE_HUB arrival after join handlers finish; unsafe/missing targets leave the original spawn untouched. Added independent `respawn-mode`: `WORLD_DEFAULT` preserves beds/anchors by default; `SERVER_SPAWN` opts into custom arrival routing. Added source tests. Source-only; verification deferred. See [V2-07A3](PLATINUMBRIDGE_V2_07_BATCH_A3_FIRST_JOIN_RESPAWN_2026-11-13.md).

> **V2-07A2 explicit spawn modes (2026-11-13):** Added `WORLD_SPAWN` (safe default), `CUSTOM` and `VILLAGE_HUB` configuration modes. Invalid/missing values fall back to vanilla world spawn; custom modes use the saved safe arrival point with existing loaded-chunk, border, height, floor, clearance and hazard checks plus teleport countdown/recheck. Added pure source tests. Configuration-backed selection only; interactive wizard and automatic first-join/respawn remain open. Source-only; verification deferred. See [V2-07A2](PLATINUMBRIDGE_V2_07_BATCH_A2_SPAWN_MODES_2026-11-13.md).

> **V2-07A1 standalone custom server spawn (2026-11-13):** Server spawn save/teleport no longer depends on the optional spawn-village builder region. Existing coordinates remain backward-compatible; destination world/chunk/border/height/solid-floor/two-block-clearance/hazard checks and the teleport countdown remain in force. Added configuration-rule tests. Source-only; verification deferred. See [V2-07A1](PLATINUMBRIDGE_V2_07_BATCH_A1_STANDALONE_CUSTOM_SPAWN_2026-11-13.md).

> **V2-06D1 reduced-motion accessibility (2026-11-13):** ACCESSIBILITY interface profile now removes title fade-in/fade-out transitions while preserving the title's display duration. Other interface profiles retain the existing timing. This is a focused first accessibility behaviour; particle/sound reduction, localization and Bedrock-specific layout remain open. Source-only; verification deferred. See [V2-06D1](PLATINUMBRIDGE_V2_06_BATCH_D1_REDUCED_MOTION_2026-11-13.md).

> **V2-06E1 menu access-item hand-swap protection (2026-11-13):** Closed the F-key/PlayerSwapHandItemsEvent gap. Platinum now cancels main-hand/offhand swaps whenever either hand contains the tagged access key, with clear player feedback. Added four pure rule-test cases. Source-only; owner will run tests/build and in-game acceptance after the source batches are complete. See [V2-06E1](PLATINUMBRIDGE_V2_06_BATCH_E1_MENU_HAND_SWAP_SAFETY_2026-11-13.md).

> **V2-06B1 interface profiles (2026-11-12):** Added saved CLASSIC, COMPACT, RPG, MINIMAL and ACCESSIBILITY interface profiles (player schema 10), a Profile & Privacy menu selector, and profile defaults for sidebar, player health, nameplates and mob tracker. Explicit per-player HUD toggles and server gates take precedence. Source-only; no tests/build/runtime verification. See [V2-06B1](PLATINUMBRIDGE_V2_06_BATCH_B1_INTERFACE_PROFILES_2026-11-12.md).

> **V2 product direction and checkpoint (2026-11-12):** The Owner approved the Universal Modular Platform direction. See [V2 Master Plan](PLATINUMBRIDGE_V2_UNIVERSAL_PLATFORM_PLAN.md), [V2 Feature Register](PLATINUMBRIDGE_V2_FEATURE_REGISTER.md), [V2 Phases and Batches](PLATINUMBRIDGE_V2_PHASES_AND_BATCHES.md), [Minecraft Loop Reuse Register](PLATINUMBRIDGE_V2_MINECRAFT_LOOP_REGISTER.md), and [V2 Checkpoint](PLATINUMBRIDGE_V2_CHECKPOINT_2026-11-12.md). V2 supersedes conflicting older future-scope statements. The 5 Sleeves is on hold and excluded from the universal roadmap. Continue on this same branch; no merge, build/test, deployment or MineKeep change is authorised by the V2 documentation checkpoint.

> **P0 mob HUD setting refresh (2026-11-12):** Existing loaded mob labels now refresh once when the HUD/nameplate/health visibility settings change. Disabling mob nameplates clears Platinum-owned custom names; toggling health display updates existing labels instead of leaving stale health text. Source-only; no tests/build/runtime acceptance. Commits: `6187b381320be0eb8ea0f23b340f85705ecaeb18`, `c1fbd93be649cd15944603f9225d0c88392910db`.

> **Historical PR reconciliation (2026-11-12):** Targeted review of the divergent PR #7/#8 implementations found several fixes already present or superseded; one mob-HUD refresh defect was corrected on the current branch. No historical PR was merged or closed. See [Branch and Pull Request Audit](BRANCH_AND_PR_AUDIT_2026-11-12.md) for exact dispositions and remaining review scope.

> **P0 teleport safety and menu reorganisation (2026-11-12):** Added a shared five-second countdown for Platinum-owned spawn, property-home/public-property and accepted player-to-player teleports. It closes the inventory, tells the player to stay still, and cancels on movement, positive damage, disconnect, competing teleport or combat tag; destination safety is checked again before moving. Reorganised the main menu into spaced 54-slot categories, promoted Jobs & Professions to its own direct main-menu entry, removed its shortcut from Skills, and improved submenu summaries/icons/back routes. Static source only; no build, tests or Paper GUI/runtime acceptance. See [Menu Action Matrix](MENU_ACTION_MATRIX.md). Commits: `73bf340`, `590b9d5`, `49441f1`, `8ad9340`, `315a5f7`, `252a0a4`, `97513a7`, `7eed311`, `177171a`.

> **Branch/PR inventory (2026-11-12):** GitHub reports 13 branches and seven open PRs. The working source branch remains unmerged; see [Branch and Pull Request Audit](BRANCH_AND_PR_AUDIT_2026-11-12.md) for the latest comparison. PR #3/#4/#9 are a stacked build-foundation chain; #7/#8 are diverged 426 commits behind their base; #1/#2 are older docs branches behind `master`. No PRs were merged/closed and no branches deleted/rebased. See [Branch and Pull Request Audit](BRANCH_AND_PR_AUDIT_2026-11-12.md). Explicit merge approval remains required.

> **P0 profile/reward/property persistence continuation (2026-11-12):** Player profiles now reject symlinked profile directories/parents before load, save or delete; primary/backup/temp paths are checked, retaining the 16 MiB bound. Reward transaction storage now rejects symlinked parent directories on startup and writes and remains fail-closed when unsafe. Property storage now checks parent/backup/temp paths and enforces a 16 MiB file bound. Added regression test source for profile/reward/property parent paths and oversized property recovery. Implemented (unverified); tests/build/runtime remain paused. Commits: `54c5afb`, `7f09710`, `a176bde`, `0a72ac6`, `a9e5e81`, `13f5399`.

> **P0 shared persistence path audit continuation (2026-11-12):** Extended parent-directory and temporary-file safety checks across the economy journal, shop transaction ledgers, Event Director and marketplace ledger. Shop/Event Director serialized snapshots are size-checked before writing; Atlas and atomic config now also pre-check serialized size before writing temporary YAML. Added regression test source for symlinked parent directories across economy, shop, Event Director, marketplace and Atlas. Community's parent-directory case is also covered. All source-only/unverified; tests/build/runtime remain paused. Commits: `941815c`, `b1e1b3b`, `c6eff1c`, `1e634ef`, `c77f9ba`, `7c3ca1e`, `2cded0d`, `4d58d9c`, `aa1d9c9`, `4177b85`, `ff92d1a`.

> **P0 atomic configuration storage hardening (2026-11-12):** Config saves now reject symlinked/non-regular target, backup and temporary files and symlinked parent directories. Existing config YAML is capped at 8 MiB before parsing; replacement snapshots are capped before the atomic move. Added regression test source for unsafe paths and oversized config. Implemented (unverified); tests/build/runtime remain paused. Commits: `d6b6959`, `5db8197`.

> **P0 moderation persistence hardening (2026-11-12):** Moderation history now has an 8 MiB file-size limit on load and save, and rejects symlinked/non-regular primary, backup, temporary and restore-temporary paths, including symlinked parent directories. Added regression test source for oversized files and unsafe paths while retaining the existing validated-backup recovery cases. Implemented (unverified); tests/build/runtime remain paused. Commits: `37275d8`, `c64cca4`, `08259cc`.

> **P0 trade-escrow storage hardening (2026-11-12):** The durable trade ledger now rejects symlinked/non-regular primary, backup, temporary and restore-temporary paths, including symlinked parent directories, and enforces a 16 MiB read limit before YAML parsing. Added regression test source for primary/backup, temporary and parent-path symlinks; existing restart/backup recovery tests remain. Implemented (unverified); trade remains disabled until staging restart/duplication/inventory-recovery acceptance. Commits: `7bfc948`, `0549f59`.

> **P0 encounter-ledger path safety (2026-11-12):** Encounter history load/save now rejects symbolic links and non-regular primary, backup and temporary paths; validation also walks existing parent directories so a symlinked `encounters/` folder cannot redirect ledger writes. Added focused path-safety test source for regular/missing paths, symlinked files/directories and directory-as-file cases. Implemented (unverified); tests/build/runtime remain paused. Corrupt encounter history still fails closed; automatic backup recovery is not claimed. Commits: `55f71f1`, `aef9103`, `d2c64e8`, `b096f32`.

> **Owner scope decision (2026-11-12):** Finish and stabilise existing source only; defer new feature catalogues and larger new gameplay verticals. P1/P2 expansion ideas such as a full SellGUI, currency-enabled player trading, broader guild storage/social journeys, new banking journeys and advanced admin casework are not to be started in this pass. Existing incomplete systems must remain clearly disabled or accurately described. Build/test/package, deployment, merge and release approvals remain separate.

> **P0 stale-menu profile feedback (2026-11-12):** Character-build unlock/respec clicks and Sleeve equip/unequip clicks now explain when the profile or feature service is unavailable, rather than silently returning. Failed profile readiness still makes no state change. This complements existing explicit feedback on profile, skills, professions, survival and leaderboard routes. Source-only; GUI testing remains pending. Commit: `66dfdeb`.

> **P0 property protection event ordering (2026-11-12):** Environmental claim protections for block explosions, entity explosions, fire burn/spread, fluid flow and piston movement now run at HIGHEST priority while respecting events already cancelled by other plugins. Player-vs-entity damage was already HIGHEST; the review confirmed the other protection listeners needed alignment. This reduces the chance that another plugin's earlier event handling allows a protected change through. Cross-plugin Paper acceptance is still required. Commit: `d161625`.

> **P0 community/reward persistence hardening (2026-11-12):** Community data already rejected symlinked source files; its save, backup rotation and restore paths now also reject symlinked temporary/backup targets. The reward transaction ledger now has equivalent primary/backup/temp protection, a 16 MiB bound and fail-closed recovery. Added regression test source for community write targets and reward recovery. Implemented (unverified); no tests/build run. Commits: `83009bd`, `606790e`, `13a86c0`, `4e44745`, `7740d4d`.

> **P0 reward-ledger recovery hardening (2026-11-12):** The at-most-once reward transaction ledger now rejects symlinked primary/backup/temp paths, enforces a 16 MiB file bound, validates backups before replacing damaged or unsafe primary state, and disables reward distribution if storage cannot be recovered safely. Added regression test source for symlink recovery. Implemented (unverified); tests/build not run. Commits: `4e44745`, `7740d4d`.

> **P0 profile size and recovery bounds (2026-11-12):** Player profiles now have a 16 MiB file-size ceiling on load and save. An oversized primary may recover only from a bounded, safe backup; backup validity checks enforce size before YAML parsing, and invalid backups are no longer treated as adequate protection when rotating an invalid primary. Added regression test source for oversized-primary recovery. Implemented (unverified); tests/build not run. Commits: `9d9bb99`, `f737833`, `2afb92d`, `5c0feda`.

> **P0 module/config reconciliation (2026-11-12):** Compared the 33 modules registered by the plugin with `core.modules.*.enabled` in config.yml. Three modules (character-build, HUD and explorer) had relied on ModuleRegistry's implicit `true` fallback; they now have explicit `enabled: true` entries, preserving the existing default behaviour. Added a config regression test covering all 33 modules and the three intentional disabled defaults (vehicles, sleeves and trade). Implemented (unverified); tests/build not run. Commits: `21b325c`, `0e498ee`.

> **P0 furniture item-conservation hardening (2026-11-12):** Furniture placement now consumes a cloned/reduced inventory stack only after the display is configured, and attempts to restore the original stack and remove the display if the inventory update fails. Furniture collection snapshots the player's storage inventory before adding the return item; if adding the item or removing the display fails, it restores the snapshot while the display remains. Failed rollback paths produce staff-attention logs/messages instead of silently claiming success. Source-only; no Bukkit runtime tests/build executed. Commit: `3079565`, `ae3ca24`, `fb38a59`.

> **P0 capability/permission reconciliation (2026-11-12):** Static audit compared every capability ID used by the main menu and /platinum command handlers with CapabilityService.standard(); all 15 used IDs are registered. Every distinct permission node they map to is declared in plugin.yml. Moderator capabilities remain separate from admin/developer access, and VIP has no staff capability. No permission mapping change was needed. This is a source inventory check, not a live permission test.

> **P0 property/shop/Atlas persistence path hardening (2026-11-12):** Property claim, shop transaction-ledger and Atlas YAML stores now reject symlinked primary, backup and temporary paths rather than following them. They can recover from a safe backup, preserve it during recovery, and refuse writes when an unsafe primary has no safe backup. Shop and Atlas saves also check the current primary before rotating it into backup. Added focused symlink regression test source for all three stores. Implemented (unverified); no tests/build/runtime run. Commits: `c19207b`, `ded4800`, `0c7830f`, `cd3600e`, `5e94580`, `a21019b`, `c40c883`.

> **P0 economy and marketplace file-path hardening (2026-11-12):** The append-only economy journal now refuses symbolic-link paths both during startup recovery and immediately before appending a transaction. The marketplace ledger now rejects unsafe primary/backup paths, validates recovery backups before replacing unsafe/corrupt primary state, and refuses to write through unsafe primary, backup or temporary paths. Added regression test source for both stores. Implemented (unverified); no tests/build/runtime run. Commits: `99e2efe`, `d1d4731`, `2aff78b`, `820acb8`.

> **P0 event-director storage hardening (2026-11-12):** Event schedule/participation recovery now rejects symlinked primary and backup paths, validates backup contents before using them to justify replacement of an unsafe/corrupt primary, and refuses to overwrite unsafe state without a valid recovery copy. Added regression test source for primary and backup symlink cases. Implemented (unverified); tests/build/runtime not run. Commits: `88386c5`, `4037152`, `2af422e`, `99d263f`.

> **P0 profile-storage path hardening (2026-11-12):** Profile loading, backup recovery, validity checks and existence checks now reject symbolic-link primary/backup files instead of following paths outside the plugin profile directory. A safe backup may still be used when the primary is unsafe; if neither path is a safe regular file, loading fails closed rather than manufacturing a blank profile. Added test source for symlinked primary and backup paths. Implemented (unverified); no tests/build/runtime run. Commits: `192d741`, `fc24fda`.

> **P0 menu route feedback (2026-11-12):** Main-menu Player Trading and Trade Requests previously ignored clicks when the trade module or explicit escrow/restart-recovery verification gate was unavailable. They now explain the precise blocking condition and return the player to the main menu without changing any trade or inventory state. The menu action matrix records the source audit and clarifies that handbook/movement/progression summary pages are intentionally informational. Implemented (unverified); no GUI/client test, build or tests run. Commits: `c61c8b2`, `0d75ac0`.

> **P0 canonical item identity hardening (2026-11-12):** Item IDs read from persistent item metadata are now validated and normalised before being returned to gameplay systems. Invalid or malformed externally supplied metadata is treated as “no identity”, rather than being trusted as a Platinum item ID. This also keeps legacy content-ID fallback on a validated identity value. Added focused test source for normalisation and malformed values. Implemented (unverified); tests/build/runtime not run. Commits: `13937f1`, `29090a8`.

> **P0 HUD readiness correction (2026-11-12):** The HUD previously treated a missing SurvivalModule reference as permission to show default thirst/stamina values, which could advertise survival resources when the module constructor had failed. It now shows those fixed resource rows only when the Survival module is available and the individual feature is enabled. Added focused test source for all four availability combinations. Existing fixed thirst/stamina placement and rotating lower-priority panels remain unchanged. Implemented (unverified); no tests/build/runtime run. Commits: `680f9f2`, `f5db193`.

> **P0 platform-provider hardening (2026-11-12):** The optional Java/Bedrock identity resolver now isolates both runtime exceptions and linkage failures from optional providers, so a missing/incompatible Geyser/Floodgate-side API cannot break ordinary player login/gameplay. Provider IDs are validated and duplicate registration is synchronised; focused test source covers linkage failure followed by a healthy provider, UNKNOWN fallback and duplicate IDs. Important limitation remains: the current branch has no built-in Geyser/Floodgate identity provider registered, so client identity still safely resolves to UNKNOWN unless a compatible provider is supplied. No username-prefix guessing or unsupported Bedrock feature claims. Implemented (unverified); tests/build/runtime not run. Commits: `29e98cd`, `9fe3ec9`, `c6d1011`, `ab7abb2`.

> **P0 lifecycle documentation correction (2026-11-12):** Updated the ModuleRegistry class description to match the dependency-resolved startup and reverse actual startup shutdown order introduced in the earlier lifecycle fix. Commit: `4c7913d`.

> **P0 source correction — module dependency startup order (2026-11-12):** Found that the registry validated dependencies but still started modules in registration order. A module registered before its prerequisite could therefore be marked BLOCKED even when that prerequisite was registered and healthy. Startup now uses a stable dependency-resolved order, preserving registration order where possible; unresolved cycle members/dependants remain visible to the existing safe BLOCKED diagnostics. Shutdown now reverses the actual resolved lifecycle order. Added deterministic test-source cases for out-of-order prerequisites and cycle deferral. Implemented (unverified); no tests/build/runtime run. Commits: `f353d7e`, `9dfb7f8`, `e7d2b31`.

> **P0 source progress — property-home destination validation (2026-11-12):** Saved/public property-home destinations now use the same finite-coordinate and world-height envelope checks as spawn arrivals, in addition to the existing loaded-chunk, world-border, floor/clearance and hazard checks. This prevents malformed saved coordinates from being treated as safe arrival points. Implemented (unverified); no build or tests run. Commit: `c2849c0`.

> **P0 source progress — property furniture interaction (2026-11-12):** Corrected the player journey that previously tried to ray-trace a placement target while the furniture inventory was open. Selecting chair/table/lantern now arms a one-use placement choice, closes the GUI, and places on the block above the next right-clicked world block after rechecking claim ownership/build rights and inventory. Pending choices are cleared when the player quits. Menu instructions now match the actual interaction. Source-only; no tests/build/runtime acceptance run. Commits: `90ec269`, `ec5ad80`, `0c901e9`.

> **P0 source hardening update (2026-11-12):** Spawn-village arrival validation now rejects non-finite/out-of-world-height coordinates and refuses to inspect an unloaded destination chunk, preventing safety checks from loading chunks as a side effect. Focused unit-test source covers coordinate and height boundaries. This is **Implemented (unverified)** only; tests/build/runtime have not been run under the Owner's source-first hold. Commits: `83304e6`, `c5bf06e`, `256505d`.

# PlatinumBridge — Active Work Handover

> **Owner continuation update (2026-11-12):** Batch 14 supported companion/mount/vehicle source work and the documented Batch 18/19 source backlog are recorded complete for source scope, with runtime acceptance outstanding. The Owner's latest instruction is to finish and stabilise existing source, defer feature expansion, and keep the consolidated build/test run on hold until the source pass is closed and approval is given. Earlier hosted Gradle attempts (runs `43213174813` and `43213411562`, including one retry) failed before exposing any job steps; no compiler/test result, JAR, checksum or artifact is available. This is not evidence of a source compilation failure. Once source work is closed, request approval before running Java 25/Gradle verification. No MineKeep deployment, live config/data changes, merge or release is authorised. Future creature/monster/flying-mount/expanded-vehicle ideas remain in [Creature & Transportation Roadmap](CREATURE_AND_TRANSPORTATION_ROADMAP.md).

> **Owner source-consolidation update (2026-11-12):** The Owner has chosen to delay the next full build until as much agreed source work as practical is consolidated, to avoid repeated feature-by-feature build cycles. A source inventory and prioritised pre-build plan has been added in [PRE_BUILD_SOURCE_COMPLETION_PLAN_2026-11-12.md](PRE_BUILD_SOURCE_COMPLETION_PLAN_2026-11-12.md). This supersedes the earlier immediate instruction to run the current build now. Continue source review/implementation first; do not run builds/tests/package a JAR until the source-completion gate is reviewed and reopened. P0 existing-source stabilisation is the current target. P1 and P2 feature expansion are deferred by the Owner and must not be started during this pass. No MineKeep deployment, live config/data change, merge or release is authorised.

> **P0 source hardening checkpoint (2026-11-12):** Property claim persistence previously used permissive YAML loading, risking a malformed claims file being treated as empty and later overwritten. Added `PropertyDataStore` with strict parsing, missing/corrupt-primary backup recovery, fail-closed behaviour when no valid backup exists, preservation of the known-good backup and archiving of the damaged primary. Added focused `PropertyDataStoreTest` coverage. Also corrected furniture placement so access is checked against the target claim and the actor's build rights, rather than requiring the player to stand inside that claim; added pure-rule regression coverage. These tests are committed but have not been run because the Owner has deferred builds until source consolidation is complete. See [P0 Property Persistence Checkpoint](P0_PROPERTY_PERSISTENCE_CHECKPOINT_2026-11-12.md). Continue P0 static review and source hardening; no MineKeep/live data changes.

> **Atlas persistence hardening checkpoint (2026-11-12):** Added shared bounded, backup-aware YAML persistence for Atlas discoveries, personal waypoints and reward claims. Missing/corrupt/oversized primary files can recover from a validated backup; both-invalid states fail closed; damaged primaries are archived before a recovered save; new snapshots are validated before atomic replacement. Added focused `AtlasYamlPersistenceTest` coverage. Tests remain unexecuted under the source-first build hold. See [P0 Atlas Persistence Checkpoint](P0_ATLAS_PERSISTENCE_CHECKPOINT_2026-11-12.md).

> **Shop transaction ledger hardening checkpoint (2026-11-12):** Added bounded backup-aware persistence for the paid shop order and sale-recovery ledgers. Shop orders now receive structural validation of IDs, owners, transaction IDs, prices, item snapshots and states before loading. Added focused persistence tests. Source is committed; tests remain unexecuted under the source-first build hold. See [P0 Shop Ledger Recovery Checkpoint](P0_SHOP_LEDGER_RECOVERY_CHECKPOINT_2026-11-12.md).
> **Additional P0 hardening:** Atlas discovery history, waypoints and reward claims now share bounded, backup-aware YAML persistence with fail-closed recovery and regression coverage. Module dependency declarations are now validated before graph evaluation; malformed/null/duplicate IDs fail only the declaring module and dependent modules are blocked safely. Regression tests are committed but remain unexecuted under the source-first build hold. See [Atlas persistence checkpoint](P0_ATLAS_PERSISTENCE_CHECKPOINT_2026-11-12.md) and [module dependency validation](P0_MODULE_DEPENDENCY_VALIDATION_2026-11-12.md).

> **Property protection correction:** structurally invalid claim records no longer become unclaimed chunks; malformed owner/member/guild/world/chunk data is treated as unavailable/protected. Player and environmental protection handlers now cancel relevant actions if the property store cannot be read, and owned-entity spawn checks fail closed. Piston checks include the base/head and moved-block destinations. The property menu now reports damaged/unavailable claim data safely rather than showing a fake empty plot or surfacing a click-handler exception. Pure-rule tests added; not executed. See [P0 Property Protection Checkpoint](P0_PROPERTY_PROTECTION_CHECKPOINT_2026-11-12.md).

> **Marketplace recovery preservation:** when a valid backup is restored over a damaged marketplace ledger, the damaged primary is now archived first instead of being discarded. Added a regression test that verifies both listing recovery and archive preservation. Not executed. See [P0 Marketplace Recovery Checkpoint](P0_MARKETPLACE_RECOVERY_CHECKPOINT_2026-11-12.md).


**Last updated:** 2026-11-12  
**Active working branch:** `master`  
**Base:** `feature/standalone-core` at `df4eee82d1bb5cf4db149472f22bf03a6f138f88`  
**Latest source-code checkpoint:** `c1fbd93be649cd15944603f9225d0c88392910db` (P0 mob HUD setting refresh correction; source-only, build/test verification remains paused).
**Current work:** Source completion and reconciliation first; build/test verification is intentionally deferred under the Owner's latest instruction. The pre-build source plan is now the active checklist. P0 covers connecting and hardening existing advertised systems; P1 covers the highest-value incomplete gameplay journeys; P2 remains a deferred expansion list. No current-head build/test/JAR/Paper acceptance is claimed.
**Release status:** Not release-ready. No current-head build/test, verified JAR, disposable runtime, Java/Bedrock feature acceptance or MineKeep compatibility is claimed.
**Latest Batch 11 audit checkpoint:** `f6523f8f3b6005b46ecedc5bc20ec8c09c21e299`  
**Latest Batch 12 source checkpoint:** `6d4df3baacc99ee751ebebb14d3b23bdbdfdea19`
**Latest Batch 13 source checkpoint:** `061a5ec0091e52f426bff2c4607b25a6a6269b93`  
**Latest Batch 15 source checkpoint:** `519591fb22500acb9b2d2b9368bab1e97f7ac6f8`  
**Latest Batch 15 integration checkpoint:** `83d1a743a4764e110cdde23ae8f0cd2603b510bc`  
**Latest Batch 16 source checkpoint:** `30fee2138deafe1de7ceb3dee905702d9e4b858f`
**Batch 17 static-audit source checkpoint:** `80f79e6067d7166709b44f5efe13983bf272f0d7`
**Batch 17 current progress:** [BATCH_17_PROGRESS.md](BATCH_17_PROGRESS.md) (verification gate; current-head build, JAR and disposable Paper checks are paused by Owner instruction) · [Current Plugin Benchmark](PLATINUMBRIDGE_CURRENT_PLUGIN_BENCHMARK_2026-11-10.md)  
**Batch 18 current progress:** [BATCH_18_PROGRESS.md](BATCH_18_PROGRESS.md) (supported source review complete; GUI click-through and role acceptance remain paused)  
**Batch 19 current progress:** [BATCH_19_PROGRESS.md](BATCH_19_PROGRESS.md) (source audit and selected fixes complete; crash/restart/restore and legacy coexistence acceptance remain paused)  
**Batch 15 handover:** [BATCH_15_PROGRESS.md](BATCH_15_PROGRESS.md) · [Source completion record](BATCH_15_COMPLETION.md)  
**Batch 16 progress:** [BATCH_16_PROGRESS.md](BATCH_16_PROGRESS.md) (source complete; runtime acceptance open)  
**Batch 12 handover:** [BATCH_12_PROGRESS.md](BATCH_12_PROGRESS.md) · [Completion record](BATCH_12_COMPLETION.md)
**Batch 13 handover:** [BATCH_13_PROGRESS.md](BATCH_13_PROGRESS.md) · [Source completion record](BATCH_13_COMPLETION.md)  
**Batch 15 handover:** [BATCH_15_PROGRESS.md](BATCH_15_PROGRESS.md) · [Source completion record](BATCH_15_COMPLETION.md)  
**Saved checkpoint:** [Current Checkpoint](CHECKPOINT_SNAPSHOT_2026-11-10.md) · [Revised Roadmap](ROADMAP_REBASELINE_2026-11-10.md)
**Historical verification:** clean build/full tests passed at `457b0f4` only; no current-head build/test/JAR/Paper evidence is claimed.
**Batch 2 final source commit:** `d40b1e53fe8b1005667ee56ac3dfba206948a035`  
**Batch 3 final source commit:** `8c30457010201a8b4d78694f28d4c0802bdd9059`  
**Batch 4 first source slice commit:** `21bee6610d0d9d3dedf533582b3afd81976c5260`  
**Batch 4 recovery-log correction:** `9930454d7c61f3a4be655741931a4ee040af85a5`  
**Batch 5 source completion commit:** `16ba2811ac7cc6709d1c1edfabf0b66e4cdf265d`

## Historical roadmap notes — 2026-11-10 (superseded where they conflict with the Owner continuation update above)

- The 24-batch `PHASED_BUILD_ROADMAP.md` is historical and superseded. The current authority is the 28-batch `ROADMAP_REBASELINE_2026-11-10.md`, now updated for the Owner's 2026-11-12 source-only continuation.
- Phase 1 Batches 0–8 are source-scope complete only. No clean build, full test run, verified JAR, Paper boot or Java/Bedrock acceptance is recorded.
- Latest available Gradle run 42778043519 and source-triggered Maven run 42778444752 (followed by documentation-triggered Maven run 42778562551) failed before any job steps were exposed; the latest inspected job returned an empty step list and its log artifact was unavailable (404). No compiler/test result or artifact exists. Treat this as runner/setup failure, not evidence of a source failure.
- Batch 9 source scope is complete: Adventure/Vehicle typed config and parent-child toggle safety; module-vs-feature readiness diagnostics; spawn-village bounds, saved-destination and hazard checks; diagnostics permission/null hardening; static 44-page dispatch audit; Adventure status-card click feedback. A real build/JAR and disposable Paper boot remain open release gates.
- Current 28-batch map: Phase 1 verification/stabilisation Batches 17–19; Phase 2 cross-platform/migration Batches 20–21; Phase 3 The 5 Sleeves Batches 22–25; Phase 4 scale/operations/release Batches 26–28. Batch 14 was reopened on 2026-11-12; Batch 15/16 remain source-complete.
- Historical Owner roadmap decision (2026-11-10): Batch 14 was ON HOLD at that checkpoint. The Owner explicitly reopened it on 2026-11-12; see the current continuation update and [Batch 14 Progress](BATCH_14_PROGRESS.md). Batch 15 — Quests, exploration, dungeons and activity content — is source-complete for its initial engine/content scope; see [BATCH_15_PROGRESS.md](BATCH_15_PROGRESS.md) and [BATCH_15_COMPLETION.md](BATCH_15_COMPLETION.md). Batch 16 is the next source batch. Keep Batch 12/13/15 verification as separate release gates; do not claim any passed.
- Keep working on `feature/standalone-core`. No merge, release, production setting change, MineKeep deployment, player-data migration or legacy-plugin removal is authorised.

## Batch 9 — SOURCE COMPLETE (verification open)

- Added typed validation for Adventure and Vehicle master/sub-feature switches.
- Added bounded validation for pet limits, biome discovery caps, wildlife activity interval/duration/target/reward and racing rewards.
- Kept all Adventure and Vehicle gameplay defaults off; clarified that `core.modules.*.enabled` controls service/module loading while `core.adventure.*` and `core.vehicles.*` control gameplay.
- Added focused tests for malformed config values, safe in-memory fallbacks, disabled defaults and parent/child feature-toggle policy.
- Added a shared feature-toggle policy used by the Admin menu: child features cannot be enabled while their parent is off; changing a parent clears all child toggles first; failed saves restore the previous parent and child values. Player Adventure menu labels now reflect each individual feature's actual readiness.
- Cross-checked activity and race reward/interval limits against runtime clamps and aligned the typed schema to avoid accepting settings the gameplay code would silently clamp.
- These source changes are committed. Tests have not been executed because the latest Gradle workflow attempts (including run 42767991967) failed before any job steps were available; no compiler/test result or JAR is claimed.
- Spawn-village safety follow-up: configured cuboids now reject Y bounds outside the loaded world's height; saved spawn teleport is refused if the current region is missing or the saved destination is outside it. Added pure-rule coverage for inclusive world-height bounds. The editor still leaves the world unchanged until an explicit developer apply action. Saved arrival points now also reject hazardous feet, head or floor materials (fire, magma, campfires, cactus, berry bushes, wither roses and powder snow and pointed dripstone); focused material-rule tests were added.
- The Developer Diagnostics menu now shows per-module runtime states (enabled/degraded/failed/blocked/disabled/registered) and separate Adventure/Vehicle gameplay switches, making it clear that a loaded module does not mean its gameplay features are active.
- Static source audit: all 44 declared menu pages have a central click-dispatch case. Diagnostics detail pages recheck capability on entry/click and handle an unavailable diagnostic service; Adventure cards explain their read-only status when clicked. This is not interactive runtime acceptance.
- Focused tests are committed but unexecuted. No verified clean Gradle build, JAR/checksum, disposable Paper boot, Java/Bedrock acceptance or MineKeep compatibility is claimed.
- Batch 9 source completion record: [BATCH_9_COMPLETION.md](BATCH_9_COMPLETION.md). Next source batch: Batch 12 — survival depth and the world-event director.

## Batch 10 — SOURCE COMPLETE (verification open)

- Character build tree, specialisations, derived attributes, confirmed non-destructive respec, prestige idempotency and save-failure rollback are implemented and exposed through the Nether Star profile.
- Active profession selection/bonus/reset, persisted cooldown timestamps and linked skill/profession rollback are implemented. Static audit covers all eleven skills and all eleven professions.
- Quest and daily/weekly/monthly challenge rewards now use a shared idempotent profile claim transaction: claim marker, Platinum XP/level and first-completion achievement/cosmetic state save together or roll back together.
- Profile journey includes achievements, titles, cosmetic collection, player statistics and privacy-aware live-session leaderboards (overall XP, achievement points, combined skill levels and combined profession levels). Leaderboards currently include loaded profiles only.
- HUD now includes rotating Player/Survival panels, conservative scoreboard ownership/cleanup, owner-scoped boss bars, priority-arbitrated action bars and a per-player nearest-hostile Mob Tracker Bar preference. Mob rank/level nameplates restore for loaded entities after startup; standard entity custom names remain world-visible.
- Static menu audit: 48/48 declared pages have central dispatch cases. Focused tests were added for leaderboard ranking/privacy, atomic reward claims/rollback/overflow and profile persistence of cooldown/privacy settings.
- Completion record: [Batch 10 Completion](BATCH_10_COMPLETION.md).
- Verification remains open: tests have not been verified as executed; latest Maven/Gradle runs failed before steps/logs were available and no artifact was produced. No clean build, JAR/checksum, Paper runtime acceptance, Java/Bedrock device acceptance or MineKeep compatibility is claimed.

## Batch 11 — SOURCE COMPLETE (verification open)

- Native economy transfers are atomic across sender, recipient and optional fee account; marketplace fees can be destroyed in the same journalled transaction. Journal recovery validates saved transition metadata while allowing later transactions to advance live balances.
- Added per-account player receipt history, /platinum pay and staff economy analytics for deposits, withdrawals, transfer volume and fees destroyed.
- Added deterministic guild treasury accounts. Deposits and owner/officer withdrawals use one atomic transfer; the final guild departure is blocked if the treasury is non-zero or cannot be verified. Party departure remains unrelated to treasury funds.
- Added player marketplace listings, search/category filters, buy-now, buyer offers, seller offer management, expiry, fee burn, settlement recovery, receipts and persistent item mailbox.
- Added Nether Star marketplace browse/confirm UI; player commands for listings, offers, mailbox and receipts; staff analytics and settlement reconciliation.
- Listing item removal is saved before activation; mailbox items are saved before their parcel is marked delivered. Marketplace ledger writes are rollback-safe, forced to disk, atomically replaced and backed up. File and record counts are bounded.
- Focused test source covers journal transfers/fee burns/receipt history, summary analytics, listing settlement, offers, cancellations, duplicate offer IDs, duplicate and simultaneous reservations, backup recovery and mailbox delivery idempotency. Test execution is not verified.
- Scope boundaries: physical in-world stalls and a separate reserved-funds global buy-order book are deferred; fixed-price listings and buyer offers provide the initial sell/bid workflow. Buyer offers do not reserve funds; balance is rechecked at acceptance. Seasonal/supply-demand pricing is deferred. General item trading remains separately gated.
- Completion record: [Batch 11 Completion](BATCH_11_COMPLETION.md).
- Latest hosted build runs failed before steps/logs were available and produced no artifact. No verified clean build, JAR/checksum, Paper startup, full-inventory/disconnect/restart runtime drill, Java/Bedrock acceptance or MineKeep compatibility is claimed.

## Batch 12 — SOURCE COMPLETE (verification open)

- Event Director lifecycle/persistence, five runtime adapters (Zombie Horde, Blizzard, Heatwave, Toxic Fog and Supply Drop), player/staff commands, atomic event XP claims and regional contribution boss-bar HUD are implemented in source.
- Survival depth includes profile-backed survival history; roof/enclosure/insulation/heat/water shelter scoring; biome-based source-water risk identification, campfire boiling and food-illness treatment; and owner-bound Medical Stations with timed, cancellable, save-before-consume treatment.
- Event Director and all new event types remain disabled by default. Drought, Flood and Meteor Shower remain unavailable until a reversible world-change journal, protection/claim checks, loaded-chunk queue, strict edit budget and emergency/restart restoration are implemented and tested.
- Focused test sources are committed but have not been executed in a verified build.
- Latest inspected Gradle run `42788430786` and Maven run `42788362663` failed before exposing any job steps (empty step lists); no compiler/test diagnostics or JAR artifact exists.
- No clean build, JAR/checksum, Paper runtime acceptance, Java/Bedrock acceptance or MineKeep compatibility is claimed. No live server changes were made.
- Completion record: [BATCH_12_COMPLETION.md](BATCH_12_COMPLETION.md). Next source package: **Batch 13 — Combat, mobs, crafting and encounter director**. Source completion is recorded in [BATCH_13_COMPLETION.md](BATCH_13_COMPLETION.md); verification remains open. Next planned source batch: Batch 15 — quests, exploration, dungeons and activity content. Batch 14 — companions and vehicles — is deferred and ON HOLD by Owner decision.

## Owner rules

- Work on `feature/standalone-core`; GitHub is the source of truth.
- Do not merge, release, deploy, alter the live MineKeep server, migrate data or change production settings without explicit approval.
- No local clone or SSH workflow is required.
- Report source implementation, automated test execution, build verification and runtime verification separately.
- Continue source review and implementation independently of hosted build automation; do not wait on it or make it a development plan dependency.
- Preserve the tracked `server/` snapshot and `libs/` binaries unless a verified backup and separate Owner decision authorise a change.
- Routine gameplay actions should use the Nether Star GUI, not require chat commands.

## Batch 0 — COMPLETE

Repository navigation, agent operating guidance, generated indexes and repository hygiene dispositions are complete on this branch.

- README and `AGENTS.md` establish project navigation, source-of-truth order, safety boundaries and agent task rules.
- Development operating guide defines agent roles, indexing, parallel-work boundaries and the batch sequence.
- Markdown and JSON project indexes inventory source/test files, configuration keys, resources, workflows and retained reference JAR names.
- Deterministic index generator and project-index workflow are committed.
- PR template and structured issue forms are present.
- Removed 106 generated/local files from `.idea/`, `.gradle/` and `build/`.
- Preserved `server/` world data and `libs/` reference binaries. Gradle is canonical; `pom.xml` remains legacy metadata.

## Batch 1 — COMPLETE (source implementation)

**Tracker:** [Issue #6](https://github.com/platinumsoundz/platinumbridge/issues/6).

### Implemented

- Bounded, de-duplicated diagnostics with stable IDs, severities, phases, timestamps, recovery notes, redaction, report writing, search and pagination.
- Isolated bootstrap stage runner: a failed independent stage does not prevent later stages from running.
- Module registry catches constructor, dependency declaration, startup, rollback and shutdown failures; detects dependency cycles and blocks affected modules/dependants.
- Module resource scopes isolate task and cleanup failures.
- Per-listener event registration boundaries. Three consecutive failures disable only the affected handler; successful calls reset the failure counter.
- Periodic runtime health monitoring for module-state transitions, data-folder writability and configuration validation.
- Typed safety-critical configuration schema with range/type validation and safe in-memory fallbacks.
- Safe config reload: malformed YAML is rejected before active config reload; validation itself does not write invalid values back to disk; a later explicit save may persist corrected in-memory values.
- Named capability registry for admin/developer operations; unknown capabilities fail closed.
- Developer setting changes use typed allowlists, validation, confirmation and audit reporting.
- Audit queue overflow and write/flush failures feed into diagnostics; failed writes retain queued records.
- Nether Star diagnostics dashboard has clickable details, pagination and search via `/platinum diagnostics search <words> [page]`.
- Configuration commands provide permission-gated validation, read-only preview and controlled reload.

### Tests added (16 focused test cases; not executed in a verified build)

- Diagnostic grouping/redaction/recovery/bounds/search.
- Module dependency readiness and cycle detection.
- Event handler circuit-breaker reset/threshold.
- Independent bootstrap-stage continuation after injected failure.
- Config schema validation/fallback.
- Capability mapping and fail-closed behaviour.

### Evidence boundary

Batch 1 source implementation and test additions are committed. The tests have not been run in a verified build, and no clean Paper boot or player acceptance test is claimed. Runtime testing remains a separate verification step; it does not hold up the next source-development batch.

## Batch 2 — COMPLETE (source implementation)

### Completed in this source slice
- Added schema 6 exact `long` profile counters, generic owned-content IDs and unique per-player content instances alongside existing decimal statistics.
- Skill XP and skill levels now use exact integer counters, avoiding `double` precision loss above 2^53.
- Existing schema 0–3 skill XP/level statistics are migrated only when non-negative whole numbers are within the exact integer range of a `double` (up to 2^53); larger legacy values are treated as ambiguous and are not guessed.
- Profile saves retain a `.yml.bak` copy before replacing the primary file; a failed backup prevents replacement of the only known-good file. Isolated tests now cover schema 6 round-trip, corrupt/missing primary recovery, backup preservation, failed backup rotation and future-schema rejection.
- Profile loading can recover from a missing or invalid primary YAML file by reading the backup while preserving a damaged primary for inspection.
- Backup rotation validates the existing primary identity/schema first, so a damaged primary cannot overwrite the known-good backup.
- Added 35 focused test cases for exact long counters, overflow rejection, nested counter restoration, safe legacy migration, profile backup-source validation, reward-ledger validation, content metadata, generic ownership, item/content dependency and backup-aware profile deletion.
- Reward transaction ledger now validates canonical transaction IDs/states and keeps a `.bak` recovery copy; a damaged primary cannot overwrite a valid backup. Isolated tests cover state reload, duplicate protection, recovery of uncertain STARTED transactions without automatic replay and preservation of the good backup while replacing a damaged primary.
- The Nether Star profile now links to progression and skills; skill entries open a detail page, and the route safely reports when the skills module is disabled.
- Canonical content definitions now support namespaced IDs, kind (including a dedicated Sleeve category), schema version, display name, tags, finite numeric attributes, platform asset references and validated canonical behaviour/interaction/progression/reward extension references.
- Player profiles now persist generic owned content IDs for future creature, vehicle and equipment ownership while preserving the existing Sleeve ownership API.
- Player profiles now store multiple unique instances of the same content definition, each with its own UUID, level, exact XP, custom name, numeric attributes and string metadata. Instance IDs are stable and an instance cannot be silently retargeted to a different definition.
- Per-instance data is bounded (1,000 instances per player; 64 attribute and metadata fields per instance; 64-character custom names; 512-character metadata values). A definition cannot be released while instances still reference it, including Sleeve definitions.
- Per-player instance count and per-instance custom data sizes are bounded to protect profile files. A content definition cannot be released while player-owned instances of it remain.
- Built-in Platinum items carry both their existing legacy item ID and canonical content ID; legacy IDs can resolve through the compatibility registry.
- Content module now starts before the item module; the item module declares a hard dependency on content and uses its legacy identity registry for old-item resolution.
- Native skill actions are now connected for mining, farming, fishing, fighting, foraging, excavation, archery, defence, alchemy, enchanting and agility. Skill XP remains exact `long` profile data.
- Skill XP event handlers use the existing profile autosave/session-save path rather than forcing a synchronous YAML write for every block, hit or defensive action. A crash can therefore lose unsaved action XP up to the autosave interval.
- Block XP ignores player-placed and world-formed skill-relevant blocks during the current server session to reduce place/break and cobblestone-generator farming. This provenance cache is in-memory and resets on restart; durable block provenance remains future work.
- Alchemy XP is attributed to the most recent player who interacted with a brewing stand; the attribution is in-memory and is removed when that player quits.
- Corrected progression rollback so abilities granted by the failed transaction are removed without being converted into explicit staff/player locks.
- Profile existence now recognises recovery backups, and profile deletion removes the primary, backup and interrupted-write temporary files together. Negative schema versions are rejected.
- Added tests for schema 4 counter migration, invalid negative schemas, backup-aware deletion and the item module's content dependency.
- A YAML content loader scans `plugins/Platinum/content/*.yml`; malformed or duplicate files are rejected individually while later definitions continue loading. The field contract is documented in `docs/CONTENT_DEFINITION_SCHEMA.md`.

### Final integration completed in Batch 2
- Completed the source-level player journey across profile, action awards, progression/skills, reward transaction handling, canonical item/content identity, Nether Star profile/skills GUI, autosave/session persistence and audit/diagnostics.
- The Nether Star profile summary now displays the number of owned canonical content definitions and unique owned content instances; the skill menu exposes all 11 registered skills with individual detail pages.
- Reward-provider execution now isolates each provider failure and continues to the next independent provider. If any provider fails, the transaction is marked FAILED, the outcome is audited, and automatic replay remains blocked because a provider may already have applied a side effect.
- Economy audit-writer exceptions no longer convert an already-persisted balance transaction into a reported failure that could prompt a duplicate retry.
- Profile load/save failures are added to the diagnostics collector. Failed unload saves keep the profile loaded; autosave intervals are bounded to 30–3,600 seconds.
- Added an unversioned schema-0 migration fixture and a failed-reward non-replay test. Batch 2 now contains 35 focused test cases added or extended.
- Per-content behaviour/progression/reward engines and creature/vehicle lifecycle implementation remain future shared-content work (Batch 7), not a hidden Batch 2 dependency.
- Reward-ledger compaction is deliberately not automatic: pruning idempotency keys without a safe event horizon could allow old reward triggers to pay twice.

**Batch 2 source exit:** COMPLETE. The source journey is implemented and statically reviewed. The 35 focused tests are committed but have not been executed in a verified build. No clean build, verified JAR, Paper runtime boot, Java/Bedrock acceptance test or live-server change is claimed.

## Batch 3 — COMPLETE (source implementation)

### Survival, RPG and environment integration
- Existing thirst, stamina, body temperature, injury/condition, medical item, Blood Moon and Acid Rain foundations are now driven by elapsed-time-safe simulation calculations. The simulation interval is configurable from 5–300 seconds (10-second default); per-minute rates are scaled consistently rather than assuming each scheduler run represents one minute.
- Infection exposure and stage progression preserve elapsed time across configured stage boundaries; periodic infection damage uses interval crossing instead of floating-point modulo. Food-poisoning recovery, injury recovery, temperature changes, dehydration damage and thirst drain are time-scaled. Bleeding has its own one-second scheduler and configurable damage interval.
- Added independent switches for thirst, stamina, temperature, injuries, food illness and world events. Blood Moon, Acid Rain and medical recipes retain separate switches.
- Added 9 focused test cases: 7 survival simulation math cases and 2 survival configuration validation cases. Tests are committed but not executed in a verified build.
- Added typed configuration validation for survival rates, thresholds, probabilities, intervals, durations, protection values and feature switches. Invalid known values use safe in-memory fallbacks; no silent YAML rewrite.
- Survival event/player failures are reported through diagnostics. Per-player Acid Rain checks, per-world event processing and event HUD updates are isolated so an individual failure does not cancel the whole simulation task.
- Medical treatment now uses main-hand-only interactions, ignores cancelled events, snapshots affected conditions, persists the treated profile before consuming a supply, and restores in-memory condition values when saving fails.
- Medical recipes are tracked and removed at module shutdown. The Admin & Developer → Survival & Environment Nether Star page can toggle all six feature switches, Blood Moon, Acid Rain and medical recipes; recipe registration is reconciled immediately.
- The Survival menu shows disabled features clearly. The HUD now shows temperature and active condition count alongside enabled thirst/stamina values.
- Hot/cold biome classification covers Nether heat and additional ice/taiga/cold-ocean biomes. Temperature is bounded before simulation to recover safely from out-of-range stored values.
- Documentation added/updated: docs/SURVIVAL_CORE_BATCH_7.md, docs/PLATINUM_SURVIVAL_SYSTEM.md, docs/CONFIG_AND_FEATURE_MAP.md, ROADMAP.md, README.md, docs/START_HERE.md and this handover.

**Batch 3 source exit:** COMPLETE. The 9 focused tests are committed but have not been executed in a verified build. No clean build, verified JAR, Paper runtime boot, Java/Bedrock gameplay acceptance or live-server change is claimed.

## Next batch — Batch 4

Complete the native economy and commerce journey: durable transaction journal and idempotency, shop purchase/sale rollback, inventory delivery safety, Auto-Sell Chest and spawner transactions, and restart-safe two-player trade escrow. Keep public trading disabled until the transaction and restart recovery paths are implemented and verified.

## Preserved data and release boundary

- `server/`: 182 tracked files including three world folders. Preserve until a verified backup and separate Owner decision.
- `libs/`: 52 JARs plus two non-JAR files. Not declared as Gradle dependencies or packaged. Provenance/licences remain unverified; do not bundle or redistribute.
- `pom.xml`: retained as legacy compatibility metadata.
- No Git history rewrite, live MineKeep change, player/world data change, merge, release or deployment has occurred.


## Roadmap reconfiguration — 2026-11-10

A pre-Batch-4 completeness review expanded and clarified the remaining work. The authoritative detailed plan is [Master Roadmap](../ROADMAP.md); the feature inventory is [Master Feature-Gap Register](MASTER_FEATURE_GAP_REGISTER.md).

- **Batch 4:** economy, shops, marketplace, durable transactions, offline-safe delivery and restart-safe trading.
- **Batch 5:** combat, equipment, crafting, gathering, professions and encounter depth.
- **Batch 6:** onboarding, tutorial/handbook, configurable spawn village, quests, achievements/challenges, parties/guilds, homes/property and community.
- **Batch 7:** world/adventure systems, creatures/pets, ecology, vehicles/garages/racing and dynamic activities.
- **Batch 8:** Java/Bedrock presentation, accessibility, admin/operations, security, backups/restore, staging and private release candidate.

### Spawn village decision and implementation boundary

The plugin can place blocks and build first-party structures through Paper's world API. The planned village is a native, versioned blueprint/palette, not a mandatory WorldEdit schematic. It will include a configurable spawn anchor, plaza/fountain, welcome/tutorial building, merchant street, blacksmith, adventurers' guild, notice board and reserved stable/garage area.

This is planned for Batch 6, not built yet. Structure placement must be staff-previewed and confirmed, bounded per tick, restricted to an explicitly selected safe footprint, idempotent, protection-aware and reversible. It must never silently overwrite existing player builds or mutate the live MineKeep world. Initial acceptance belongs on a disposable staging world. Spawn routing and structure generation are separate toggles.

**Current development remains Batch 4 next.** This documentation update does not start Batch 4 or authorize live changes.

### Spawn village editor requirement added

The Batch 6 plan now explicitly requires a Nether Star Developer Centre **Edit Mode** toggle and **Save Changes** action, plus unsaved-change warnings, versioned blueprint snapshots, backup, undo/redo, preview, discard and restore. Blueprint saving is separate from world rebuilding. Dedicated developer permission is required; moderator role alone does not grant village editing. See the Master Feature-Gap Register.


## Batch 4 — IN PROGRESS (first implementation slice)

### Durable native economy journal
- Added an append-only, SHA-256-checksummed transaction journal at `plugins/Platinum/economy/transactions.log`.
- Each journal event records a canonical transaction ID, account UUID, direction, amount and exact before/after balances.
- A complete newline-terminated record is forced to disk before the provider reports the transaction as applied.
- Exact duplicate journal entries are idempotent; reusing an ID with different details is rejected.
- Startup replays journal entries missing from the YAML snapshot only when the stored balance exactly matches the recorded before-balance. Conflicting state fails closed instead of guessing.
- An incomplete final append is truncated to the last complete record. A checksum mismatch or malformed complete record fails closed and is preserved for investigation.
- If the journal append succeeds but the YAML snapshot refresh fails, the transaction remains committed and in-memory; startup can reconcile the durable journal into the snapshot. This avoids telling a caller that a committed transaction failed and prompting a duplicate retry.
- Added 6 focused journal tests for ordered reload, duplicate identity, conflicting reuse, torn-tail recovery, checksum corruption and balance-transition validation. Tests are committed but not executed in a verified build.

### Known boundaries / next work
- Journal compaction is deliberately not automatic. Removing old transaction IDs without a durable retention horizon could re-enable duplicate payments.
- The current YAML snapshot is not yet backup-rotated; malformed snapshot recovery and operator reconciliation tooling remain to be implemented. Complete journal corruption fails closed.
- Shop purchase/sale inventory changes still need durable offline-safe item delivery and compensation records; an in-memory inventory rollback is not crash-safe.
- Auto-Sell Chest ownership/stock/hopper/reclaim lifecycle still needs full restart and overflow acceptance.
- Spawner ownership, placement, reclaim and anti-farm controls need transaction-level verification.
- Two-player trade remains an in-memory session and must stay disabled until durable escrow and restart recovery are implemented and verified.
- No verified build, test execution, JAR, runtime or live-server change is claimed.


### Batch 4 — Auto-Sell Chest payout recovery hardening
- Auto-Sell Chest now computes a deterministic transaction ID from its world/block location, persisted sale sequence and eligible inventory fingerprint.
- Wallet credit occurs before stock removal. If the server stops after the durable credit but before the chest's empty state is saved, the next cycle repeats the same transaction identity; the native economy rejects it as a duplicate and the chest can safely finish clearing without paying twice.
- A successful or already-committed duplicate outcome is treated as paid; non-committed failures leave stock untouched.
- The sale sequence advances with the post-sale chest state. If the tile-state update fails, stock is restored in memory and the old sequence is retained so the same durable transaction can be reconciled.
- Added 3 pure identity tests. They are committed but not executed in a verified build.


### Batch 4 — crash-recoverable shop purchase delivery
- Added a durable purchase-order ledger at `plugins/Platinum/shop/purchases.yml`, storing order ID, owner, economy transaction ID, price, serialized item snapshot and state.
- Purchase intent is persisted before charging. A successful charge is recorded as PAID before item delivery.
- Delivered items carry a temporary per-order PDC receipt. The ledger is marked DELIVERED before that receipt is stripped; if the process stops between insertion and ledger acknowledgement, the next join can detect the receipt and avoid issuing another copy.
- PAID orders that have no receipt are retried on player join; if the inventory is full, the order remains pending and the player is notified.
- PREPARED orders are reconciled against the durable economy journal: committed debit becomes PAID; absent debit is cancelled.
- The shop module registers the delivery recovery listener. Purchase flow has a distinct PENDING_DELIVERY result.
- Added strict order-state transitions and a 100,000-order safety ceiling. Ledger corruption fails module startup rather than discarding purchase history.
- This is source-level recovery logic; actual Paper inventory/world save crash testing is still outstanding.


### Batch 4 — current implementation checkpoint
- Native economy: checksummed append-only write-ahead journal, forced durable commits, duplicate identity checks, torn-tail repair and conservative startup reconciliation. Journal lookup is exposed to dependent recovery workflows.
- Shop purchases: persistent PREPARED/PAID/DELIVERED/CANCELLED order ledger with serialized item snapshot, economy journal reconciliation, temporary item receipt marker and join-time retry for paid deliveries. Inventory-full orders remain pending rather than being silently refunded or discarded.
- Auto-Sell Chests: deterministic location/sequence/content transaction IDs; payout before stock clear; duplicate committed retries finish the clear without a second credit.
- Spawners: existing native owner-tagged whitelist and reclaim path retained; explosion/piston protection and anti-farm acceptance remain to be finished.
- Player trading: TradeModule is registered but explicitly disabled by `core.modules.trade.enabled: false`; persistent escrow source now records offers, return/transfer recipients, item receipts and restart cancellation. The Nether Star menu presents it as Coming Soon until tests and Paper restart acceptance pass. Durable two-player escrow is still a Batch 4 exit requirement.
- Marketplace sales now persist a sale intent and original slot/item snapshots before wallet credit. Exact source stacks receive a sale receipt; recovery checks the durable economy journal and completes the item removal or cancels an uncommitted sale. Source-level crash reconciliation is implemented but not runtime-tested.
- Tests added for journal, Auto-Sell identity, shop purchase/sale ledgers and spawner ownership. None are claimed as executed.
- No verified build, JAR, Paper runtime, Java/Bedrock acceptance, or live-server modification.


### Batch 4 — latest implementation update
- Marketplace pending paid deliveries now appear in yellow in the Nether Star menu, not as failed purchases.
- ShopModule registers the player-join delivery recovery listener. Purchase receipt markers remain attached until the DELIVERED state is durably saved.
- Native spawners resist entity/block explosions, fire and piston movement. Missing or malformed owner metadata fails closed; only the recorded owner or a Platinum administrator may reclaim a tagged spawner.
- Added tests for shop order reload/state transitions and spawner ownership rules. Tests remain unexecuted.
- Player trading remains disabled in config and unregistered. Marketplace sale crash recovery, durable two-player escrow, economy snapshot backup/reconciliation and journal retention/compaction remain unfinished Batch 4 exit work.


### Batch 4 — durable marketplace sale recovery (latest)
- Added a separate persistent sale-intent ledger at `plugins/Platinum/shop/sales.yml`, storing the owner, stable economy transaction ID, payout, source inventory slots, original item snapshots and sale state.
- Marketplace sales now persist PREPARED before touching player inventory, mark the exact source stacks with a temporary PDC sale receipt, and credit the wallet through the native idempotent economy journal.
- Recovery checks whether the wallet transaction committed. Uncommitted PREPARED sales are cancelled and their receipts cleared; committed sales reconcile exact source slots and remove the sold quantity without paying again.
- Partial-stack receipts remain until APPLIED/COMPLETE is durably recorded. If the inventory reduction was saved before the ledger state update, recovery recognises the reduced amount instead of removing it twice.
- Sale and purchase ledgers build per-owner pending indexes at startup, so player join/Marketplace recovery does not scan every completed transaction. Journal transaction lookup is now constant-time.
- Added tests for sale intent snapshot reload, state transitions and invalid sale quantities. Tests remain unexecuted.
- The Marketplace menu now retries pending paid deliveries and sale reconciliation when opened, in addition to player-join recovery.
- Known limits: both shop ledgers have bounded 100,000-record retention but no safe compaction yet; actual Paper inventory save ordering and crash/restart acceptance remain unverified.


### Batch 4 — economy snapshot recovery and limits
- Native economy balance snapshots now rotate a verified prior `balances.yml` into `balances.yml.bak` before replacement.
- Startup validates stored account UUIDs and non-negative, two-decimal balances. If the primary snapshot is malformed or semantically invalid, it is preserved as a uniquely named `.corrupt-<id>` file and the backup is restored without overwriting that backup.
- A missing primary can also be restored from the backup. If both primary and backup are invalid, startup fails closed rather than inventing balances.
- Snapshot writes preserve the last known-good backup when the current primary is corrupt.
- The transaction journal now enforces its 64 MiB limit before appending; it will reject new writes at the limit rather than create a journal that cannot be loaded at startup.
- No journal compaction is enabled. A safe retention/checkpoint scheme must preserve old transaction IDs so duplicate purchases/sales cannot be replayed.
- These recovery paths are source-implemented but not yet fault-injection or Paper-runtime tested.


### Batch 4 — persistent two-player trade escrow (source implementation)
- Replaced the unsafe in-memory-only item handoff with a durable YAML escrow ledger. Each offer is persisted before the source inventory is changed, with the source slot, owner, full item snapshot and a unique offer ID.
- Cancelling or restarting an OPEN session returns items to their original owners. A committed trade persists both recipient mappings before delivery begins.
- Temporary PDC escrow and delivery receipts allow recovery to distinguish items still in the original inventory from items already removed or delivered. Delivery is retried on login and periodically while players are online; full inventories leave items pending.
- Removing an offer creates a durable return operation. A returned offer is excluded from any later session commit.
- Ledger mutations roll back their in-memory state if the durable write fails, preventing a failed write from creating a phantom offer or partial commit.
- Added tests for restart cancellation, committed recipient routing, returned-offer exclusion and default-disabled configuration. Tests are committed but not executed.
- Trade remains disabled in `core.modules.trade.enabled: false` until source tests and Paper crash/restart acceptance are complete.


### Trade activation safety gate
- `core.modules.trade.enabled` defaults to false.
- `core.trade.escrow-verified` separately defaults to false.
- TradeModule refuses to start unless both gates are explicitly enabled. This prevents a config toggle alone from exposing unverified item-transfer code.
- Neither setting has been enabled on the live server.


### Batch 4 — final source checkpoint for this work pass
- Persistent trade escrow now has explicit rollback of in-memory YAML state when a durable write fails. A failed offer write cannot leave a phantom offer that a later commit could transfer.
- Committed transfers clean up stale source receipts on the original owner's next login; returned offers strip their escrow receipt; delivered item receipts are cleaned only after the ledger records DELIVERED.
- Trade activation requires both `core.modules.trade.enabled: true` and `core.trade.escrow-verified: true`. Both remain false by default.
- Auto-Sell Chest and native spawner protections remain source implemented; spawner engine limits use bounded spawn count, delay, nearby-entity cap and player range.
- Latest focused test additions cover economy journal, Auto-Sell transaction identity, shop order/sale ledgers, spawner ownership and trade escrow restart/recipient routing. None have been executed in a verified build.
- Latest trade hardening commit: `47fb26091ec0eb3c22eeb7255f333183d6083f71`.
- Current Batch 4 exit work remains: economy/admin reconciliation and suspicious-transaction monitoring; safe compaction/retention for journal and YAML ledgers; full failure-injection tests and Paper restart/dupe/overflow acceptance. No JAR or live deployment.


### Batch 4 — economy anomaly monitoring and trade cancellation hardening
- Added an advisory `EconomyRiskMonitor` for configurable high-value transactions and rapid transaction bursts. Signals are written to the existing audit log as `economy.suspicious.*` with `REVIEW_REQUIRED`; it does not block payments or automatically punish players.
- Defaults: high-value threshold 10,000.00; 8 transactions within 60 seconds. Both are configurable under `core.economy.monitor`.
- Monitoring memory is bounded to 20,000 tracked accounts and rapid-burst alerts trigger at the threshold crossing rather than on every subsequent transaction.
- Added focused unit tests for large-transaction signals, rapid bursts and invalid threshold configuration. Tests are committed, not executed.
- Hardened trade cancellation: the live session and escrow UI are no longer discarded until the cancellation/return state is durably written. Failed writes keep the escrow session locked and schedule bounded retries while the plugin remains enabled; startup recovery remains the final safety net.
- Added a failure-injection test proving a failed escrow write rolls back the in-memory offer instead of leaving a phantom transfer.
- This remains advisory monitoring, not a complete admin reconciliation dashboard. The append-only economy journal and YAML ledgers still need a safe, backup-coordinated retention/compaction design; the journal's 64 MiB limit currently fails closed rather than deleting history.


### Latest Batch 4 checkpoint — 2026-11-10
- Economy risk monitor is now wired into successful native transactions. Its thresholds are included in typed ConfigSchema validation, with safe defaults restored in memory if invalid.
- The separate trade escrow verification switch is also in ConfigSchema and remains false by default.
- Added tests for monitoring thresholds and safe config fallback.
- Added a trade cancellation failure-injection test. It verifies that a failed ledger write does not leave a phantom offer in memory.
- Latest branch HEAD observed: `dfa7225db362f7bf5ed5a5c67827fca8f62afbd9`.
- Source-level brace/string balance checks were clean for the files touched in this pass. This is not a Java compile or test result.
- No build/test execution, JAR creation, Paper runtime test, or MineKeep changes are claimed.


### Batch 4 follow-up — shop ledger failure consistency

`ShopOrderLedger` now snapshots its in-memory YAML state before creating an order or changing an order state. If the atomic file replacement fails, it reloads the prior snapshot before returning the error. This prevents later calls in the same server session from observing a phantom PREPARED/PAID/DELIVERED transition that was never persisted.

This is a source-level consistency fix only. The shop ledger still needs backup/recovery and bounded retention policy, and the new failure path has not been executed in a verified test run. It does not close Batch 4 acceptance.

### Current Batch 4 exit gate

Source implementation is substantially advanced, but Batch 4 remains **IN PROGRESS** until all of the following are addressed:
- Read-only economy/admin reconciliation report and staff-facing access path.
- A backup-coordinated checkpoint/retention design for the economy journal and shop/sale/trade ledgers. Do not truncate the journal or delete idempotency keys until replay from every retained backup is proven safe.
- Failure-injection coverage for shop ledger create/state transitions, economy snapshot/journal interruption, sale recovery and trade cancellation/delivery.
- Private Paper staging acceptance for purchase/sale crash windows, Auto-Sell Chest payout/stock recovery, spawner ownership/reclaim, trade restart cancellation, committed delivery, disconnects, inventory overflow and duplication.
- Review and verify the interactions between the native spawner, shop, economy and inventory systems.

Tests currently committed remain unexecuted; no clean build, JAR, Paper runtime verification or live MineKeep change is claimed. Trading stays disabled by both default-off activation gates.

### Batch 4 completion checkpoint — source implementation scope

The remaining staff reconciliation surface is now present as a read-only command: `/platinum economy reconcile`. It is gated by `admin.config`, summarizes the native append-only journal's transaction count, deposit/withdrawal counts and totals, and records a staff-view audit event. It does not edit balances, replay transactions, truncate records or mutate ledgers. The summary calculation has a focused unit test.

The shop order ledger now restores its prior in-memory YAML state when a durable create/state write fails. Existing trade escrow rollback/retry protections remain in place.

**Retention decision:** automatic journal/ledger compaction is deliberately NOT enabled. The current journal and ledgers preserve idempotency and recovery evidence; deleting history without a verified coordinated checkpoint across every backup could cause duplicate transactions or lost balances. The 64 MiB journal limit therefore remains fail-closed and requires operator maintenance before further transactions. This is an explicit safety decision, not an unfinished destructive cleanup task.

**Batch 4 source scope is considered implemented.** This does not mean release acceptance is complete:
- The committed automated tests have not been executed in a verified build.
- Paper staging restart/crash/overflow/duplication acceptance has not been performed.
- Java/Bedrock runtime behaviour has not been verified.
- Player trading remains disabled behind both default-off gates.
- No JAR has been produced or installed; no live MineKeep changes have been made.

Next stage is verification and defect correction, not production activation. Keep all production changes behind separate explicit approval.


## Batch 5 completion checkpoint — 2026-11-10

**Source implementation status: complete for the Batch 5 native gameplay tranche.** The branch now contains the following connected systems:

- **Combat rules:** profile-backed PvP combat tags with configurable duration and logout policy; tagged players cannot teleport by default, death clears the tag, and the default logout policy retains the remaining tag until expiry/reconnect.
- **Safe zones:** configurable world-space cuboids cancel player-vs-player damage when either participant is inside. The default region list is empty and must be configured with real world coordinates before any area is protected.
- **Damage and equipment:** the existing Platinum Sword continues to scale through Fighting mastery; an optional matching four-piece armour set mitigation modifier is available but disabled by default; elemental/environmental damage multipliers are configurable and neutral (1.0) by default.
- **Boss encounters:** persistent health-threshold phases for vanilla bosses and entities marked with the native `boss` mob rank; target-acquisition warnings; bounded, in-memory player contribution tracking with a maximum 50 Fighting XP total per encounter (only online contributors are paid when the boss dies); configurable bonus loot tables, empty by default.
- **Mob rank integration:** the existing native rank roller now recognises the `boss` rank. Boss rank spawning remains disabled by default; its chance and health/damage multipliers are configurable.
- **Gathering:** optional bounded vein mining and tree felling use the player's normal `breakBlock` path so each extra block still produces a normal block-break event for protection plugins. Both actions require sneaking, survival/adventure mode and a preferred tool; they are disabled by default pending staging acceptance, and chain size/radius are bounded.
- **Professions:** eleven profile-backed tracks (blacksmith, engineer, chef, alchemist, hunter, farmer, miner, fisher, merchant, explorer and forager), with configurable XP and anti-farm cooldowns. Rewards are linked to mining, mature crop harvest, logs/leaves, fishing, hostile kills, crafting, furnace refining, anvil repair, smithing, potion use, exploration and completed Marketplace purchases/sales.
- **Player UI:** the Skills page in the Nether Star menu now links to a profession progress page. The Admin & Developer Systems page also links to a Combat, Equipment & Professions control page for live feature switches (safe zones, boss phases, elemental affinities, armour bonuses, gathering, professions, boss-rank spawns, plugin teleports and logout policy). The page respects independent feature toggles.
- **Equipment progression:** the existing Forge upgrade identity and enchanting skill paths remain the native upgrade/enchantment foundation; vanilla anvil/grindstone repair is preserved. No new melee weapon catalogue was introduced.

**Safety defaults and limitations**
- Safe-zone cuboids are not pre-populated; configure `core.combat.safe-zones.regions` before expecting protection in a spawn area.
- Chain gathering and armour set bonuses remain off by default until private Paper acceptance.
- Boss rank generation remains off by default; bonus boss loot tables are empty by default.
- Elemental multipliers are neutral by default, so the new affinity layer does not alter existing balance until configured.
- The combat logout policy is non-punitive: `keep-tag` by default or `clear-tag` when configured. No automatic death or item-loss penalty is applied.
- The existing approved equipment scope remains Platinum Sword and Sleeve prototype; no expanded melee catalogue is included.
- Crafting/refining XP is implemented through vanilla crafting, furnace extraction, anvil and smithing station events; no new custom recipe catalogue is enabled in this batch.

**Tests added (not executed):** profession progression/curve, safe-zone bounds, combat-tag expiry/reconnect and boss phase/contribution calculations. No successful clean Gradle build, test run, Paper runtime test, Java/Bedrock acceptance or JAR is claimed.

**Production boundary:** no merge, release, deployment, MineKeep file change, config change or live data change has been performed or authorised. Keep all newly configurable systems on their safe defaults until the Owner has reviewed a verified private test candidate.


## Batch 6 pre-close checkpoint (superseded) — 2026-11-10

**Status: superseded by the Batch 6 completion entry below.**

Additional Batch 6 work now committed on `feature/standalone-core`:

- Spawn-village editor: dedicated developer capability; visible Edit Mode and unsaved-change count; save, undo, redo, discard, preview, confirmed air-only apply, blueprint backups, previous-version selection and backup restore. Session edits revert on logout, world change, inactivity, permission revocation and shutdown. Save and apply remain separate.
- Spawn safety: saved arrival point must have solid ground, two clear non-liquid blocks and be inside the configured region/world border. First-time onboarding can route to the configured spawn. Apply checks loaded chunks before block access, refuses to overwrite claims, invokes build/place protection events, refuses to apply while the editor has unsaved changes, and validates saved world/footprint.
- Player journey: first-join welcome and Player Handbook; three event-driven starter quests; daily, weekly and monthly challenges with stable UTC calendar keys; achievement milestones and durable achievement points; challenge/quest XP and bounded guild XP progression.
- Community: friends, parties, guilds, configurable guild size, owner/officer ranks, shared guild progression, collective daily/weekly guild challenges, mailbox and private player reports. A separate `platinum.moderator.reports` permission grants report review without granting `platinum.admin` or `platinum.developer`.
- Property: chunk claims, trusted builders, homes, furniture placement/pickup, opt-in public home visits and protection. Claims cannot overlap any part of the configured spawn-village footprint; unknown spawn protection fails closed. Home and public-visit teleport validate that the claim still exists and the arrival space is safe. Public visits default OFF and do not grant build access. Guild-shared build access ends if the property owner leaves that guild.

**Focused tests added (not executed):** `GuildProgressionTest`, `ChallengePeriodsTest`, and a moderator capability separation case in `CapabilityServiceTest`. These verify pure progression/period rules and permission separation only; they do not replace a build or Paper acceptance.

**Moderator workflow extension:** the separate `platinum.moderator.warn`, `mute`, `kick`, `tempban` and `reports` permissions now provide a least-privilege staff layer. `/platinum moderate` supports reason-recorded warnings, persistent timed chat mutes (up to 7 days), kicks, Paper profile temporary bans (up to 30 days), and removal of mutes or bans created by this moderation system. Moderators cannot sanction operators, administrators or developers; administrators retain override access. Reports, recent staff actions and warn/mute/kick/tempban selection are available in Nether Star Community pages. Moderators select a target and action in the GUI, then enter the reason privately in chat; `/platinum moderate` remains a staff shortcut. Granting `platinum.moderator` assigns the moderator role and its child capabilities; individual nodes can also be assigned separately. Staff permissions are assigned by the server permission system; Platinum does not auto-promote players.

**Remaining Batch 6 scope at this earlier checkpoint:** the guild bank and GUI acceptance were still open. Title unlocks/selections and cosmetic ownership were implemented in the later completion commits. The guild bank remains deliberately deferred until a durable atomic two-account transfer and recovery tests exist.


## Batch 6 source completion — 2026-11-10

Batch 6's scoped player journey, spawn village, quests, achievements, community and property source implementation is complete. The branch now also includes achievement title unlocks, persistent title selection/clearing, chat display application on join, and cosmetic collection entitlements persisted as canonical owned-content IDs. The Nether Star menu exposes the title collection and server-authoritative selection.

The spawn-village editor, property claims/protection/homes/furniture, quests/challenges, community/guilds, mailbox/reports and moderator workflows are implemented in source. This is not a claim of build, runtime or feature verification.

**Explicit safety deferrals:**
- Guild bank is moved to the economy transaction extension. The current provider commits one account mutation per transaction; a chained debit/credit is not an atomic transfer and could strand funds after a crash. Do not expose it until a single durable two-account journal transaction and recovery tests exist.
- Cosmetic entitlements are saved, but resource-pack visual rendering/equipping moves to the presentation batch.
- End-to-end property, spawn editor, community and title GUI acceptance moves to Batch 8 staging verification.

See [Batch 6 Completion](BATCH_6_COMPLETION.md) for the full implementation inventory, evidence labels and acceptance checklist.

**Batch 6 handoff (superseded):** Batch 7 has since been source-completed; see the Batch 7 completion entry below. Build/test execution, Paper runtime acceptance, JAR creation, merge/release and MineKeep changes remain separate and are not authorised by Batch 6 completion.


## Batch 7 source completion — 2026-11-10

**Status: first playable world/adventure vertical slice complete; verification pending.**

Implemented on `feature/standalone-core`:
- Native Adventure module: hostile creature bestiary, first-discovery tracking, biome exploration, registered vanilla tameable companions with owner checks, configurable companion cap and sneak-interact sit/follow control.
- Rotating Wildlife Survey activity with bounded target catalogue, duration/interval/goal clamps, profile-backed per-player progress and save-before-reward completion.
- Native Vehicle module: profile-owned starter minecart, rail-only deployment, clear-space check, persistent owner marker, owner-only entry/damage/destruction and duplicate prevention across loaded worlds.
- Marker-based racing: gold start → emerald checkpoint → diamond finish, persistent completion/best-time counters and save-before-XP reward. Pure checkpoint-order rules have three focused tests committed.
- Nether Star Adventure & Bestiary page, Garage action and Admin & Developer Adventure/Vehicle toggles.
- All Batch 7 feature switches default OFF. No world blocks are generated or changed.

**Explicit future expansion:** authored custom creature models/spawn tables, pet storage/recall/loyalty/abilities, full habitat ecology/migration/seasons, invasions/meteor/world-boss director, custom free-driving vehicles/physics/fuel/repair/upgrades, course editor and race leaderboards remain in the master feature-gap register. Current vehicle is a rail-bound minecart, not a car.

See [Batch 7 World & Adventure](BATCH_7_WORLD_ADVENTURE.md) for implementation inventory, boundaries and staging acceptance.

**Verification remains outstanding:** clean Gradle build, full tests, disposable Paper 26.1.2 boot, Java/Bedrock acceptance and a verified JAR. No merge, release, production config change or MineKeep deployment was made.

**Historical checkpoint:** Batch 8 was next at this earlier Batch 7 checkpoint and is now source-complete. Current handover: Batch 11 source-complete; Batch 12 is next. Keep release and live-server operations separate and Owner-approved.


## Batch 8 source completion — 2026-11-10

**Status: source hardening and release-preparation documentation complete; verification remains open.**

- Legacy mechanics startup now runs as an isolated bootstrap stage; its failure is recorded without suppressing the native module registry or later startup stages.
- Native reward-ledger construction is independently guarded and diagnosed so unrelated modules can continue if it fails.
- Reviewed module wiring, feature defaults, menu/permission safety boundaries, profile/economy recovery notes, pack tooling and the private build workflow.
- Added [Batch 8 Completion](BATCH_8_COMPLETION.md) with the integration audit, cross-platform boundaries, backup/restore procedure, private candidate acceptance gates and explicit deferrals.
- Updated the master roadmap and release-readiness handover to reflect Batch 7 and Batch 8.

**Not claimed:** successful clean build/test, verified JAR/checksum, Paper runtime acceptance, Java/Bedrock device acceptance, or automated whole-server backup orchestration. The workflow is prepared to retain evidence when a runner executes successfully; a runner setup failure with no job steps is skipped as infrastructure noise, not treated as a code result.

**Release status remains NOT READY.** No merge, release, public publication, production config change, player-data migration or MineKeep deployment was performed or authorised.


## Branch consolidation checkpoint — 2026-11-12

**Active branch:** `master`

**Source-only commits in this checkpoint:**
- `00a3cf2c98442acaed77e65226c188a2cfba26b3` — main Platinum menu now opens as a 54-slot double-chest inventory.
- `9161a474ea4e105de3620878ff4acb411c02beb5` — thirst and stamina are fixed HUD rows above the rotating PLAYER/SURVIVAL panel.
- `1f484c6d167fd0d052ebe1b3977d016ce4eebb38` — branch comparison and selective-recovery findings recorded in UI preservation audit.

**Branch comparison results:** the dual-world legacy architecture line has 160 unique commits / 64 changed files; the compile-fix line has 77 unique commits / 34 changed files; the pre-test snapshot has 48 unique commits / 29 changed files. The cross-platform foundation branch is already an ancestor. No branch was merged wholesale.

**Selective recovery priorities:**
1. Explorer/World Atlas package (43 Java files and 17 focused tests in the legacy architecture comparison), subject to current API/registration/config/permission compatibility review.
2. Legacy Platinum menu parity: old menu routes include VIP Ender Chest, Sell Items and suicide confirmation; actual old DeluxeMenus export is still required to prove the complete list. Existing current routes must be retained.
3. EconomyShopGUI migration: uploaded export has 1,580 product entries, 1,452 sell-enabled, 1,571 buy-enabled, with metadata variants. Do not flatten or overwrite current native catalogue.
4. Dedicated SellGUI deposit workflow with preview, confirm/cancel and restart/disconnect recovery. Current shop's ordinary menu click/drag protection remains intentional until this dedicated page exists.
5. Review old spawn/survival/shop-ledger changes individually; current implementations are newer in several places and must not be overwritten by snapshot files.

**Verification boundary:** no Gradle build, tests, JAR packaging, disposable Paper runtime, MineKeep deployment/install/restart, live configuration change, or player-data migration was performed. The build hold remains active. The 54-slot menu and static HUD changes are committed source but remain unverified until an Owner-approved verification window.


## Continued consolidation — shop migration design — 2026-11-12

- Current native shop source was inspected. `ShopService` supports configured product IDs, categories, material, bundle amount, buy/sell prices, display name and spawner type. Its current sell matcher explicitly skips metadata-bearing stacks, so it cannot safely cover the complete EconomyShopGUI export.
- Current menu click/drag handlers intentionally cancel player-inventory movement for every normal `MenuHolder`. This is correct for browse/navigation pages; a dedicated SellGUI page needs a narrowly scoped exception rather than weakening all menus.
- Current `ShopSaleLedger` protects exact main-inventory slot snapshots for single-product sales. It must not be naively reused for a separate deposit inventory. SellGUI needs durable escrow and cancel/close/disconnect/restart return handling.
- Added `docs/SHOP_CATALOGUE_MIGRATION_AND_SELLGUI_PLAN.md` specifying the 1,580-entry migration, metadata-aware identities, exact decimal prices, buy/sell flags, deterministic reconciliation, escrow states and acceptance tests.
- No EconomyShopGUI entries have been imported into the live native catalogue; no live server configuration or economy values changed.
- Next code slice should be a versioned metadata-aware product identity model and deterministic importer/parser with report-only output. Only after that should the dedicated escrow SellGUI be implemented. This avoids losing the 128 sell-disabled entries, variant distinctions, or source prices.
- Build/test/JAR/Paper/MineKeep verification remains paused.


## Explorer / Atlas recovery checkpoint — 2026-11-12

**Recovered into standalone source:**
- Explorer discovery registry/service/store and record models.
- World Atlas landmark catalogue/listener and reward ledger.
- Personal waypoint store and `/atlas` command.
- Explorer's Scope listener/service.
- Conservative loaded-chunk scanner interfaces, budget/scheduler and deny-all protection adapter.
- Nine focused Explorer/Atlas regression tests.

**Native integration:**
- `ExplorerModule` registered with the first-party module registry.
- `/atlas` bound during command bootstrap.
- `platinum.explorer.atlas` permission added with default player access.
- Safe opt-in config defaults added: landmark discovery disabled; Scope disabled.
- Automatic chunk scanning remains dormant and protection adapter denies all scan access. No forced chunk loads or background discovery scans are enabled.

**Verification:** source has been committed but not compiled or tested. Nine recovered tests are present but unexecuted. Build/test/JAR/Paper/MineKeep hold remains in force.

**Next source consolidation slices:** legacy menu parity and original DeluxeMenus import; then metadata-aware EconomyShopGUI catalogue migration/importer; then dedicated SellGUI escrow/confirmation workflow. Continue comparing old spawn/survival and economy changes without replacing newer current implementations.


## Atlas main-menu integration — 2026-11-12
- Added World Atlas to the main Platinum menu and a read-only player journal page for current-world discoveries and waypoint count.
- Normal menu click/drag protection is unchanged. The Atlas page is navigation-only.
- Build and runtime acceptance remain pending Owner approval.


## Metadata-aware shop product source slice — 2026-11-12
**Implemented in `ShopService.java`:**
- Optional serialized Bukkit ItemStack template for metadata-bearing variants.
- Product buy/sell enable flags and per-product permission.
- Template material/amount validation at catalogue load.
- Sell matching now checks item similarity against the product template rather than base material alone.
- Existing plain vanilla catalogue behaviour and old ShopProduct constructor shape are retained.

**Not complete:** no EconomyShopGUI ZIP importer/report, no migration of the 1,580 legacy entries, no SellGUI deposit escrow. Metadata round-trip is not verified until the supported Paper version's serialization is tested. Build and tests remain on hold.


## Legacy VIP perk recovery — 2026-11-12
- Restored the permission-gated VIP Ender Chest menu destination from the legacy menu branch.
- Added the `core.vip.ender-chest.enabled` config switch; default enabled, still requires `platinum.vip`.
- Did not restore the legacy suicide action. Existing server shop selling remains catalogue-based; SellGUI drag/drop remains outstanding.


## Additional legacy menu parity — 2026-11-12
- Restored the VIP Ender Chest shortcut (requires `platinum.vip`, plus `core.vip.ender-chest.enabled`).
- Confirmed the current HUD/display settings shortcut already existed; avoided adding a duplicate.
- Restored Jobs & Professions at its own main-menu slot with module/profile checks.
- Kept the old suicide-confirmation action out of the current menu.
- Dedicated SellGUI drag/drop remains outstanding; current catalogue selling is still bundle-based.

> **Profile/reward/property persistence follow-up (2026-11-12):** Added parent-directory path validation to profile load/save/delete and reward ledger load/persist; property storage now has a 16 MiB bound and parent/temp/backup checks. Profile primary backup rotation now checks the no-follow safe-file helper instead of following a symlink when deciding whether to rotate the current file. Added tests for profile symlink-primary recovery without reading/rotating its target, profile/reward/property symlinked parents and oversized property recovery. Commits: `54c5afb`, `7f09710`, `a176bde`, `0a72ac6`, `a9e5e81`, `13f5399`, `90503b3`, `96dfae5`, `4e2e34a`. Source-only/unverified.


> **V2-01 Part 8 feature evidence audit (2026-11-12):** Added [Part 8 — Feature Evidence and Acceptance Baselines](PLATINUMBRIDGE_V2_01_SOURCE_AUDIT_PART_8_FEATURE_EVIDENCE_2026-11-12.md). Concrete source and authored test paths were checked for character builds, skills, professions, item identity, mob profiles, survival, quests/dialogue, dungeon waves, Atlas bookmarks and spawn-village editing. Key distinction: progression engines exist, but the full gameplay catalogue and player journeys are not yet complete; current Crypt/Arena activities are wave challenges, not isolated instances. No code changes, build/tests, runtime, merge, deployment or MineKeep changes. Continue V2-01 on this same branch.


> **V2-01 Part 9 consolidated remaining audit (2026-11-12):** Added [Part 9 — Consolidated Remaining Source Audit](PLATINUMBRIDGE_V2_01_SOURCE_AUDIT_PART_9_CONSOLIDATED_REMAINING_AUDIT_2026-11-12.md). This brings together module lifecycle/resource ownership, dependency graph risks, command/menu/capability routing, persistence and cross-store recovery, world ownership, Java/Bedrock and adapter limits, and stale-document reconciliation. Static audit findings are consolidated; no builds/tests/runtime/deployments/merges/MineKeep actions were performed. V2-01 must not be called release-verified. Next step, when authorised, is disposable staging verification.


## Owner-facing Phase 2 started — Character Progression and RPG (2026-11-12)

The Owner approved starting Phase 2 from the new 12-phase roadmap. This owner-facing Phase 2 is Character Progression and RPG. It maps to the detailed technical V2 plan's V2-08 work package; preserve the existing technical batch numbering rather than renumbering historical V2 phases.

Added [Phase 2 — Character Progression and RPG Source Audit](PLATINUMBRIDGE_PHASE_2_CHARACTER_PROGRESSION_RPG_AUDIT_2026-11-12.md). The initial read-only pass inspected overall XP/levels, independent skills, the fixed six-node character build, three specialisations, derived attributes, prestige, ability unlocks, gameplay award hooks, profile persistence, commands/menus, leaderboards and adjacent profession progression.

Initial findings include overlapping skill-XP award paths between progression gameplay and professions; configurable skill catalogues can disagree with fixed award hooks; progression reward paths rely on a global reward manager that can be unavailable; the build tree and specialisations are hard-coded; prestige is not a repeatable player journey; XP-cap policy and derived-stat consumers need decisions/tracing.

**Phase 2 status:** started; initial source inventory/gap identification complete. Current estimate 15%. Detailed reward-source mapping, attribute/class/build design, prestige policy and feature acceptance criteria remain open. No source code, build, tests, Paper/Bedrock runtime, merge, deployment, MineKeep or live data changes were performed. Continue documentation/source inspection only until a separate implementation or verification approval.


> **Phase 2 follow-up source pass (2026-11-12):** Extended the RPG audit to quest rewards, daily/weekly/monthly challenges, Event Director participation rewards, boss contribution calculations and staff XP adjustments. Quest/challenge/event XP uses `ProfileRewardTransaction`; movement and hostile-mob progression rewards use `RewardTransactionLedger`; staff adjustments use direct save-and-rollback logic. Boss contribution calculation is present, but complete runtime reward wiring was not established. Updated Phase 2 estimate to 20%. No code, build, test, runtime or live-server changes.


> **Phase 2 follow-up — derived stats and test-source coverage (2026-11-12):** Traced the six derived attributes into selected combat, survival, profession, ability, forge and HUD sources. No runtime consumer was found in those inspected paths; the character-build menu displays the values. A shared stat-provider and explicit gameplay-consumer design is required before these bonuses can be considered functional. Existing unit-test sources cover progression curves, skill curves, build arithmetic/respec/prestige, professions, leaderboards and reward transactions, but were not executed. Default profession catalogue has 12 entries while the fixed leaderboard profession list has 11, omitting at least one profession. Phase 2 estimate updated to 25%. Repository-wide consumer search and remaining design work stay open.


> **Phase 2 follow-up — classes, skill definitions and caps (2026-11-12):** No dedicated class/subclass/multiclass service or authoring catalogue was found in the inspected source inventory. The generic content registry has no CLASS or SKILL_TREE kind and is not yet a class framework. Skills currently load a configurable ID list with one shared curve, not rich per-skill definitions. Overall and skill levels cap, but cumulative XP may continue increasing; prestige is a one-time maximum-level milestone rather than a repeatable cycle. These policies are added to the Phase 2 design backlog. Estimate remains 25%.


> **Phase 2 follow-up — reward-source and anti-farming audit (2026-11-12):** Extended the source trace across Native Skills, Professions, QuestService, Event Director and boss rewards. Confirmed same-action skill-XP overlaps for mining, farming, foraging, fishing, fighting and enchanting because ProfessionModule awards linked skill XP on actions already handled by ProgressionGameplayModule. Confirmed the profession Hunter path does not apply the general hostile-mob spawner exclusion, and the profession block-break path does not consult the Native Skills placed-block tracker. Custom bosses that are Bukkit Monsters can stack general kill, Hunter-linked Fighting and boss-contribution Fighting rewards; vanilla bosses use the separate contribution route. Quest/challenge XP, Guild XP, achievements and Event Director claims were separated as distinct reward layers. Added a reward ownership matrix and a shared reward-source registry requirement to the Phase 2 audit. Phase 2 estimate updated to 30%. Documentation/source inspection only; no code, build, tests, runtime, merge, deployment or MineKeep changes.


> **Phase 2 follow-up — XP currency boundaries and attribute consumers (2026-11-12):** Vehicle race completion grants vanilla Minecraft XP via Bukkit `Player.giveExp` (default 25; configurable 1–250), while Forge upgrade costs consume Platinum XP. These currencies must be labelled separately; do not silently convert the race reward. Additional bounded consumer inspection found Combat uses weapon/armour/elemental modifiers, Survival maintains a separate 0–100 stamina pool, Movement abilities check independent Agility skill level and charge that separate stamina pool, and no CharacterBuildService-derived health, stamina, damage, defence, mining-speed or gathering-yield consumer was found in the inspected paths. Phase 2 estimate updated to 32%. Source inspection and documentation only; no code, build, tests, runtime, merge, deployment or MineKeep changes.


> **Phase 2 follow-up — dungeon reward audit (2026-11-12):** Dungeon clear awards 50 Platinum XP per online participant through `ProfileRewardTransaction` using a unique run claim key; accepted Dungeon Delver quest completion adds a separate 150 Platinum XP reward. Dungeon mobs are Monsters and can also receive ordinary kill XP plus Hunter-linked Fighting rewards. Found an offline participant gap: participants offline at final completion are skipped with no pending reward or join-time recovery path. The 50 XP transaction and quest progress are separate commits, so quest-progress save failure can leave the direct XP reward committed without the quest progress. Phase 2 estimate updated to 34%. Source inspection/documentation only; no code, build, tests, runtime, merge, deployment or MineKeep changes.


> **Phase 2 follow-up — additional reward destinations and leaderboard scope (2026-11-12):** Continued source inspection found distinct Guild XP, companion XP, Atlas points and two vanilla Minecraft XP reward paths. Quest completion grants Platinum XP/achievement progress and separately attempts +10 Guild XP; challenge completion separately attempts +5 Guild XP. Guild daily/weekly challenges award 100/250 Guild XP. Nearby active companion progression awards default 5 companion XP per qualifying monster kill to the nearest eligible companion, stored on its profile content instance. Atlas landmark discovery grants default 1 durable Atlas point through a separate world/profile/player/discovery ledger, explicitly separate from global currency and shared character XP. Vehicle races (default 25) and Wildlife Survey completion (default 50) award vanilla Minecraft XP through Player.giveExp after their progress/stat save, leaving a potential crash gap before delivery; messages currently say only XP. Leaderboards are live-session only, honour profile opt-out, and hard-code catalogues (profession list omits enchanting). Phase 2 estimate remains 34% pending remaining reward call-site closure and design work. Source inspection/documentation only; no code, build, tests, runtime, merge, deployment or MineKeep changes.


> **Phase 2 follow-up — shared reward-provider pipeline (2026-11-12):** Inspected the legacy RewardProvider/RewardsManager path and confirmed it shares the durable RewardTransactionLedger used by native movement/hostile-mob progression and boss reward transactions. Stable transaction IDs are at-most-once: STARTED/FAILED entries are not auto-replayed, and partial provider success requires operator reconciliation. The legacy compatibility overload creates a random transaction ID per call and therefore does not protect retrying callers. RewardsManager computes a generic 10.0 base value with step-count multipliers and passes it to providers; it is not inherently Platinum XP. Platinum.java constructs the manager, but no first-party provider registration was found in the inspected bootstrap; external registration remains unverified. LevelAPI and SkillsAPI are read-only. No implementation/build/test/runtime/deployment work.


> **Phase 2 follow-up — quest objective and commerce source audit (2026-11-12):** Traced native QuestService objective listeners: wood/log breaks, Monster kills, fishing catches, ore breaks, crafting events, first-time biome discoveries, Villager interactions, bed sleep, brushing suspicious blocks, buried-treasure chest discovery; plus dungeon, event participation and mailbox message-send adapters. A single activity can advance accepted quest + matching rotating challenge + matching Guild challenge. New anti-farm gaps: QuestService monster objective has no spawner exclusion; wood objective has no placed-block provenance check, so corresponding Guild challenges inherit those gaps. AdventureModule and QuestService separately record biome discoveries. Merchant profession receives default 1 XP after successful player shop buys and sells; Auto-Sell Chest, player marketplace settlement and Guild Bank transfers do not call that callback in inspected paths. Property/social actions award first-time achievements (+10 achievement points and cosmetic), not Platinum XP. Phase 2 estimate 36%; source/docs only, no code/build/test/runtime/deployment.


> **Phase 2 follow-up — progression UI and catalogue audit (2026-11-12):** Current menus show overall Platinum XP/level, individual skill progress, character build/derived values, professions/active job and live-session leaderboards, but no unified reward history/activity timeline or pending-reward inbox was found in the inspected progression UI. Handbook incorrectly says completed quests award vanilla XP; QuestService actually grants Platinum XP. Profession menu has 11 slots for a 12-profession default catalogue and therefore hides the final sorted entry (Miner); leaderboard hard-coded profession totals separately omit Enchanting. Future screens and rankings should derive from active catalogues and include transparent reward history/source labels. Phase 2 estimate 37%; documentation/source inspection only.

> **HUD/navigation follow-up — 2026-11-12:** AtlasCommand already supports `/atlas waypoint add|list|remove|compass`; the compass action directly calls `Player.setCompassTarget` with the caller's saved waypoint. Atlas waypoints are private and scoped to player + world + world profile, with bounded durable storage (25 per player/scope). Configured Atlas landmarks currently trigger proximity discovery and Atlas points but the inspected listener does not expose landmark compass selection. No central navigation-target coordinator or restore/stop flow exists in this Atlas path. Separate player-finding compass behaviour has not yet been located; full source search remains open. HUD spec now proposes a display-only Platinum XP bar overlay that must never mutate real vanilla XP, plus explicit navigation ownership and Java/Bedrock acceptance tests. Phase 2 RPG estimate remains 37%; this is an additional HUD/navigation specification update, not Phase 2 implementation. Source/docs only; no build/test/runtime/server changes.


> **Autonomous batch workflow adopted (2026-11-12):** The Owner asked to stop requiring a separate “continue” prompt after every small task. Follow [Autonomous Batch Workflow and Master Checkpoint](PLATINUMBRIDGE_AUTONOMOUS_BATCH_WORKFLOW_AND_CHECKPOINT_2026-11-12.md): progress through dependency-ready source-audit/planning batches consecutively, group routine documentation updates, and checkpoint at meaningful gates. V2-00 is complete; V2-01 has consolidated parts 1–9 but remains distinct from runtime/release verification. Owner-facing RPG Phase 2 remains 37%. Exact resume point: complete the repository-wide player-finding compass trace and verify pinned Paper display-only XP-bar API; then continue remaining V2-01 audit gaps. No source implementation, builds, tests, merges, releases, deployments or MineKeep changes are authorised.


> **Build work started — V2-02A (2026-11-12):** Added the shared `FeatureRegistry` foundation and integrated feature declarations/resolution into `PlatinumModule`, `ModuleRegistry` and `ModuleContext`. It resolves owner-module state, config defaults/overrides, feature dependencies, missing dependencies and cycles; exposes immutable snapshots and a feature-gated listener registration helper. Added focused JUnit coverage. Existing gameplay modules have not yet migrated their nested config switches, so no existing feature behaviour/configuration has been changed. CI compile/test/JAR verification is pending. The Owner explicitly authorised source implementation and build verification on this active branch; no merge, release, paid service or MineKeep/live-server change is authorised. Next: V2-02B representative feature migration and disabled-resource checks, then V2-02C; proceed toward V2-05 (technical Phase 2, player identity/profile/onboarding) as the session target. 5 Sleeves remains excluded.


> **V2-02B — representative feature migration (2026-11-12):** HUD now declares `hud.core`, sidebar, nameplates, player health, mob tracker, boss bars and action bars through FeatureRegistry. The global HUD-off state skips its shared listener and refresh task; individual channels respect resolved feature state plus existing per-player preferences. Explorer now declares Atlas landmark discovery and Explorer Scope with their existing opt-in config defaults; their dedicated listeners use `registerFeatureListener` and are not registered when disabled. No config paths/defaults, world ownership, compass tracking, XP display, reward, economy or player-data behaviour was changed. Added declaration tests. Full CI compile/test/JAR verification remains pending because the first workflow attempts failed before a runner began; retry status is being checked. Next: V2-02C readiness/diagnostics and dependency impact, then V2-03/04 toward V2-05. 


> **V2-02C1 — module readiness and dependency impact (2026-11-12):** ModuleRegistry now retains the startup dependency graph and exposes required/dependent module queries. The existing capability-protected `/platinum modules` report now includes feature readiness; `/platinum modules <module-id>` gives a read-only dependency impact view and lists owned features/reasons. Added focused dependency-query tests. This is not a hot-reload or module-toggle command. Full CI verification remains blocked because GitHub Actions jobs are failing before runner steps start; local JDK21 smoke checks do not replace the Java25/Paper project build. Next: V2-02C2 readiness/health and profile foundations, then V2-03/04 toward V2-05.


> **Phase 1 V2-02 source implementation complete (2026-11-12):** V2-02A FeatureRegistry, V2-02B HUD/Atlas feature migration and V2-02C1 read-only module/feature readiness plus dependency-impact diagnostics are committed. Server-mode presets/first-run setup have been moved to V2-07A to keep V2-02 focused on module architecture. Full Java25/Paper CI remains unverified because Actions jobs fail before runner steps begin.
>
> **Phase 1 V2-03A — canonical identity contract (2026-11-12):** Added typed IdentityKey for player, content definition, item, content instance, world, server and server-scoped player identities. Added adapters to PlayerProfile, ContentInstance, ItemIdentityService and WorldProfileContext. Existing persisted UUIDs, PDC keys, ContentIds, world assignments and legacy mappings are unchanged. Added unit tests and a limited local JDK21 smoke compile/run; full Java25/Paper CI remains pending. Current model still has one player profile/character per UUID and no complete cross-server identity provider. Next: V2-03B schema/migration contracts, then V2-03C transaction/idempotency contracts.


> **Phase 1 V2-03B — schema migration contract (2026-11-12):** Added `SchemaMigration` and `YamlSchemaMigrationChain` with sequential N-to-N+1 migration steps, strict version validation, immutable result reporting and in-memory-only transforms. Tests cover sequencing, no-op current schema, future/negative/malformed versions, missing/duplicate/non-sequential steps and failure handling. Existing PlayerProfile schema6 compatibility, economy journal record versions and Atlas/community/property/shop/marketplace persistence formats are deliberately unchanged. Full Java25/Paper CI remains blocked before runner startup. Next: V2-03C transaction/idempotency contract and cross-store recovery audit.


> **Phase 1 V2-03C1 — typed transaction IDs (2026-11-12):** Added namespaced `TransactionId` with random and deterministic constructors, stable parsing, a maximum serialized length compatible with existing ledgers, and profile-safe claim keys. Added typed overloads to RewardTransactionLedger, EconomyJournal and ProfileRewardTransaction while retaining all String APIs. Tests cover deterministic retry IDs, namespace separation, typed ledger/journal/profile paths and invalid IDs. Existing stored IDs were not rewritten. Limited JDK21 smoke compile/run passed; full Java25/Paper CI remains blocked before runner steps. Next: V2-03C2 cross-store recovery and crash-boundary audit.


> **Phase 1 V2-03C2 — cross-store recovery audit (2026-11-12):** Inspected Marketplace settlement and parcel delivery, Shop purchase/sale, PlayerTrade escrow, Guild Bank transfers, Forge upgrades, Property claims/furniture and profile reward commits. Existing systems already use several good intent-before-effect and recovery patterns. Main gaps are short-window Guild Bank operation IDs, typed IDs not yet adopted across major call sites, lack of fault-injection coverage, and Forge compensation/refund state not being a durable first-class workflow. No persisted formats changed. Next: V2-03C3 typed ID adoption, then V2-03C4 crash-point tests.


> **Phase 1 V2-03C3 — typed transaction IDs at safe call sites (2026-11-12):** Added typed EconomyService overloads for deposit, withdraw, transfer and transaction lookup. Adopted TransactionId at Shop purchase and Forge debit while preserving exact existing serialized IDs `shop:<uuid>` and `forge:<uuid>`. Added wire-format regression coverage. Marketplace settlement, Shop sale and Guild Bank were deliberately left on existing String IDs because their current wire formats/semantics are not directly representable without changing persisted keys. Full Java25/Paper CI pending. Next: V2-03C4 crash/fault-injection recovery tests.


> **Phase 1 V2-03C4 — recovery test coverage (2026-11-12):** Added ShopTransactionRecoveryTest covering purchase PREPARED/PAID/DELIVERED and sale PREPARED/APPLIED/COMPLETE state across independent ledger instances, exact transaction IDs and inventory snapshots, and invalid transition rejection. Existing MarketplaceLedgerTest already covers durable settlement reservations, parcel receipts, concurrency and backup recovery. Tests are authored but not yet executed; full service-level crash injection for economy/inventory/PDC boundaries, Trade and Forge remains open.


> **V2-03 phase exit (2026-11-12):** Shared identity, schema migration and transaction primitives are in place; typed IDs are adopted at safe Shop purchase and Forge debit call sites; Marketplace/Shop/Trade/Guild Bank/Forge/Property recovery boundaries are documented; Shop ledger recovery tests have been authored. Decision: do not add a global transaction coordinator because Bukkit inventory, economy providers, profile storage and domain ledgers cannot be made one atomic store. Preserve store-specific recovery and receipts. Full Java25/Paper26.1.2 verification and service-level fault injection remain open. Next phase batch: V2-04 shared permissions, events, API and configuration.


> **Phase 1 V2-04A — platform contract audit (2026-11-12):** Existing module lifecycle, FeatureRegistry, ModuleContext resource cleanup, CapabilityService, command gates, GuardedEventRegistrar, Bukkit event registration, public API and config validation were inspected. Strong foundations exist in module/feature lifecycle and guarded listener registration. Gaps: authorization remains mixed between capabilities and direct permission/role checks; no versioned root API; no dedicated public custom domain events; ConfigSchema covers typed primitive values but not every service-specific string/list/enum; reload has no general module prepare/rollback lifecycle. Recommended V2-04B–F batches are recorded in the platform audit. No code changes in this audit.


> **Phase 1 V2-04B — capability catalogue and authorization boundaries (2026-11-12):** Added 13 domain-specific admin capability IDs, mapped to the existing `platinum.admin` permission so no server grants/defaults change. Staff commands now request specific IDs for survival supplies, events, economy, marketplace, shop, skills, progression, abilities and plugin inventory. Confirmed service-level gates in Community moderation, SpawnVillage editing, DeveloperSettings and AbilityService; Atlas retains its player permission. Added role-separation regression tests. Source implemented; CI pending. Next: V2-04C versioned read-only PlatinumApi.


> **Phase 1 V2-04C — versioned public API (2026-11-12):** Added public `com.platinum.api.PlatinumApi` v1.0 and an internal read-only implementation registered through Bukkit ServicesManager after module startup and unregistered during shutdown. Exposes immutable module/feature snapshots, feature-enabled checks, current capability checks and progression snapshots (self or admin-authorised inspection only; loaded profile only; server-thread enforced; no profile I/O). Added contract tests and integration documentation. Existing RewardProvider, LevelAPI and SkillsAPI remain intact. Source implemented; automated verification pending. Next: V2-04D Bukkit custom domain events.


> **Phase 1 V2-04D — Bukkit domain events (2026-11-12):** Added four stable public Bukkit events: cancellable `PlatinumAbilityPreActivateEvent`, post-success `PlatinumAbilityActivatedEvent`, post-commit `PlatinumQuestCompletedEvent` and post-commit `PlatinumChallengeCompletedEvent`. Ability eligibility is rechecked after pre-event listeners run. Quest/challenge events fire only after the existing reward transaction commits; they cannot cancel or roll back completed rewards. Added MockBukkit contract tests. Existing Bukkit event bus retained; no second event system. Source implemented; automated verification pending. Next: V2-04E typed config/reload contracts.


> **Phase 1 V2-04E — typed config and safe reload policy (2026-11-12):** Exposed immutable ConfigSchema definitions (type, bounds, fallback and reload policy). All current settings and unknown extension keys default to restart-required until an owning service has a safe reload contract. Added read-only file-vs-active change-impact preview; generic reload now refuses changed candidates instead of partially replacing Bukkit config while services retain constructor-time settings. Admin preview reports changed paths and restart requirement. Shop reload reports the same safe refusal. Added config metadata and change-impact contract tests. Source implemented; automated verification pending. Next: V2-04F public extension guide and acceptance coverage.


> **Phase 1 V2-04F — extension developer guide and sample (2026-11-12):** Added a standalone Java 25/Paper 26.1.2 example plugin demonstrating ServicesManager discovery, API major-version checking, module status reads, cancellable ability pre-activation and post-success/quest events. Added the public extension developer guide. Added the missing MockBukkit test dependency to Maven so it matches Gradle's test classpath; no runtime dependency was added. Source/docs implemented; automated verification pending. V2-04E dependency-policy consolidation remains partial: legacy path-based FeatureTogglePolicy and module-ID FeatureRegistry remain distinct pending a compatibility-safe migration. Next: V2-04 acceptance review and then V2-05 first player journey batch.


> **V2-05A — Player identity/profile/onboarding audit (2026-11-12):** Completed source baseline for identity, profile model, YAML schema 6 persistence/recovery, session loading/autosave and existing profile menu. Confirmed one UUID-backed profile per player; no multi-character slots. Identified missing lifecycle timestamps, onboarding state and general preferences/privacy contract. Added strict rule: storage failure must never be mistaken for first join or trigger starter rewards. No source/runtime changes. Next: V2-05B profile lifecycle metadata with backward-compatible schema migration and explicit load outcome.


> **V2-05B — Profile lifecycle metadata (2026-11-12):** Source implemented: schema 7 adds created/first-join/last-join/last-seen timestamps; schemas 0–6 default these to zero. Added explicit load origins NEW/PRIMARY/BACKUP/ALREADY_LOADED while retaining the old load API. Profile join/leave records timestamps and persists them. Storage errors remain exceptions and cannot become first-join events. Added source tests for origin classification, timestamp round-trip and legacy schema defaults. Verification pending; no build/test or live server run. Next: V2-05C versioned idempotent onboarding progress, with rewards explicitly excluded until separately designed.


> **V2-05C — Versioned onboarding progress (2026-11-12):** Profile schema 8 adds onboarding contract version and a bounded map of completed step IDs to timestamps. New profiles start at version 1; legacy profiles default to version 0 with no invented completions. Completion is idempotent (first timestamp retained), step IDs are validated and capped, and the exposed map is immutable. No automatic rewards or player-facing flow yet. Tests added; verification pending.


> **V2-05D — Privacy preference storage (2026-11-12):** Profile schema 9 adds PRIVATE/PUBLIC profile visibility, show-online-status and show-progression preferences. New and legacy profiles default to PRIVATE with status/progression hidden. Invalid visibility strings fail closed to PRIVATE. Existing leaderboard-hidden counter is untouched and separately tested. These preferences are persisted only; no public profile display route is enabled until read paths enforce the policy. Tests added; verification pending.


> **V2-05E — First-join and recovery welcome flow (2026-11-12):** Profile session startup and join now share one load path. Only a confirmed NEW result shows the first-time welcome and /platinum route; backup recovery gets a separate one-time notice. Both notices are recorded as idempotent onboarding steps. Load failure explicitly says no new profile or starter rewards were created. No forced menu opening, inventory changes or reward grants. Source/tests implemented; verification pending.


> **V2-05F — Player-facing privacy controls and batch acceptance (2026-11-12):** Added a Profile & Privacy Settings page reachable from the existing profile screen. Players can explicitly switch PRIVATE/PUBLIC, online-status visibility and progression visibility; changes are saved immediately and reverted in memory if persistence fails. The settings clearly state that these flags govern future public profile surfaces; no public viewer exists yet. V2-05 implementation sub-batches A–F are source/documentation complete; automated verification and Java/Bedrock runtime acceptance remain open.

> **Verification note (2026-11-12):** Push-triggered Actions runs for the V2-05 commits are failing very early. Latest run ID `43300688258` had no exposed step summaries or downloadable job log. Cause is unclassified; do not assume a Java compile failure or a green build. Manual Gradle build/test remains pending explicit approval.


> **V2-06A — Menu route and HUD ownership audit (2026-11-12):** Static inspection found 61 menu pages; the six category pages are grouped through one explicit dispatcher branch, so all enum pages are covered. Updated the route matrix count. HUD display ownership is currently split between HudModule (scoreboard/nameplates, its own boss-bar and action-bar claims) and UIService (action-bar/title and owner-priority boss-bar arbitration). This is a concrete consolidation risk: two coordinators can compete for the same client channels. The audit documents the source paths, existing player toggles, conservative scoreboard attachment, missing shared channel contracts and next design steps. No source changes or runtime verification.


> **CI status refresh (2026-11-12 20:48 UTC):** Workflow run `43301599675` failed on both attempts (the original run and one retry) within roughly 2–3 seconds of start. GitHub exposes no step summaries or job logs for either attempt, so the failure remains unclassified; it is not evidence of a Java compilation or test failure. Do not repeatedly rerun the same job. V2-05 remains source-implemented but unverified. The next meaningful verification route is a manual Gradle `clean test build` in an available Java 25 environment, with output captured, after approval.


> **V2-06B — Shared UI channel contract and caller map (2026-11-12):** Added `docs/PLATINUMBRIDGE_V2_06_BATCH_B_SHARED_UI_CONTRACT_AND_CALLER_MAP_2026-11-12.md`. Source inspection confirms duplicate transient display ownership: UIService owns action-bar/title entries and an owner-priority boss-bar queue; HudModule owns a separate action-bar claim map and independent owner-keyed boss bars. Confirmed caller paths include MovementAbilityModule, MobBehaviourModule, SurvivalModule, MobProfileModule, BossPhaseListener and AerialTraversalModule; UIModule is the UIService lifecycle owner. QuestService inspected paths use chat messages. The caller map is explicitly partial pending a repository-wide direct-call scan. Defined owner-scoped ACTION_BAR/TITLE/BOSS_BAR contract, lifecycle and priority requirements, persistent scoreboard separation, and a proposed (not approved) interface preset model. No Java/config/player-data/live-server changes. Next: V2-06C complete call-site scan and begin reversible coordinator migration with tests.


> **V2-06C1 — Owner-scoped transient UI coordinator (2026-11-12):** Source implemented on the active branch. Added pure `UIRequestRules` selection logic and four focused tests (priority, equal-priority recency, expiry and deterministic tie-break). `UIService` now stores owner-scoped ACTION_BAR and TITLE requests, renders the highest-priority live request, supports per-player and cross-viewer owner cancellation, bounds transient owners per channel and caps leases at 12,000 ticks. Existing `actionBar`/`title` methods remain compatibility wrappers. Existing boss-bar arbitration is retained and now observes the HUD feature gate. Added the independent `hud.titles` feature gate and updated HUD feature tests. `HudModule` action-bar and boss-bar compatibility methods now delegate to UIService; its duplicate transient maps were removed. HUD, mob profiles, mob behaviour, survival, combat and aerial traversal declare their UI dependencies where needed. Migrated known direct feedback paths in MovementAbilityModule, MobBehaviourModule, SurvivalModule, MobProfileModule, BossPhaseListener, AerialTraversalModule and TeleportCountdownService. This is not yet the complete repository-wide caller migration; the remaining direct-display scan is still required. No scoreboard/nameplate ownership was changed. No manual Gradle build, test run or Paper runtime test has been completed.

> **CI blocker (2026-11-12 21:12 UTC):** Push-triggered workflow run `43307988921` failed after approximately two seconds. Its job has `runner_id: 0`, an empty `steps` array and no runner name, matching the earlier infrastructure failures. The workflow did not reach a compile/test step; this is not evidence of a Java source failure or a passing build. Do not repeatedly rerun identical push workflows. Manual build/test remains pending an available Java 25 environment.


## V2-06C2 — shared UI coordinator hardening (in progress)

- Replaced transient action-bar/title owner maps with a small owner-indexed registry that supports owner replacement, isolated cancellation, bounded capacity, expiry and deterministic selection.
- Added focused registry tests for owner replacement, owner-only cleanup, capacity limits and expiry fallback. Existing priority/recency/tie-break tests remain.
- Hardened cleanup so quit/plugin shutdown clears only transient channels that Platinum actually has registered for that player; it no longer sends unconditional empty action-bar/title packets for unrelated channels.
- Centralised per-channel feature/config checks and ensured disabled feature gates clear active action-bar/title/boss-bar requests during the coordinator's expiry pass.
- Added the same bounded owner limit to boss-bar requests.
- Repository-wide caller inventory is still in progress; the confirmed callers inspected so far include UIService, HudModule, MovementAbilityModule, AerialTraversalModule, MobBehaviourModule, MobProfileModule, SurvivalModule, BossPhaseListener and TeleportCountdownService.
- Verification: tests authored but not run; no Java 25 build or Paper/Java/Bedrock runtime acceptance yet. No MineKeep changes, merge or release.
- Next: complete the remaining Java-source display-call scan, migrate any remaining Platinum-owned direct transient calls, then run tests/build when a Java 25 runner is available.


## V2-06C2 continuation — complete main-source scan and registry edge case (2026-11-12)

- Completed a line-level scan of all **262 Java files under src/main/java** on the active branch for direct transient display APIs and related coordinator calls.
- No additional Platinum-owned raw action-bar/title/boss-bar send sites were found outside the existing UIService coordinator and the migrated wrapper/delegation paths. The remaining matches are expected calls through UIService/HudModule ownership methods, not separate raw display implementations. Ordinary chat sendMessage feedback is intentionally outside this transient-channel migration.
- The scan also reconfirmed the known migrated paths in movement, aerial traversal, mob behaviour/profile, survival, boss phase and teleport countdown code. Scoreboard/sidebar/nameplate and vanilla XP surfaces remain separate and untouched.
- Fixed a boss-bar registry edge case: owner IDs longer than 64 characters are now rejected before a per-player request map is allocated; expired boss-bar requests are pruned before checking the 32-owner capacity, so stale requests cannot temporarily block a new owner.
- Added a ninth pure registry test proving expired owners release capacity for new requests. The suite now covers replacement, owner-isolated removal, capacity, expiry/fallback, priority, recency and deterministic tie-break behaviour.
- **Not yet complete:** service-level tests against MockBukkit, Java 25 Gradle build/test, Paper runtime, Java/Bedrock UX and live server acceptance. No merge, release or MineKeep changes.
- **Exact next step:** add service lifecycle tests for action-bar/title/boss-bar owner cleanup, feature toggles, expiry rendering and compatibility wrappers; then run `./gradlew --no-daemon clean test build` on a Java 25 runner.


## V2-06C2 service-test coverage added (2026-11-12)

Added six MockBukkit-backed UIService tests covering per-viewer owner isolation, cross-viewer owner cleanup, action-bar feature-toggle cleanup, boss-bar owner removal, the legacy compatibility owner and service shutdown/rejection after close. Together with the nine pure UIRequestRules tests, 15 focused UI tests are now authored. They have not yet been executed; a Java 25 Gradle build/test result is still required before acceptance.


## V2-06C2 test expansion (2026-11-12)

Expanded `UIServiceTest` to eight MockBukkit-backed tests. The added cases cover title owner isolation and real service expiry after the one-tick lease elapses and the coordinator's five-tick pass runs. Combined with nine pure `UIRequestRulesTest` cases, **17 focused UI tests are authored**. They remain unexecuted because the latest GitHub Actions job failed before allocating a runner (zero steps; no job log was available). Do not report a passing build.


## V2-06C2 boss-bar arbitration edge case (2026-11-12)

Corrected the no-arbitration path so it clears previous boss-bar owners before applying the 32-owner capacity check. This ensures the configured single-owner replacement behaviour still works when the registry had previously reached its limit. Added a MockBukkit test that fills the registry to capacity, disables arbitration, and confirms a replacement owner is accepted. **18 focused UI tests are now authored** (nine pure registry tests and nine UIService tests); none has been executed yet.


## V2-06C2 latest checkpoint and verification blocker (2026-11-12 22:26 UTC)

- Main-source audit is complete: all 262 `src/main/java/**/*.java` files were scanned for transient action-bar/title/boss-bar APIs and related ownership calls. No additional raw Platinum-owned transient send sites were identified beyond the central coordinator and already-migrated compatibility/delegation paths.
- Added registry edge-case coverage and corrected boss-bar no-arbitration replacement ordering.
- Current focused tests authored: **9 UIRequestRules tests + 9 UIService MockBukkit tests = 18**.
- Latest source commit: `3643db5be48bb81f5558542e3da2193f7467ad9f`.
- Latest CI run `43319877404` failed almost immediately. GitHub reports a completed failed job with no step list; the workflow never produced a Gradle log or artifacts. The preceding runs show the same pre-runner failure pattern. This is still an infrastructure/runner blocker, not a source compile/test result.
- V2-06C2 remains **source implemented, verification pending**. No successful Java 25 Gradle run, Paper runtime, Java/Bedrock client acceptance, merge, release or MineKeep change.
- **Exact resume:** run `./gradlew --no-daemon clean test build` in an available Java 25 environment; resolve any actual compile/test failures; then verify the Paper runtime before accepting V2-06C2.


## V2-07B18 — read-only approval review (2026-11-13)

- Added configured-owner-only `/platinum setup approvals` to list stored individual approval records, their timestamps, 15-minute validity state and abbreviated plan/snapshot fingerprints. The output is capped at 20 records per view.
- Added configured-owner-only `/platinum setup review <profile> <spawn-mode> <respawn-mode>` to reconstruct the explicit proposal and run the existing read-only readiness gate against a fresh configuration snapshot and the saved approval store.
- Both commands fail closed on owner mismatch or approval-store read/validation failure. Neither command changes, renews, prunes or applies configuration or approvals.
- Corrected proposal reason consistency across preview, approve and review. Since proposal reason text participates in the plan fingerprint, this alignment is required for approvals to match the same displayed preview.
- No tests/builds/CI were run. No apply, reload, restore, rollback, merge, release or live-server action was performed.
- **Next:** review and design the complete backup-protected apply/rollback/audit transaction before enabling any configuration writes.


> **V2-08B24 — final read-only execution gate (2026-11-13):** Added a final evidence gate that binds the authenticated configured owner, exact approved plan, fresh individual approvals, original captured config bytes, a fresh live-file capture parsed from those exact bytes, and a verified backup containing the exact original bytes. It compares source path, file identity, size, modification time, source digest, snapshot digest/fingerprint and byte content; any mismatch blocks readiness. Added immutable-result tests. This gate issues no write token and does not save, reload, restore or audit a transaction. The future durable writer must revalidate source identity immediately before atomic replacement; capture metadata checks are not a universal filesystem lock. Tests/build/CI/runtime verification deferred. No merge/release/live-server changes. See [V2-08B24](PLATINUMBRIDGE_V2_08_BATCH_B24_FINAL_EXECUTION_GATE_2026-11-13.md) and [V2-08 progress](V2_08_PROGRESS.md).


> **V2-08B25 — safe durable configuration save (2026-11-13):** Added a bounded durable writer for a prepared setup candidate. It checks the exact expected allowlisted result snapshot, independently verifies the original backup bytes/digest, enforces prepared-write expiry, stages and forces a same-directory temporary file, re-parses and byte-verifies it, then freshly recaptures the live source and requires its identity/metadata/digest/snapshot/bytes to remain unchanged. Uses a persistent sibling OS lock for cooperating writers and mandatory atomic replacement; no non-atomic fallback. Added tests for successful save, changed-source refusal and altered-candidate refusal. The writer is not wired into a command or plugin lifecycle and does not reload, rollback or audit. The lock cannot stop unrelated processes that ignore it. Tests/build/CI/runtime verification deferred; no merge/release/live-server changes. See [V2-08B25](PLATINUMBRIDGE_V2_08_BATCH_B25_SAFE_DURABLE_SAVE_2026-11-13.md) and [V2-08 progress](V2_08_PROGRESS.md).


> **V2-08B26 — post-save reload and runtime verification (2026-11-13):** Added a post-save verifier that recaptures and parses the exact persisted bytes, matches byte count/digest/snapshot fingerprint to B25's save result, invokes a caller-supplied settings-safe reload action only after persisted verification, and compares a caller-supplied active runtime snapshot with the saved result. Any failed stage after the durable replacement reports recovery required; no automatic rollback or command/lifecycle wiring. Added five source tests. The verifier deliberately does not call `JavaPlugin.reloadConfig()`: existing `ConfigurationEngine.reloadValidated()` refuses changed paths until safe owning-module reload lifecycles exist, and constructor-cached service state needs separate verification. Tests/build/CI/Paper runtime/client verification deferred; no merge/release/live-server action. See [V2-08B26](PLATINUMBRIDGE_V2_08_BATCH_B26_POST_SAVE_VERIFICATION_2026-11-13.md) and [V2-08 progress](V2_08_PROGRESS.md).


> **V2-08B27 — exact-byte rollback and recovery (2026-11-13):** Added an explicit rollback primitive that independently verifies the original backup and original snapshot evidence, then restores only if the live file still exactly matches the failed B25 save. Stages and forces the exact backup bytes, requires atomic replacement, verifies the restored file, and delegates reload/runtime verification to caller-supplied safe actions. External edits are preserved; any incomplete recovery is a critical recovery-failed result. Added five source tests. Tests/build/CI/runtime verification remain deferred. No command/lifecycle wiring, merge/release or live-server action. See [V2-08B27](PLATINUMBRIDGE_V2_08_BATCH_B27_EXACT_BYTE_ROLLBACK_2026-11-13.md) and [V2-08 progress](V2_08_PROGRESS.md).


> **V2-08B28 — terminal transaction audit integration (2026-11-13):** Added distinct `RECOVERY_FAILED` audit outcome and `ServerSetupTransactionAuditor` mapping terminal coordinator states to APPLIED, ROLLED_BACK, FAILED or RECOVERY_FAILED records. Records retain transaction UUID, owner, plan/snapshot fingerprints and backup evidence. Non-terminal states are rejected; append errors propagate and must not be mistaken for success. Four source tests added. Adapter is not yet wired to a command/lifecycle; tests/build/CI/runtime verification remain deferred. See [V2-08B28](PLATINUMBRIDGE_V2_08_BATCH_B28_AUDIT_INTEGRATION_2026-11-13.md) and [V2-08 progress](V2_08_PROGRESS.md).


> **V2-08B29 — owner execution command safety review (2026-11-13):** Reviewed the existing owner identity, individual approvals, exact-byte capture, backup verification, isolated candidate writer, final gate, durable save, post-save verifier, rollback, coordinator, terminal auditor, setup command and plugin lifecycle. **No executable `/platinum setup apply` command was added.** The required production exact-byte parser/serializer, settings-safe reload lifecycle for module-owned settings, and one complete transaction orchestrator are not yet available. A generic Bukkit config reload cannot prove cached module state has refreshed. B29 remains blocked; the current setup commands remain preview/approval/review only. The required sequence and unblock criteria are recorded in [V2-08B29](PLATINUMBRIDGE_V2_08_BATCH_B29_OWNER_EXECUTION_COMMAND_REVIEW_2026-11-13.md) and [V2-08 progress](V2_08_PROGRESS.md). No build/test/CI/runtime, merge/release/deployment or live-server actions.


> **V2-08B30 — transaction safety review (2026-11-13):** Reviewed B21–B29 as one workflow. Documented failure windows before/after atomic replacement, crash/restart ambiguity (the coordinator is in-memory; no durable transaction journal), module-aware reload requirements, audit-store limits (bounded local history, no integrity chain/cross-process lock, transaction ID only in detail), retention/archive, audit-pending reconciliation and cooperating-writer lock boundaries. Defined B29 unblock acceptance criteria and B31/B32 integration/recovery test scenarios. B29 remains blocked; no apply command or source execution wiring. No tests/build/CI/runtime, merge/release/deployment or live-server actions. See [V2-08B30](PLATINUMBRIDGE_V2_08_BATCH_B30_TRANSACTION_SAFETY_REVIEW_2026-11-13.md) and [V2-08 progress](V2_08_PROGRESS.md).


> **V2-08B31 — transaction integration contract tests (2026-11-13):** Added four isolated test scenarios for verified application/audit, reload failure with exact-byte rollback, external-edit refusal with critical recovery outcome, and audit persistence failure propagation. Uses temporary directories and fake parser/reload/runtime callbacks. Explicit limitation: the fixture models the already-tested durable-writer output with a direct file write; it does not prove a production executor or atomic save integration. Crash/restart journal recovery remains unimplemented. Tests authored, not run. No build/Gradle/CI/runtime, merge/release/deployment/live-server actions. B29 remains blocked and apply stays disabled. See [V2-08B31](PLATINUMBRIDGE_V2_08_BATCH_B31_TRANSACTION_INTEGRATION_TESTS_2026-11-13.md) and [V2-08 progress](V2_08_PROGRESS.md).


> **V2-08B32 — recovery-focused tests (2026-11-13):** Added three isolated tests for missing backup, truncated backup, and runtime-reader failure after exact restore/reload. Existing coverage also exercises exact restore, external-edit refusal, wrong digest, reload failure and runtime mismatch. Durable journal/startup recovery tests remain blocked because those production components do not exist; restart classifications are documented as future acceptance scenarios, not passing tests. Not run. No build/CI/runtime/merge/release/deployment/live-server actions. B29 remains blocked; apply stays disabled. See [V2-08B32](PLATINUMBRIDGE_V2_08_BATCH_B32_RECOVERY_TESTS_2026-11-13.md).


> **V2-08B40 — protected setup transaction executor (2026-11-13):** Connected the exact-byte YAML codec, allowlist-only Paper-thread reload lifecycle, configured-owner transaction executor, backup/final-gate/durable-save/post-save verification/guarded rollback/journal/audit flow, `/platinum setup apply`, and read-only startup plus `/platinum setup journal` classification. Added the distinct `WRITE_NOT_APPLIED` terminal outcome and hardened journal identity/backup evidence. Tests authored but not run; no builds/CI/runtime/client checks or live changes. Audit history remains bounded without a tamper-evident chain or cross-process append lock; backup retention remains bounded and not transaction-pinned. See [B40](PLATINUMBRIDGE_V2_08_BATCH_B40_PROTECTED_TRANSACTION_EXECUTOR_2026-11-13.md).

**B41 complete:** final V2-08 source/readiness audit and roadmap reconciliation recorded in [B41](PLATINUMBRIDGE_V2_08_BATCH_B41_FINAL_SOURCE_READINESS_AUDIT_2026-11-13.md). Owner-run build/tests/Paper runtime/Java/Bedrock verification remains outstanding. **Next planned feature batch:** V2-02C2 — server-profile preset model and read-only preset preview.


> **V2-08B41 — audit reconciliation and exact-byte reload hardening (2026-11-13):** Added configured-owner `/platinum setup reconcile` to verify/reuse or restore terminal audit records and journal markers without touching `config.yml`; RECOVERY_FAILED remains blocked for manual recovery. Added cross-process audit append locking and bound reload allowlist checks plus activation to the same captured YAML bytes. Regression tests authored, not run. No builds/CI/runtime/client checks or live changes. See [B41](PLATINUMBRIDGE_V2_08_BATCH_B41_AUDIT_RECONCILIATION_2026-11-13.md).

**Next:** B42 — final V2-08 source/readiness audit and roadmap reconciliation. Owner-run verification remains outstanding.


> **V2-08B42 — final source readiness audit (2026-11-13):** V2-08 source/documentation batches are complete through B42. The earlier B29 “apply unavailable” blocker is superseded by the B40/B41 owner transaction executor and audit reconciliation; the B36 category-routing issue is fixed by B38 and covered by B39. This is 100% source-batch authoring, not runtime or release certification. Owner-run build/tests, Paper runtime, Java/Bedrock compatibility, permissions, persistence and restart verification remain outstanding. No live changes, build/test/CI, merge/release/deployment. See [B42](PLATINUMBRIDGE_V2_08_BATCH_B42_FINAL_SOURCE_READINESS_AUDIT_2026-11-13.md).

**Next:** after owner-run verification, open a separate feature-upgrade roadmap. V2-08 remains closed to new feature scope.

> **LP-05 scheduled gathering coordinator — 2026-11-13:** Added a bounded rotating `PopulationGatheringCoordinator` and exposed it through `PopulationModule.tickGathering`. It checks the active GATHER schedule, shares the population tick budget, examines at most eight candidate blocks per NPC, and refuses cross-world, unloaded-chunk, out-of-reach, tile-entity and non-allowlisted candidates. Candidate discovery and natural-resource provenance are injected by trusted server code; no guessed natural-block classifier or automatic world scan is enabled. Focused source test authored only. No tests/builds/CI/server changes.

> **CP-02 rescue encounter tokens — 2026-11-13:** Added a 256-entry, owner-bound, one-use rescue encounter service with duplicate prevention, strict catalogue/encounter validation and a 30-minute maximum lifetime. AdventureModule exposes trusted begin/complete APIs and reuses the same durable proof on retry after profile-save failure; the token is consumed only after the companion grant succeeds. A real server-owned quest/event handler still needs to open the encounter after its own completion checks. Source tests authored only. No tests/builds/CI/server changes.
> **LP/CP source-batch closure — 2026-11-13:** Completed the remaining LP-03–LP-07 and CP-02 source increments on `feature/standalone-core`. LP-03 now has rotating bounded solo/patrol loops and safe local side-step detours (not a general pathfinder). LP-04 now has hostile player pursuit/melee, mob-target protection, receipt-backed hostile death loot, and a durable pre-spawn RECOVERY_REVIEW protocol with loaded-entity adoption; unresolved no-entity cases stay manual-review. LP-05 now runs bounded scheduled gather selection from an already-loaded local candidate scan when a trusted natural-resource provenance classifier is configured, and preserves vanilla drops if hostile loot cannot be committed. CP-02 now has quest-gated two-step friendly-NPC rescue begin/claim actions for all four companion families. LP-06 now exposes quest board/accept, read-only bank balance, recruitment/rescue and guide actions through the owner-bound menu with declared permission nodes. LP-07 now reports loaded index/queued chunk/gathering readiness metrics and enforces world/chunk caps for respawns. Focused test source authored only; **no tests, builds, compilation, CI, deployment or server changes were performed**.

> **Source-only completion boundary:** LP-01–LP-07 and CP-01–CP-03 are marked source complete. This is not runtime or release certification. Gathering remains dormant until a trusted natural-resource classifier is configured; Mannequin movement remains local physics steering rather than full pathfinding; uncertain respawn attempts with no matching loaded entity remain manual-review; and the separate Bukkit entity/chunk store plus YAML life-state store do not provide a mathematically atomic exactly-once commit. Do not run builds/tests/CI or make server changes unless the Owner explicitly changes that instruction.
> **LP-01/LP-02/LP-07 admin spawn path — 2026-11-13:** Added operator-permission-gated `/platinum population create <role> <faction-id> <display name>` and `/platinum population spawn <npc-uuid>`. Creation persists a stable identity, finds a safe already-loaded home point, respects configured world/chunk caps, and uses a durable RECOVERY_REVIEW spawn intent before creating the entity. The loaded-entity index now queues chunk-load work instead of scanning synchronously and blocks respawns until the startup index is complete. No build/test/CI/server operations were run.
> **LP-04/LP-07 bounded scheduling hardening — 2026-11-13:** Replaced per-tick full life-state scans with a deadline priority queue for due respawns and a rotating queue for RECOVERY_REVIEW entries. Loaded chunk indexing now processes a configured bounded page, and roaming/gathering/combat rotate subsystem priority across shared tick-budget passes. No tests/builds/CI/server operations were run.
> **LP-04 stable-identity respawn adoption — 2026-11-13:** The respawn coordinator now checks the bounded loaded-entity index for the exact stable NPC UUID before searching near the home anchor. A matching entity that has roamed away can be adopted instead of duplicated; multiple or marker-mismatched matches remain in review. No tests/builds/CI/server operations were run.

## V2-19 P13 — Territory, treasury, war and network foundations (2026-11-14)

Source implementation continued on `feature/standalone-core`: town/nation territory now uses PropertyService's canonical claim store; settlement members can deposit to town/nation treasuries and only current leaders can withdraw; war relations apply a bounded PvP damage multiplier outside safe zones; V2-24 now has adapter-neutral durable state transport and global transaction-authority contracts with strict readiness checks. Source tests were added but not run. Siege/capture gameplay, concrete proxy/shared-store adapters and integration verification remain open. See [P13](PLATINUMBRIDGE_V2_19_P13_TERRITORY_TREASURY_WAR_NETWORK_FOUNDATIONS_2026-11-14.md).
P13 now also includes a persisted five-minute siege/capture path for group-owned claims. The attacker must return to the same chunk after the timer; online defenders in the chunk restart the timer. Continuous attacker-presence tracking remains open.

No build, compile, tests, CI, JAR, Paper runtime, Java/Bedrock client, live server, deployment, merge or release was performed. `master` remains untouched.

## V2-24 P3 — Durable sync contracts (2026-11-14)

Adapter-neutral durable state transport and global transaction-authority contracts are now in source, with readiness checks exposed through NetworkIdentityService. No concrete proxy or shared database is active. Select proxy target and durable shared-state strategy before implementing a real cross-server adapter. See [V2-24 P3](PLATINUMBRIDGE_V2_24_P3_DURABLE_SYNC_CONTRACTS_2026-11-14.md).

> **V2-16 P3-05 boundary expansion — 2026-11-14:** Added a first-party deny-list for common home/warp/TP/claim/world-management commands inside managed instances, blocked entity portals and hanging/armour-stand changes, and protected unowned non-player entities from damage. The `platinum.dungeons.instance.bypass` permission is staff-only. This does not sandbox arbitrary plugin APIs or unknown third-party command aliases; runtime compatibility review remains necessary.

> **V2-16 P6-02 checkpoint — 2026-11-14:** Added weekly Bullseye target practice: twenty player-fired Arrow hits on TARGET blocks, using the shared `target_hit` QuestService objective and existing weekly reward/Activity Board path. Does not create a range or modify terrain. Source only; build/tests/Paper verification remain owner-run. See [P6-02](PLATINUMBRIDGE_V2_16_P6_02_WEEKLY_TARGET_PRACTICE_2026-11-14.md).

> **V2-16 P6-03 checkpoint — 2026-11-14:** Added opt-in configured parkour courses with exact start/checkpoint/finish marker coordinates, ordered checkpoint enforcement, one-world/on-foot movement checks, teleport/death/disconnect reset, a 30-minute timeout, and profile-backed attempts/completions/personal bests. Added weekly Trailblazer (three course completions) through the existing QuestService objective/reward path. Course terrain is owner-provided; the service does not generate or edit blocks. Disabled by default; build/tests/Paper acceptance remain owner-run. See [P6-03](PLATINUMBRIDGE_V2_16_P6_03_CONFIGURED_PARKOUR_COURSES_2026-11-14.md).

> **V2-16 P6-04 checkpoint — 2026-11-14:** Added opt-in ordered puzzle courses using exact configured block coordinates (3–12 steps), main-hand right-click sequence validation, reset on wrong marker, and session reset on teleport/death/disconnect. Completion attempts/counts are profile-backed and weekly Puzzle Solver uses the shared `complete_puzzle` QuestService path. No scripts, terrain edits or item grants. Disabled by default; build/tests/Paper acceptance remain owner-run. See [P6-04](PLATINUMBRIDGE_V2_16_P6_04_CONFIGURED_PUZZLE_COURSES_2026-11-14.md).

> **V2-16 P6-05 checkpoint — 2026-11-14:** Added durable player-created challenge submissions and staff moderation (`pending`, `approve`, `reject`, `disable`). Definitions are data-only and restricted to curated event-backed objectives, daily/weekly periods, targets 1–500 and rewards 1–200 XP; max three pending per player and five approved globally. Approved challenges integrate dynamically into QuestService and the 25-slot Activity Board, using existing profile-backed progress/reward transactions. Storage is bounded atomic YAML with backup validation and audit logging. Source only; build/tests/Paper acceptance remain owner-run. See [P6-05](PLATINUMBRIDGE_V2_16_P6_05_PLAYER_CHALLENGE_MODERATION_2026-11-14.md).


> **Reward transaction ledger no-follow temp-write hardening — 2026-11-15:** RewardTransactionLedger now writes its primary snapshot temp through a `FileChannel` opened with `NOFOLLOW_LINKS`, writes the complete serialized byte buffer, and forces it before semantic read-back validation and atomic promotion. This closes the remaining direct `Files.writeString` temp-write path found in this ledger audit. Added a regression test confirming a symlinked primary temp is rejected and its external target remains byte-for-byte unchanged. Source commit: `dd3859f4eb53d6718c919e3de913d9fdbc5ff2e7`; test commit: `b710b25459ef974c08a47735cd0bbff831982a6d`. Tests authored, not executed. No build, live server, player data, economy balances or deployment was touched.


> **Tombstone no-follow recovery reads — 2026-11-15:** Tombstone record loading now reads bounded bytes through a FileChannel opened with NOFOLLOW_LINKS, then parses the captured snapshot instead of reopening the path through YamlConfiguration.load(File). The helper rejects non-regular/symlink targets, oversized files and size changes during the read. Added focused tests for normal bounded reads, oversized records and symlink-target preservation. Helper/import commit: dd9d1e9b7aa76c38178bd7ec1af2b0c4c73453bc; service integration: 0068611e4617d8624d17de4ae302fcd0e01e9526; tests added: 33dd40dbbf4b6e7a886ffa27c045e4be4687fd72; newline-fixture correction: fa80223b7d2b4c77f1187fc6d8a748826cbc7e0a. Tests authored only; not executed. Parent-directory race hardening, service-level claim/restart tests and full disposable-Paper acceptance remain open. Feature gates unchanged.


## V1 closeout continuation — 2026-11-15

Continued the V1 reliability and player-facing readiness work directly on feature/standalone-core:

- Profile primary/backup/export/import reads now use bounded no-follow channels; profile backup rotation uses a forced no-follow copy before validation and atomic promotion. Legacy profiles without embedded UUID metadata remain readable.
- Tombstone persisted claim-state validation is extracted and covered for incomplete/interrupted claims and the exact item-count boundary. Strict tombstone item-row decoding has focused tests.
- Forge's disabled upgrade blueprints and Adventure/vehicle disabled states now appear as explicit non-interactive entries rather than empty inventory slots.
- Corrected /pay second-argument player-name suggestions.
- Natural item-despawn notices remain silent by default; queued notices are suppressed after the performance service closes.
- Economy journal compaction remains deliberately unimplemented under the current v1 journal format. Keep the append-only journal and 64 MiB guard; use the read-only journal summary for inspection.

**Verification:** tests have been authored but not executed. The latest GitHub Actions build and index jobs terminate before any steps are exposed and provide no job logs; no Gradle result can be inferred. The Owner has reopened permission to attempt the clean Java 25 Gradle clean test build when runner allocation becomes available. No JAR was installed, no MineKeep files/configuration/world/player data were changed, and no deployment/release occurred.

**Next source queue:** finish full TombstoneService startup/loadAll and claim-transfer failure-injection tests (record-decoder restart coverage is now present); complete the remaining persistence writer and cross-system transaction audit; reconcile menu page destinations with feature/config gates; complete command argument/permission/help checks; then rerun the build and test workflow and review actual reports before any disposable Paper acceptance.


## Shared persistence hardening continuation — 2026-11-15

Introduced SafeFileIO and migrated primary/backup file operations across configuration, community/moderation, marketplace, property, shop, Atlas, spawn blueprints, population extraction/NPC repositories, dungeon lease/return/run stores, Guild Bank and Forge journals, reward transaction ledger, and setup approval/audit/backup readers. Audit log append/rollback/repair channels now open without following symlinks. The profile store received separate bounded no-follow read/copy hardening.

SafeFileIO regression tests cover bounded read/write/copy behaviour, symlink rejection, size limits and same-file/hard-link alias rejection. Per-store tests already cover backup recovery and unsafe path cases. All new tests remain authored but unexecuted.

GitHub Actions run 43701201298 (attempt 2) for source/test head eb7b0d8349fc8b7c8f2a3c705886ee1246372fd2 again failed before exposing any job steps or logs. No Gradle compile/test result is available. The Owner's approval to attempt clean Java 25 Gradle verification remains active, but runner allocation is currently the blocker.

---

## Player-facing completion pass — 2026-11-15

The current implementation pass prioritises completing existing player-facing systems instead of repeatedly reopening already substantial persistence work.

### Companion menu integration

The Nether Star Adventure → Companions route previously opened a separate summary-only roster. That duplicated and concealed the richer owner-scoped `CompanionCatalogueMenu`, which already supports companion inspection, summon/retrieve, stable, follow/defend stance, attack-target, release confirmation, purchase history and configured marketplace purchases.

The route now opens the full companion manager directly. Its own owner-bound inventory holder, per-action service checks and roster pagination remain authoritative. This removes the limited duplicate player journey without changing companion acquisition rules, feature defaults or saved player data.

Source commit: `027fcb4664adbb3982c0f76afa71ab2a093036cc`. Source-only change; no tests/builds run.

### Important activation distinction

Companions remain unavailable on the default profile because `core.adventure.enabled` and `core.adventure.pets.enabled` are false; the stable and progression subfeatures are also false. This is an explicit configuration gate, not proof that the companion manager is absent. Do not silently enable gameplay or bypass feature gates before the owner-approved disposable acceptance phase. The new menu integration is ready in source but is not live until the feature gates are enabled and a verified release is installed.

### Completion order — player journeys before more infrastructure loops

1. Companion acquisition and first-use journey: identify every real server-authoritative acquisition route, expose only routes that are actually wired, and complete empty-state guidance, roster management and missing-entity recovery.
2. Nether Star menu: reconcile every visible feature with its actual handler; replace summary-only/dead-end cards with usable detail pages or explicit disabled reasons; preserve the current seven-tab layout rather than redesigning it again.
3. Character progression: connect character-build derived statistics to combat, survival, gathering and abilities with one authoritative stat provider and explicit stacking/cap rules.
4. Survival and world events: complete the player-facing status/history, event lifecycle, rewards and cleanup journeys.
5. Quests, NPCs and exploration: connect dialogue, objective tracking, quest journal and discovery rewards into a complete player journey.
6. Dungeons and encounters: complete party entry, run lifecycle, recovery, rewards and return flow; retain the current bounded loaded-terrain implementation until isolated instances are genuinely implemented.
7. Economy and social: finish the gated escrow/trade flows, guild storage/territory, shop and moderation journeys without bypassing atomic transaction requirements.
8. Vehicles and mounts: complete the starter vehicle journey and companion mount recovery before adding new vehicle types.
9. Reconcile all remaining partial rows against concrete source handlers; update the master feature register to distinguish source-complete, partial, planned, disabled-by-config and awaiting acceptance.

Verification is deliberately postponed per the user's instruction: do not run Gradle tests/builds or create a JAR until asked. Keep all source changes on `feature/standalone-core`; no live server, player-data, deployment, merge or release changes.

### Companion first-use route — source implementation

The companion feature had a major player-facing gap: the catalogue advertised recruitment as an acquisition source, but players had no usable recruitment command or handler for an already-tamed animal. Wild taming intentionally remains vanilla until the owner explicitly recruits the animal.

Implemented a first recruitment route:
- `/platinum companions recruit` checks for the nearest supported, already-tamed wolf, cat, horse or parrot within six blocks.
- The Bukkit tame owner must match the requesting player. The command does not accept entity UUIDs or trust player-supplied ownership claims.
- Recruitment checks the active limit, total owned cap, existing entity identity and one-per-family rule.
- The existing vanilla animal is retained; no replacement entity is spawned.
- A durable roster record is saved before Platinum ownership markers are written to the entity.
- On save failure, the new roster record and active count are rolled back and the animal remains an ordinary vanilla pet.
- The companion catalogue now explains this first-use route.
- The Nether Star Companion entry now opens the full catalogue/management menu rather than the older summary-only roster.

Source commits:
- `41ea173012fd812f66b85493b57e33568d6d6a50` — durable recruitment roster record.
- `858f47c01ca25bc4c954ca45c7570effa0a4ac85` — owner-checked nearby recruitment service.
- `befd7d059ff453f7ac5adf4b7c926a516cfcf969` — player command and help.
- `95431807c5af53061538dc85eed0f270e86aaf6a` — catalogue first-use instructions.
- `027fcb4664adbb3982c0f76afa71ab2a093036cc` — Nether Star route to full companion manager.

All changes are source-only and unverified. The Adventure and pet gameplay gates remain disabled in the shipped default config, so this code is not live or player-usable until those gates are enabled through an approved, verified server profile and a verified JAR is installed. No tests/builds were run.

### Companion catalogue honesty correction

The companion detail screen previously listed every source declared in the catalogue as though each one were a working acquisition path. It now distinguishes the currently implemented Recruitment route (and Marketplace only when genuinely enabled/priced) from Rescue, Achievement, Quest, Exploration and Event routes that still need real gameplay adapters. This avoids presenting planned functionality as usable.

Source commit: `c9844b552535f7d4e48cdb5dccfcce691a80d89e`. Source-only; no tests/builds run.

### Bestiary and Exploration player journals

The Adventure menu no longer sends players to a chat message saying that the Bestiary and Exploration pages are read-only placeholders. When the corresponding feature is enabled, each card now opens a dedicated 54-slot journal page with the player's recorded discoveries, a useful empty state and consistent return navigation. The profile summary readers now expose up to 36 entries for the journal view rather than truncating at seven.

Source commits:
- `c608b890b99e5935af192be8029735329b277171` — journal pages and navigation.
- `0dbe2408f45e970bac1201ec64050fddd5c35b92` — expanded profile summary lists.
- `dbf8eced0d5ca29cdea23c5b2e991dc0b201e2fb` — corrected inventory factory calls.

These are source-only player-journey improvements; discovery data remains the existing profile-backed data model. No tests/builds run.


## Character build PvE integration — 2026-11-15

Added an explicit, disabled-by-default gameplay feature gate for character-build combat bonuses and connected the canonical derived-stat provider to the central combat modifier pipeline. The new modifier applies bounded bonuses only to PvE: outgoing damage is capped at a 1.15 multiplier, incoming mob damage reduction is capped at 10%, player-versus-player damage is untouched, and the Ender Dragon, Wither, Warden and Elder Guardian retain their existing boss damage rules. Missing/unloaded profiles or unavailable modules fail closed to vanilla damage. Config path: `core.progression.character-build-gameplay.enabled` (default `false`).

Source commits: module gate `da8aae9430e856e22b571464bf8101e7235c3670`; modifier `7096a3891846ac74fb5915321ea1fedfab0751a4`; combat registration `088facaaca2d3c8e8bc69ab0b300d48d2faf22bb`; config `92ef7e99d78b0a854624c99a4b7f36d4ff2457c7`. This is source implementation only. No tests, Gradle build, Actions, JAR, server or gameplay flag activation were performed.


Character-build combat policy was subsequently extracted into a pure bounded rules class with regression tests for the 15% outgoing cap, 10% PvE defence cap, invalid stat fallbacks and central damage ceiling. Test source is committed but deliberately unexecuted under the current instruction to defer all builds and tests. Commits: rules `f67f38be8e908c9d575aee1b084e6922e5acb62e`, modifier refactor `01569e28f9d8575a51807cdf23d0226dd9d1be6b`, tests `341f0ea2c3ff37dad5db286eb082e1867fec8ab1`.


## Companion acquisition claim routes — 2026-11-15

Connected the Companions catalogue to server-verified profile claims. Players can now use the catalogue's claim action to attempt eligible achievements, completed quests, completed event participation, and (for catalogue families that permit it) recorded biome discoveries. The player chooses only the companion family; the server rebuilds the evidence from Platinum-owned profile completion flags and the existing acquisition verifier checks it again before granting a stabled roster entry. The catalogue now distinguishes profile-verified claim routes from the still-unconnected trusted rescue encounter route. Recruitment and transactional marketplace paths remain separate.

Source commits: claim service `8bcc33e40fd13673ba8fdec0019e48d176a3938d`; catalogue claim action `872d7ebbacae3563423b78c0df4a126fcec8baf0`; biome discovery `2bb7f3dd3f50daf556f7d921502c9979b52fa6ca`; route labels `b690acc4714ed35e18790f384e2c75e5719012ec`. These changes are source-only and unverified. Companion gameplay remains disabled by default; no tests/builds or server actions were run.


## Nether Star adventure menu copy correction — 2026-11-15

Updated the Adventure hub descriptions so Bestiary and Exploration correctly open their detailed journal pages rather than claiming those pages are future work. The World Activities description now identifies its live activity/progress view. This is a copy/readiness correction only; existing feature gates and destinations are unchanged.


## Character build menu gate alignment — 2026-11-15

The Character Build screen now uses the dedicated `character-build.gameplay` feature state when deciding whether to expose derived gameplay bonuses, instead of treating the mere presence of the Character Build module as proof that bonuses are active. Build choices remain inspectable/editable while the gameplay adapter is gated off; the stat provider returns neutral base values until the feature is enabled after acceptance.


Companion claim UI follow-up: the catalogue action now describes all supported profile-earned sources (achievements, quests, events and biome discoveries), and distinguishes a previously claimed reward from an unavailable proof. Source commits: result handling `6c623ae625cd8257262674fb15f490ad323911b5`; claim wording `f6251db899b76d9aa38cc887968bf3cc1670ab0b`. No tests or builds were run.


Companion claim idempotency follow-up: claim attempts now continue checking other valid profile proofs after encountering an already-consumed proof, and return a distinct already-claimed result only when no other eligible proof grants the family. This preserves one-time reward semantics without prematurely ignoring another eligible source. Source commits: first implementation `66c3d61f66133dbb33479f6ff9aebb92d3fe1e3a`; corrected fail-closed handling `d0d344eccc1a6711db9132f373fd1f735c736585`; final prior-claim result `6cafbe5a6516dd4bdc92208dc269240674a681e5`. Not tested or built.


Final static review of companion claims corrected retry behaviour: consumed evidence no longer prevents checking other eligible achievement, quest, event or biome proofs, while duplicate grants remain idempotent. The early-return path remains fail-closed when the owner/profile or service is unavailable. Latest source commit: `6cafbe5a6516dd4bdc92208dc269240674a681e5`. This correction is not compiled or tested.


## Wildlife Survey player progress page — 2026-11-15

The World Activities entry in Adventure now opens a dedicated Wildlife Survey page rather than returning a read-only chat placeholder. The page shows the current target, the player's saved progress against the configured goal, completion state, remaining time, or the estimated wait until the next survey. The underlying activity remains the existing bounded rotating activity; no rewards or activity rules were changed.

Companion NPC rescue wording was also corrected: the Village Protector quest completion unlocks a 15-minute rescue claim window; this NPC action does not spawn a separate physical rescue encounter. The service contract now says this explicitly. A registration test was added for begin/claim rescue actions across wolf, cat, horse and parrot families. All test source remains unexecuted.


## Mob difficulty settings menu correction — 2026-11-15

Corrected the staff Mob Difficulty control's outdated help text. Relaxed, Standard, Challenging, Brutal and Adaptive are already used by the bounded mob rank/level/context scaling composition. The menu now explains that the preset applies when a hostile mob is first profiled, existing mobs retain their saved one-time scaling, and Minecraft's vanilla world difficulty is unchanged.


## Mob level source gate correction — 2026-11-15

Aligned the existing staff controls with actual mob level calculation. The `core.mobs.scaling.by-distance` and `by-depth` switches now independently gate whether distance from world spawn and depth below sea level contribute to the first-time mob level. With either source disabled, it contributes zero; the separate `level-scaling.enabled` feature gate and maximum-level bounds still apply. Config comments now explain the relationship.


## Vehicle checkpoint racing player page — 2026-11-15

Added a player-facing Checkpoint Racing entry to Adventure & Vehicles when the vehicle/racing gates are enabled. It opens a dedicated page showing saved completed-race count, personal best, marker order and the owned-minecart requirement. It does not place course markers, alter terrain, deploy vehicles, or change race rewards.

The Wildlife Survey header now also checks its expiry timestamp, so an expired target is not shown as active while the next scheduler tick is pending.

The companion catalogue's Rescue route label was updated to reflect the connected Friendly Living Population NPC path: complete Village Protector, then use a friendly inhabitant's Begin Rescue / Claim Rescue actions. The interaction grants a 15-minute claim window rather than spawning a physical rescue scene.


Companion NPC rescue menu refinement: the Friendly inhabitant service list now hides rescue actions until the Village Protector quest is completed, hides Begin while that exact NPC/family claim window is active, and shows Claim only during the valid 15-minute window. Already-owned families are hidden. The active-window check remains owner-bound and uses the exact stable NPC/family encounter identity; all action handlers still revalidate at click time.

The default config now documents the independent gate required for Friendly NPC companion services: Population interactions/companions must be enabled alongside Adventure and Pets. All remain disabled by default.

The racing record page now reads the operator-configured start, checkpoint and finish marker materials rather than hard-coding the default Gold/Emerald/Diamond blocks.

The racing record page also includes the player's current race stage and elapsed time when a race is underway.

The RPG World Settings help text now distinguishes implemented mob scaling sources from the still-reserved flight weather toggles, instead of describing all scaling/weather controls as unfinished.

Character-build PvE combat protection now also excludes entities marked with Platinum's persisted `boss` mob rank, in addition to the Ender Dragon, Wither, Warden and Elder Guardian. This prevents the build bonus adapter from scaling authored Platinum boss encounters.


## Character build stamina integration — 2026-11-15

Connected the derived Character Build stamina stat to the existing profile-backed Survival stamina owner. When `character-build.gameplay` is enabled and the Character Build module is available, the saved stamina capacity now follows the derived build value, bounded from 100 to 200. When capacity changes, current stamina preserves its percentage rather than gaining or losing free stamina. Sprint drain, action costs and recovery all use the same capacity; player-facing displays remain percentages. Missing modules or disabled gameplay retain the original 100-point capacity.

Pure regression tests were added for capacity bounds, percentage-preserving reconciliation, action costs and tick recovery. They remain unexecuted under the current instruction; no tests, Gradle build, Actions or JAR were run.

The default config comment for `core.progression.character-build-gameplay.enabled` now names both current consumers: bounded PvE combat bonuses and Survival stamina capacity. The switch remains off by default.

The companion catalogue now also styles the connected NPC Rescue source as available rather than leaving its former planned-route grey status.

The sidebar stamina bar now uses the same capacity-aware percentage as the Survival menu and action-bar feedback, so a larger derived capacity does not incorrectly display as permanently full or exceed 100%.

The companion catalogue now checks the live Population interaction/companion and Adventure/Pets feature gates before labelling NPC rescue as available; otherwise it clearly shows that route as disabled by server settings. This prevents the catalogue from promising an NPC service that is not enabled.

The rescue service's class-level documentation now calls these owner-bound, expiring claim windows rather than implying a physical encounter is spawned.

The RPG World Settings help now also states that Distance/Depth source switches require the separate mob Level Scaling feature to affect mob levels.


## Companion rescue integration completion and evidence binding — 2026-11-15

Completed the Friendly Living Population companion-rescue connection and recorded the final security correction. Friendly NPCs expose Begin Rescue only after the Village Protector quest is complete, hide it while the exact NPC/family rescue window is active, and expose Claim only while that owner's 15-minute window remains valid. Already-owned companion families are hidden. Both actions revalidate eligibility and the live registered NPC at click time; the claim path retrieves the server-held encounter token and never accepts a player-supplied token. The rescue grants a stabled companion and does not spawn a physical encounter.

The companion acquisition evidence verifier now binds proof to the exact catalogue family for both formats: recruitment identifies the family in its evidence ID, while rescue uses an opaque encounter token and therefore identifies the family in its trusted reference ID. It also checks that the catalogue entry permits the evidence source. This preserves real rescue token handling while preventing cross-family proof replay.

Source commits:
- `7f05a25d559213ef60495b46f0cf837975abc519` — initial family/source binding hardening.
- `30812feaad17d23b9f29be06925c926849f6daac` — corrected rescue binding to use its trusted family-bearing reference ID.
- `72e570cc4dfb616e610cb9b0f2da0c12d956c276` — added family-bound evidence regression coverage.
- `17dcd25745b5f49f9c8bc262c4d5e6e3cf74cd5e` — corrected and finalized the test assertions.
- `0bd3c1b9dc2a09964877c724cb37930b65220b09` — added a direct recruitment cross-family replay regression test.

Tests were added/updated but deliberately not executed. No Gradle build, GitHub Actions run, JAR creation, deployment, feature-gate activation, MineKeep/server operation, or changes to `master` were performed. Companion gameplay and Population interactions remain disabled by default pending the existing staging/acceptance process.



## Platinum Core V1 consolidated source continuation — 2026-11-15

Latest branch head for this checkpoint: `493c223725bc37f4b60d9c01a45f2bba0e1a38d9`.

The Owner's instruction remains source-only: continue through approved V1 reliability and player-journey work without mini-reports. Do not run Gradle, tests, CI reruns, JAR packaging, disposable-Paper acceptance, MineKeep/live-server operations, deployment, merge or release. All tests below are authored/updated only and remain unexecuted.

### Source changes in this continuation

- **Companion recovery:** stable/retrieve now persist a bounded health/equipment/horse-inventory snapshot with the roster record before removing or respawning the entity. Retrieval restores the saved snapshot before committing the new active entity identity; failed profile persistence removes the temporary spawn and restores the stable record. Added roster-state and snapshot-metadata regression coverage. Companion feature gates remain disabled.
- **Companion identity and interaction:** pending companion recovery now validates the exact saved entity identity before adoption; interaction handlers use explicit priority/cancellation semantics. Async dialogue/menu chat work is routed through module-owned scheduling and guarded against shutdown.
- **Quest input and rewards:** objective handlers that award progress now run after final uncancelled events. Dialogue replies are consumed while a dialogue session is active; invalid choices preserve the session and re-render the prompt instead of leaking input into public chat. Added a pure bounded dialogue-choice parser and tests. Profile reward claims reject malformed/unbounded keys and any pre-existing non-zero claim marker.
- **Economy capability contract:** atomic multi-account transfer and durable transfer receipt support are explicit provider capabilities. EconomyService now refuses to advertise/query durable transfer receipts unless both capabilities are present. Added a native-provider restart test covering fee-account balances, exact receipt matching, duplicate replay and transaction-ID detail mismatch.
- **Tombstone recovery:** extracted primary/backup selection into a non-mutating helper and added coverage for valid-primary preference, corrupt-primary backup fallback, missing-primary backup fallback and preserving both files when neither copy is valid. Extracted the durable claim sequence (intent → source removal → delivery → final receipt) into a small testable flow and added failure-stage tests. Ambiguous or partial delivery remains manual-review only; tombstones remain disabled pending acceptance.
- **Persistence hardening:** EventDirectorStore now uses bounded NOFOLLOW_LINKS reads, strict UTF-8 decoding, CREATE_NEW forced temporary writes, and copy-to-new-file backup rotation. CompanionPurchaseJournal now uses bounded no-follow reads, strict UTF-8, forced CREATE_NEW temp writes, validated atomic backup rotation and semantic read-back. Added symlink/hard-link, malformed-byte and backup-recovery regression coverage.

### Commits

- `38b8d750f46f1c8e8b33064f77803a4dbc6e92a4` — durable companion death recovery and survivor reconciliation.
- `1c8edfd128f28e5c30787a315f3b1caef4ed6fe2` — verify companion entity identity before recovery adoption.
- `83d61278e25e58b3b393e21f8f64c21e2fd4fcd5` — preserve companion health/equipment/horse inventory through stable retrieval.
- `a79759e9088ee5bb7286f2129710d40fb0cc9602` — fail closed on malformed/pre-existing profile reward claim markers.
- `575cdd3da18a224be18baf4bad4ed6ba2dbfbda0` — award quest/exploration progress only after final uncancelled events.
- `a1239bb9aa0472c413316f509110fe72019e5b69` — companion interaction and dialogue shutdown handling.
- `a620452a7d720e20bd8a70ff3e237366f96ab81f` — menu async chat cancellation/shutdown handling.
- `c697b6f1b32bdb1436b0a0c279718614e9f428cc` — dialogue choice handling, companion metadata validation and economy capability checks.
- `9d04afea056808c698e8eacc16676ed44e0afa47` — testable tombstone primary/backup recovery selection.
- `6d490dfef32e0b49f8ed2a3f88187d681e61e9e5` — backup-only tombstone recovery coverage.
- `c495c37849ed6dc28be0ed68cf199e46ba6e2739` — native economy transfer receipt/restart integration coverage.
- `c1b2b6f72d278b3e40396e2d9a65b81a40e06a32` — EventDirectorStore no-follow snapshot and backup I/O.
- `5f2a609a2b8241d82d394067d0c5c7bb6feedf45` — CompanionPurchaseJournal no-follow snapshot and backup I/O.
- `ef47a3fdade2fb4da1d94f8ba248df39fc27e2fb` — persistence temporary cleanup and post-directory path rechecks.
- `493c223725bc37f4b60d9c01a45f2bba0e1a38d9` — testable tombstone claim transaction ordering.

### Remaining V1 work and verification truth

- Tombstone Batch 1.2 has improved focused storage/claim-flow coverage, but a full service-level death/claim/restart harness, real inventory-transfer failure injection, synchronous storage-impact measurement and third-party protection compatibility remain open.
- Economy journal compaction remains design-only. The current journal is append-only and must not be truncated or rotated.
- Module dependency declarations are inventoried; the remaining repository-wide service/scheduler audit and selected Community/Property/Marketplace/Shop/Trade transaction review remain open.
- The selected player journey still needs the full menu-route reconciliation, progression/equipment integration review and reconnect/restart source trace.
- Player Vitality, Tombstones, Trade, Vehicles and other gated features remain disabled until their separate build and disposable-server acceptance gates pass.
- No build, test execution, compilation, CI result, JAR, Paper runtime, player/client acceptance or live-server result is claimed.

**Next source priority:** continue Batch 1.2 with safe service-level tombstone failure/restart seams, then finish the remaining persistence and menu/player-journey source audits. Keep the exact verification boundary above.



## Shared persistence strict UTF-8 closeout — 2026-11-15

The shared `SafeFileIO` layer now exposes a strict UTF-8 decoder that rejects malformed or unmappable byte sequences instead of silently replacing them. The decoder is used by PopulationExtractionJournal, AtlasYamlPersistence (covering Atlas reward/discovery/waypoint stores), ShopLedgerPersistence (covering shop order/sale ledgers), and PlayerProfileStore, including its embedded onboarding-step identifiers and profile snapshot validation.

Regression tests were added for the shared decoder, malformed extraction-journal bytes, malformed Atlas and shop-ledger snapshots, and malformed player-profile snapshots. Tests remain authored only and have not been run.

Source commits:
- `faf7b772ec78e5804f6e128fc4215270774c5779` — strict UTF-8 across shared persistence readers.
- `7c3ffce7c75eec2268b81d27689e62d35704ab8b` — strict PlayerProfileStore decoding and shared decoder test.
- `5e7559d3064f1ea97844ffcb7cccae3d0125c49a` — malformed-byte store regression tests.
- `e46c134d9212f084b6650aca4ec275fd33c1f560` — extraction journal test import correction.
- `84a8e9fd1cd99a6e7ae6fb515f763887a2ff6d8a` — PlayerProfileStore malformed-byte preservation test.

The source change does not alter YAML schemas or existing profile/journal formats. No player data, live files, or server state was accessed or modified.



## Strict UTF-8 persistence coverage extended across remaining stores — 2026-11-15

Extended the shared strict UTF-8 decoder to the remaining SafeFileIO-backed durable readers: CommunityStore, ModerationStore, DungeonInstanceLeaseStore, DungeonInstanceReturnStore, DungeonRunStore, MarketplaceLedger, PopulationNpcInventoryRepository, PopulationNpcLifeRepository, PopulationNpcRepository, PropertyDataStore, SpawnVillageBlueprintStorage and RewardTransactionLedger. Reward transaction keys decoded from Base64 now also reject malformed UTF-8. This complements the previous migration of PlayerProfileStore, PopulationExtractionJournal, AtlasYamlPersistence and ShopLedgerPersistence.

Source commits:
- `c9c347d1ed2e85ac9dd5f95f190155122b5e14ee` — Community, Dungeon and Marketplace readers.
- `48e71fab3dcaba1c4da621bdc5e99b269a497bd8` — Population, Property, Spawn Village and reward readers.

The shared strict decoder and representative malformed-byte preservation tests remain unexecuted. No Gradle, test, CI, packaging or runtime verification has been performed.

## Trade Escrow durable-file hardening — 2026-11-15

Trade escrow persistence now uses the shared bounded, no-follow file I/O helpers for strict UTF-8 reads, forced temporary writes and verified backup copies. Backup rotation is staged through a separate temporary file. Restore candidates are copied and validated before atomic replacement. The previous non-atomic move fallback has been removed: if the filesystem cannot provide atomic replacement, the operation fails closed.

Added semantic ledger validation for canonical session/offer UUIDs, distinct participants, participant-owned offers, source-slot bounds, valid states, required recipient identities and non-empty item snapshots. The trade escrow tests are extended with a semantically invalid primary/valid backup recovery case and malformed UTF-8 preservation coverage.

Tests are authored only; no Gradle/build/test execution. Runtime trade acceptance and feature gates remain unchanged.

---

## Trade Escrow durable-file hardening — 2026-11-15

Trade escrow persistence now uses the shared bounded, no-follow file I/O helpers for strict UTF-8 reads, forced temporary writes and verified backup copies. Backup rotation is staged through a separate temporary file. Restore candidates are copied and validated before atomic replacement. The previous non-atomic move fallback has been removed: if the filesystem cannot provide atomic replacement, the operation fails closed.

Added semantic ledger validation for canonical session/offer UUIDs, distinct participants, participant-owned offers, source-slot bounds, valid states, required recipient identities and non-empty item snapshots. The trade escrow tests are extended with a semantically invalid primary/valid backup recovery case and malformed UTF-8 preservation coverage.

Tests are authored only; no Gradle/build/test execution. Runtime trade acceptance and feature gates remain unchanged.

---

## Shop transaction identity validation — 2026-11-15

Purchase and marketplace-sale ledgers now require canonical UUID identifiers instead of accepting any 36-character mixture of hexadecimal characters and hyphens. This rejects malformed but superficially UUID-shaped paths before they can be persisted or loaded. Added a source test covering both ledgers.

Tests remain unexecuted under the source-only restriction. No transaction behaviour, pricing, feature gates or live services were changed.

---

## Marketplace ledger identity and settlement validation — 2026-11-15

Marketplace ledger loading now requires canonical UUIDs for listing, offer, receipt, parcel, seller, buyer, sender and recipient identities. Parcel IDs are restricted to the existing `sale-` and `return-` namespaces. Settlement transaction IDs must exactly match the listing's deterministic `marketplace:settle:<listing-uuid>` key, and unknown root sections are rejected rather than silently retained.

Added source tests for malformed persisted listing IDs, unexpected root sections and a settlement transaction ID that does not match its listing. Tests remain unexecuted; no settlement logic, economy state, feature gates or live services were changed.

---

## Community persistence path rechecks — 2026-11-15

CommunityStore now revalidates its primary, backup, temporary and restore paths immediately after creating missing parent directories, before any write or backup restoration. This closes the gap where a directory path could become unsafe between the initial path check and directory creation. Added a nested-directory save and backup-restore regression test.

No community membership, treasury, invitation, mailbox or other transaction rules were changed. Tests remain authored but unexecuted under the source-only boundary.

---

## Marketplace offer-to-settlement binding — 2026-11-15

Settlement creation now requires the deterministic transaction key for the listing. When a buyer offer is being accepted, the reservation must match an existing pending offer, its buyer and exact offered amount. Restart validation now checks that the selected offer remains pending while settlement is in progress and becomes accepted after the listing is sold. This prevents a persisted settlement from claiming an unrelated or altered offer.

Added source coverage for mismatched buyer, amount and transaction key, plus a valid matching-offer reservation. Tests remain unexecuted; no economy or live marketplace state was changed.

---

## Property store post-directory safety and cache isolation — 2026-11-15

PropertyDataStore now rechecks the primary, backup and temporary paths after creating the parent directory, immediately before persistence. After an atomic save it reloads the persisted file into its cache rather than retaining the caller's mutable YAML object, preventing later caller-side edits from silently changing in-memory state without a corresponding disk write.

Added source regression tests for nested-directory saves and caller-object mutation after save. Tests remain unexecuted; property claim rules and existing backup-recovery behaviour are unchanged.

---

## Fixed-arity command argument hardening — 2026-11-15

Added exact argument-count checks for the read-only health, platform, plugin inventory and performance diagnostics commands, covering both direct shortcut roots and `/platinum` routes. `/vitals` now rejects extra arguments as well. Existing permission checks and command capabilities are unchanged. Source-only; runtime acceptance remains outstanding.

---

## Property save commit/cache alignment — 2026-11-15

Refined the property save path so the cache is populated from the exact temporary YAML snapshot that was parsed and validated before atomic promotion. This avoids a second read after the disk commit: a post-promotion read error could otherwise report a failed save even though the file had already been committed. Added a regression test confirming that the cached value matches the validated on-disk snapshot rather than later caller mutations.

Tests remain unexecuted; source-only boundary remains in force.

---

## Property identity validation — 2026-11-15

Added a shared strict canonical-UUID parser for persisted property claim ownership, trusted-member identities, optional group ownership and interrupted-siege attacker records. Malformed or shortened UUIDs continue to fail closed: affected property claims are treated as unavailable/protected, while invalid stale siege identities are ignored during cleanup. Added pure parser regression tests for canonical, uppercase, missing, shortened and malformed values.

Tests remain unexecuted; no stored property records were migrated or rewritten.

---

## Build-warning cleanup — 2026-11-16

Replaced the deprecated Bukkit biome registry field with Paper's `RegistryAccess`/`RegistryKey.BIOME` API, and replaced the deprecated `GameRule.PLAYERS_SLEEPING_PERCENTAGE` constant with `GameRules.PLAYERS_SLEEPING_PERCENTAGE`. The test JVM now uses `--sun-misc-unsafe-memory-access=allow` on JDK 24+ to keep MockBukkit's current Byte Buddy `Unsafe.objectFieldOffset` compatibility path from printing the JDK terminal-deprecation warning. This is a scoped test-runtime warning suppression, not a claim that Byte Buddy has removed its Unsafe usage; remove the flag after the dependency updates to a supported mechanism.

Source-only changes; no build, tests, CI, JAR packaging, Paper/MineKeep operation, deployment, merge or release was run. Local Termux verification is still required.

## Final source-only command and test-source closeout — 2026-11-15

Completed the remaining clear command-arity defects found in the final static pass: `/platinum recovery` rejects extra arguments, and `/platinum rewards` accepts only the base report or the exact `inspect <transaction-id>` form. Both remain read-only and retain their existing capability gates.

Removed duplicate declarations of the trade escrow semantic-backup and malformed-UTF-8 tests from `PlayerTradeConfigTest.java`. The first copies remain and preserve the intended coverage; the duplicate method names had made the test source uncompilable.

No build, compilation, tests, CI, JAR packaging, Paper/MineKeep operation, deployment, merge or release was run. Feature gates and live settings remain unchanged. The remaining acceptance work is deliberately separate and must be completed before any gated feature is enabled.


## Termux test-source compile correction — 2026-11-15

The latest local build now passes compileJava, processResources, classes and jar; compilation then stops in compileTestJava on two test-source issues. Added the missing java.util.Map import to ShopTransactionRecoveryTest and changed the Bukkit YAML test save call to pass file.toFile() in AtlasWaypointStoreTest. These are test-only compile fixes; no production behaviour changed.

Source commits: e5dc3e0716cb2b9f31afa6caf56f5584aecccda6 and 37fe363671b23efa8a82b29d59f64884d026dfd1. Tests/build remain unexecuted by this pass. Please rerun the local clean test build. The two Bukkit deprecation warnings remain non-fatal and are separate cleanup work.


## Termux test-failure diagnosis and first correction pass — 2026-11-15

The latest user-run Gradle pass compiled production and test sources and executed 1,374 tests, with 88 failures and 8 skips. The XML failure details exposed several shared causes. This pass applies the first confirmed, narrowly scoped corrections:

- Disabled global JUnit extension auto-detection. MockBukkitExtension remains explicitly available to tests annotated with @ExtendWith; global auto-detection was starting a shared MockBukkit server before tests that manage MockBukkit themselves, causing repeated `Already mocking` setup failures.
- Raised the validated character-build attribute ceiling to 100 so the shipped Scout specialisation's stamina bonus of 15 is accepted; the old ceiling rejected the catalogue's own built-in default.
- Synchronized NativeEconomyProvider balance reads, processed-transaction checks and single-account transactions on the same provider monitor. This prevents concurrent transactions from reading the same before-balance and then appending conflicting journal transitions.
- Added a final journal-account checkpoint comparison during economy recovery, so a snapshot whose live balance conflicts with the journal's final recorded balance is rejected rather than silently accepted.
- Moved tombstone copy-source size validation ahead of destination creation, preventing an oversized-copy rejection from leaving an empty destination file behind.

Source commits: `95dbec39431cc69256289825b2c6305626811de9`, `47c28bf861f4fdd122a7f4dba58e1334b418ae0f`, `a12bda6a1a77e05506e07d2ab0e065fd2352dc75` (initial declaration edit, immediately corrected by `79c673621583ee15d0d4fc8e073c6508d6d4aafa`), `dbb5abb23e8bd07b85554c6730b24eaed2431a48`, `de75e60b3de0389a320fe5886fa6c352f3576c10`, and `2b6938e1a82f55aef4103c8b4dea27c62916614f`.

Not yet resolved from the supplied failure details: ConfigSchema/ModuleConfiguration defaults, companion roster/rescue assertions, tombstone access clock edge cases, symlink-recovery expectations in Atlas/Marketplace/Profile/Property/Spawn stores, TombstoneRepository item-payload fixture validity, TombstoneDirectory persistence, and native player-trading default. The user output also identified other storage and lifecycle failures whose full messages still need inspection. Do not weaken no-follow or backup-preservation rules to make symlink tests pass; preserve safe recovery behaviour and adjust the specific path handling or test expectations instead.

Verification boundary: these changes are source-only. No Gradle/test execution, CI, JAR, Paper runtime, MineKeep/live-server operation, deployment, merge or release was performed. The branch must be rerun locally before any of these corrections can be described as passing.

Report: `docs/PLATINUMBRIDGE_TEST_FAILURE_DIAGNOSIS_2026-11-15.md`.
## Approved planning workstream — Founding, Test Mode and Bedrock-first (2026-11-16)

Owner-approved direction, documentation only:
- Future collaborative voting: **mixed**.
- Onboarding: **console + in-game**, one shared persistent session.
- Test Mode administrative visibility: **safe**.
- Initial setup: **solo owner**; collaboration disabled.
- Test Mode must isolate test balances, items, transactions, purchases, permissions, properties and progression from Normal Mode.
- Bedrock mobile/touch/controller playability is a core requirement. MineKeep is the current host constraint; do not assume backend access to proxy Geyser/Floodgate forms, custom mappings, pack delivery or proxy extensions.
- Extend existing setup transaction, profile preview, capability, config, persistence/recovery, UI and platform foundations.

Next planning/implementation sequence: shared setup session → questionnaire → safe Control Catalogue → isolated Test Mode → approval integration → voting service/policy → Kingdom Hub → MineKeep Bedrock acceptance.

Detailed scope: [PLATINUMBRIDGE_V2_FOUNDING_SETUP_TEST_MODE_AND_BEDROCK_FIRST_PLAN_2026-11-16.md](PLATINUMBRIDGE_V2_FOUNDING_SETUP_TEST_MODE_AND_BEDROCK_FIRST_PLAN_2026-11-16.md).

No Java source, MineKeep server, proxy, production data, deployment or runtime configuration was changed by this documentation approval.


## FND-04 — fail-closed Test Mode isolation gate foundation — 2026-11-16

Added `TestModeIsolationRegistry` and focused tests. The registry covers the required data/authority boundaries (profiles, progression, currency/economy journals, items/inventory, trade/escrow, marketplace, mail, businesses, property/claims, world/spawn, rewards, analytics, permissions/unlocks and owner-tester mutations). All entries begin `UNVERIFIED`; each must be explicitly proven `ISOLATED` or marked `DISABLED_IN_TEST`. Any unverified entry blocks readiness.

This is only a fail-closed assessment contract: no global mode switch, isolated store namespace, store adapter or gameplay redirection has been implemented. Test Mode must remain unavailable. The audit also found that the existing `PlayerProfileModule` owner-tester join path can mutate the owner's real profile progression and native economy balance while attaching tester permissions. That existing live-data path is explicitly included as an unverified blocker and was not changed in this batch.

Focused tests were added but not run. No Gradle build, Paper runtime, Bedrock acceptance, MineKeep operation, deployment, merge or release was performed. Detailed design/status: [Founding, Setup, Test Mode and Bedrock-First Plan](PLATINUMBRIDGE_V2_FOUNDING_SETUP_TEST_MODE_AND_BEDROCK_FIRST_PLAN_2026-11-16.md).


## FND-04B — first live-store path audit — 2026-11-16

Audited the current persistence entry points for native economy, profiles/owner tester, community/mail, guild storage/bank requests, properties, player trade escrow, marketplace, shop purchases/sales, tombstones and dungeon run/instance registries. Confirmed these are separate live stores under different directories/files; no common Test Mode namespace or universal store-routing layer exists. World data and external plugin-owned data are additional unresolved boundaries. Every listed subsystem remains unverified for Test Mode. A partial profile/economy-only switch would be unsafe because caches, journals, recovery, item delivery and world state must all use the same scope.

The detailed path inventory and remaining audit scope are recorded in the Founding/Setup/Test Mode/Bedrock-first plan. No store paths were changed, no live data was copied or migrated, and Test Mode remains unavailable. No build/tests/runtime checks were run.


## FND-04C — expanded persistence boundary coverage — 2026-11-16

Expanded `TestModeIsolationRegistry` with additional fail-closed blockers for companion rosters/purchases, forge compensation, exploration/discovery/waypoints, population/NPC state and inventories, world events/rewards, boss/endgame stewardship, audit/moderation, tombstone transactions, dungeon instances/world lifecycle, skills/gathering/quests/loadouts, and external plugin/generated-world state. Updated the focused test to assert additional boundaries begin blocked. A second source audit located further persistence owners including adventure companion purchases, Atlas reward/waypoint/discovery stores, population repositories, event director, forge compensation, boss stewardship, audit/moderation, and tombstone transaction journal. None has been assessed as isolated. Detailed inventory is in the Test Mode plan. Tests remain unrun; no build/runtime checks or live data changes.


FND-04D added `requireActivationReady()` to the isolation registry. It throws with the unresolved subsystem list and is covered by the updated focused test, so a future mode controller has an explicit fail-closed assertion rather than relying on a caller to interpret a boolean or partial snapshot. No mode controller is wired and no Test Mode activation path exists. Tests remain unrun.


## FND-04E — remove owner join-time live-data mutations — 2026-11-16

Changed `PlayerProfileModule`: verified-owner join still receives the existing scoped owner permission attachment when configured, but it no longer automatically sets maximum profile progression/unlocks or tops up the native economy balance. The join message now states that live progression and balance are unchanged and isolated Test Mode is not yet available. The legacy tester restore/reconciliation command remains for older sessions. This removes the automatic live-data mutation side effect; it does not establish isolated test data, and the owner-tester subsystem remains unverified for Test Mode. No tests/build/runtime checks were run.


## FND-04F — native and cross-cutting Test Mode boundary audit — 2026-11-16

Expanded the isolation registry with six additional fail-closed boundaries: vanilla player data/ender chests, world chunks/generated world files, server configuration/setup approvals, resource packs/client delivery, scheduled tasks/caches/in-memory state, and external economy/network provider state. Focused tests now assert these boundaries start unverified.

The source audit recorded further persistence owners and cross-store paths: companion purchase journal; audit JSONL storage; Atlas reward/waypoint/discovery stores; Forge compensation plus profile writes; population extraction plus NPC inventory; boss stewardship; guild storage/bank requests; moderation; property cache/recovery; setup approvals/audit/transaction/config backups; shop order/sale ledgers; and spawn-village blueprints. Full details and the next gates are in [FND-04F Native and Cross-Cutting Test Mode Boundary Audit](FND-04F_NATIVE_AND_CROSS_CUTTING_TEST_MODE_BOUNDARY_AUDIT_2026-11-16.md).

This remains an inventory and fail-closed assessment contract. No entry is marked isolated, no mode controller or store router exists, and Test Mode remains unavailable. In particular, server-managed player/world files, caches, scheduled tasks, audit policy and external providers cannot be made safe by redirecting only PlatinumBridge's plugin data folder. Focused tests remain unrun; no Gradle build or runtime acceptance was performed.


## FND-04G — remove retired owner live-mutation code — 2026-11-16

Removed the now-unreferenced private `applyMaximumTesterProgress` and `topUpTesterBalance` routines from `PlayerProfileModule`. These routines had previously been the code paths that could export/modify the real owner profile and top up the native balance for tester use. Their automatic join-time call sites had already been removed in FND-04E; this follow-up removes the dormant mutation implementation so it cannot be accidentally reconnected as a convenience path. The existing offline restore/reconciliation flow remains intact for legacy sessions. This still does not create isolated test data or make the owner-tester subsystem Test Mode safe. No tests/build/runtime checks were run.


### FND-04G — module lifecycle and cross-store mutation trace — 2026-11-16

Traced representative module construction and task ownership across Adventure, Explorer, Population, Forge, Audit, Shop, Spawn Village and Dungeon. These modules combine persistent stores with shared profile writes, item/world mutations, delayed callbacks, repeating tasks, recovery queues and chunk/world lifecycle. The audit now records why a future immutable operation scope must be captured and propagated through the full transaction and every callback, rather than consulting a mutable global mode flag. The same audit records removal of the retired private owner max-progression and balance-top-up methods; the legacy offline restore path remains. See the FND-04F audit document for detail. No new Test Mode routing or activation was added; all boundaries remain unverified.


## FND-04H — immutable operation-scope contract — 2026-11-16

Added `TestModeStorageScope`, an immutable LIVE/TEST value. A TEST scope requires a unique test-session UUID; invalid LIVE/TEST combinations are rejected, and the namespace segment is distinct. Added focused unit tests. The contract is intentionally not connected to any existing store yet: it does not create directories, redirect persistence, or prove isolation. It is the token future adapters must capture once and propagate through the whole transaction and all delayed/recovery work. All activation blockers remain unverified. Tests and build remain unrun.


## FND-04I — first scope-aware persistence adapters — 2026-11-16

Added `TestModeStoragePaths` and explicit scope-aware constructor overloads for Atlas discoveries, waypoints and reward claims. LIVE scope resolves to the existing historical file paths; TEST scope resolves below a unique per-session directory. The path helper rejects absolute/traversal paths and leaves directory creation and the existing safe persistence/recovery checks to the store. Focused tests now cover path separation and that Atlas test records do not appear in LIVE or another test session.

The Explorer module still constructs the LIVE-default stores; no runtime Test Mode selection or scope propagation is wired. This is an adapter foundation, not a completed isolated gameplay subsystem, so the exploration boundary remains unverified and the global Test Mode gate remains closed. Tests/build/runtime checks remain unrun.


## FND-04J — module-wide immutable scope propagation — 2026-11-16

Extended `ModuleRegistry` and `ModuleContext` so one immutable storage scope can be captured at registry construction and passed unchanged to every module context. Existing constructors default to LIVE. `ExplorerModule` now passes its captured context scope into all three Atlas stores. The normal `Platinum` bootstrap still uses the default LIVE constructor, so no Test Mode selection or activation is exposed. Added a focused MockBukkit test for scope identity propagation; it has not been run. This is a controlled injection point for future module-scoped adapters, not proof that the remaining module graph is isolated.


## FND-04K — scoped companion/population journals and fail-closed modules — 2026-11-16

Added scope-aware constructor paths for the companion purchase journal and population extraction journal. Adventure and Population modules pass their immutable context scope into these stores. Focused tests cover separation from LIVE and other TEST sessions. Because these journals are only one part of the corresponding gameplay transactions, both modules now refuse to enable gameplay when supplied a TEST scope: Adventure still depends on live profiles/entity/inventory state; Population still depends on unscoped NPC repositories, world mutations and recovery. This is an explicit fail-closed guard, not a completed isolated subsystem. No tests/build/runtime checks were run.

## FND-04L — scoped Forge compensation and module guard — 2026-11-16

Added a scope-aware Forge transaction-service constructor and routed the compensation journal path through the immutable module scope. ForgeModule passes its scope and disables Forge gameplay under TEST scope. A focused journal test covers separation between LIVE and independent TEST sessions. Forge remains unverified/disabled for Test Mode because player profiles/XP, economy, inventory, item identity and recovery are not yet isolated. No tests/build/runtime checks were run.

## FND-04M — scoped spawn-village/property paths and world-module guards — 2026-11-16

Added scoped paths for spawn-village blueprints/backups and property claims. SpawnVillageService and PropertyService now resolve their plugin-owned data using the captured scope. SpawnVillageModule and PropertyModule refuse to enable in TEST scope because their world edits, chunk protection, homes, furniture, siege and rollback effects are not isolated. Added a property-store separation test. These are scoped persistence foundations only; neither world module is isolated. Tests/build/runtime checks remain unrun.

## FND-04N — global Test Mode activation barrier — 2026-11-16

ModuleRegistry now rejects any TEST storage scope until the full evidence-backed isolation assessment and activation gate are integrated. This closes a gap where a TEST-scoped registry could otherwise start modules that still wrote to LIVE stores. Existing constructors remain LIVE by default. Added a focused test for the rejection. This is an unconditional fail-closed barrier; individual scoped store adapters do not permit a live Test Mode session. Test/build/runtime checks remain unrun.

## FND-04O — scoped shop ledgers and Test Mode guard — 2026-11-16

ShopService now resolves order and sale ledgers using the captured scope; ShopModule passes that scope and disables shop gameplay under TEST. Added a focused test for order/sale separation across LIVE and multiple TEST sessions. The whole module remains disabled because wallet debits, inventory changes, delivery and auto-sell state are not isolated. Tests/build/runtime checks remain unrun.

## FND-04P — scoped player profiles and profile-module guard — 2026-11-16

PlayerProfileStore, PlayerProfileService and PlayerProfileModule now carry the captured scope; profile records, backups, temporary files and profile exports resolve under the selected namespace. Added a focused test for separation across LIVE and distinct TEST sessions. PlayerProfileModule refuses TEST scope because owner identity, tester permission attachments, import/export/reconciliation and lifecycle side effects are not yet isolated. The central profile module therefore remains unavailable in Test Mode. No tests/build/runtime checks were run.

## FND-04Q — scoped native economy and module guard — 2026-11-16

NativeEconomyProvider now resolves balances, transaction journal and related recovery files using the captured scope. EconomyModule passes that scope and refuses TEST startup because audit, profile-linked transfers, risk monitoring and provider side effects are not yet isolated. Added a test for balances and processed receipts across LIVE and distinct TEST sessions. The economy module remains disabled/unverified for Test Mode. No tests/build/runtime checks were run.

## FND-04R — scoped audit logs — 2026-11-16

AuditLogService and AuditModule now use the captured storage scope for append-only JSONL audit files. Existing constructors remain LIVE by default. Added a test proving TEST audit events do not appear in LIVE or another TEST session. This does not complete audit policy: setup approvals, moderation, owner/security records and external audit integrations still need explicit treatment. No activation boundary is marked isolated from this adapter alone. Tests/build/runtime checks remain unrun.

## FND-04S — scoped community document and social-module guard — 2026-11-16

CommunityService now resolves the main community and moderation documents under the captured scope. Added a CommunityStore separation test. CommunityModule refuses TEST startup because guilds, parties, mail, reports, moderation, faction/town/nation state, guild storage/banking, treasury operations and delayed settlement tasks remain unisolated. This is only a scoped document foundation; the social subsystem remains disabled/unverified. Tests/build/runtime checks remain unrun.

## FND-04T — trade, marketplace, guild-bank and tombstone transaction storage scope — 2026-11-16

Added captured-scope path resolution for the player trade escrow ledger, marketplace ledger and Guild Bank request journal. `PlayerTradeService` now uses the scope carried by its `ModuleContext`; `GuildBankService` receives the same immutable scope from `MarketplaceModule`. Existing LIVE paths remain unchanged.

`TradeModule` and `MarketplaceModule` explicitly refuse TEST startup. This is required because the transaction paths still touch server-managed player inventories and item PersistentDataContainer markers, `Player#saveData`, marketplace mail/parcels, economy settlement, guild treasury state, delayed settlement and restart recovery. A scoped YAML journal alone is not enough to isolate those effects.

`TombstoneRepository` and `TombstoneTransactionJournal` now provide explicit scope-aware constructors while preserving LIVE-default constructors. Added `TombstoneScopedStorageTest` for record and transaction-journal separation between LIVE and a distinct TEST session. This is storage-adapter support only: there is no integrated tombstone gameplay module or proof that player inventory, world marker/block state, delivery and recovery are isolated.

No subsystem is marked ISOLATED by this batch. The global `ModuleRegistry` TEST-scope barrier remains unconditional. Tests were added but not executed; no build, runtime, Bedrock or MineKeep verification was performed.


## FND-04U — dungeon history, return anchors and challenge moderation scope — 2026-11-16

Added explicit scope-aware constructors for `DungeonRunStore`, `DungeonInstanceReturnStore` and `PlayerChallengeGovernance`. Their primary, backup and temporary files now resolve beneath the captured TEST session namespace while preserving the historical LIVE paths. `QuestModule` passes its immutable `ModuleContext` scope to these stores and refuses to start quests, dungeons, arenas and endgame in TEST scope. The guard runs before challenge-store loading, dungeon recovery and orphan-entity cleanup.

Added `DungeonScopedStorageTest` covering separation of run history, instance return anchors and player-created challenge governance between LIVE and two independent TEST sessions.

This does not isolate the actual Bukkit world, player inventories, entity/PDC state, profile/quest rewards, NPCs, scheduled callbacks or external instance/world providers. The dungeon wave activity uses loaded server terrain and shared player/profile state; no isolated disposable dungeon world is available from this work. The quest/dungeon module remains disabled in TEST and no isolation status is promoted. The global `ModuleRegistry` TEST barrier remains unconditional. Tests were authored but not run; no build or runtime verification was performed.


## FND-04V — event director and boss stewardship scope; survival module guard — 2026-11-16

Added scope-aware storage to `EventDirectorStore` for event schedules, participation and reward claims. `SurvivalModule` passes its captured context scope to the store and now blocks TEST startup before loading event history, initialising player survival state, registering recipes/listeners or scheduling world/event tasks. This is necessary because survival effects, medical stations, event mobs/drops, player state and event rewards are not isolated.

Added scope-aware constructors through `BossStewardshipLedger`, the Dragon/Wither ledger facades and their endgame services; `QuestModule` passes the captured scope to those services. The wider QuestModule remains fail-closed in TEST as recorded in FND-04U, so this does not enable boss progression or world interaction in Test Mode.

Added `EventDirectorScopedStorageTest` for separation of event schedule/reward-claim storage between LIVE and independent TEST sessions. No boss or event subsystem is marked ISOLATED: actual world state, player state, spawned entities, item drops, event reward/profile effects and scheduled work still require end-to-end isolation and acceptance. The global `ModuleRegistry` TEST barrier remains unconditional. Tests were authored but not run; no build/runtime verification was performed.


## FND-04W — bootstrap-owned gameplay and task lifecycle boundary — 2026-11-16

A second bootstrap audit found important gameplay services that sit outside the registered module graph. `TombstoneService` is created in the global events bootstrap and directly captures vanilla death drops, writes durable tombstone records, places protected world markers and restores items into vanilla player inventories. It now receives the exact immutable `ModuleRegistry.storageScope()` value and rejects TEST scope until vanilla player data, world marker state and claim/restart recovery can be isolated. A focused pure guard test covers LIVE acceptance and TEST rejection.

`TeleportCountdownService` also receives the registry scope. It refuses to begin player/world teleport operations in TEST scope; a focused guard test covers both scope outcomes. This prevents shared-world movement from silently crossing the Test Mode boundary.

The plugin now constructs `ModuleRegistry` immediately after configuration loading, before legacy mechanics, rewards, progression bootstrap and dungeon recovery. Its immutable scope is then passed to the dungeon instance bootstrap, which explicitly skips loading the LIVE lease registry or creating a world provider under TEST scope. This closes an ordering hole where live gameplay bootstrap could run before the registry's global TEST barrier had a chance to reject activation. `ModuleRegistry.storageScope()` is now the single scope accessor for bootstrap-owned services as well as registered modules.

**Remaining bootstrap gap:** the two-argument `ModuleRegistry` constructor still defaults to LIVE, and no owner-controlled Test Mode selector or durable activation workflow exists. Legacy `MechanicsManager`, `RewardsManager`, progression services, menus, player quality-of-life and several global command/event services still need explicit scope-aware review before a future TEST scope can be selected. The unconditional registry TEST barrier remains in place; this batch does not enable Test Mode.

**Task ownership audit:** module-owned timers/delayed work should use `ModuleContext` so partial startup rollback and module shutdown cancel them. The source scan also found older direct scheduler paths in legacy mechanics, menus, quest dialogue, spawn/community callbacks and mob-profile callbacks. Marketplace join recovery and player-trade retry recovery were rechecked in the current source and already use their owning `ModuleContext`; they are not counted as outstanding escapes. Some global services have their own `AutoCloseable` shutdown owners (UI, audit and runtime health); the remaining direct callbacks still need explicit task handles, failure handling and cancellation. This list is a follow-up audit inventory, not a claim that every callback has been migrated. Tests were authored but not run; no build, runtime, Bedrock or MineKeep verification was performed.


## FND-04AM — diagnostic report session scoping — 2026-11-16

`DiagnosticService` now captures the same immutable storage scope as the plugin bootstrap. LIVE retains `diagnostics/latest-report.txt`; TEST resolves reports beneath its own `test-<session-uuid>/diagnostics/` directory. Report writing rejects symlink scope roots, directories, destinations and temporary files. `Platinum` now captures one explicit LIVE scope before diagnostics are constructed and passes the exact scope into `ModuleRegistry`. Runtime health monitoring is LIVE-only because it currently validates shared `config.yml` and the root plugin data directory; it is skipped/rejected under TEST scope. A focused test verifies test reports cannot create or overwrite the LIVE report. Server logs, external diagnostics, shared configuration and setup recovery remain outside this isolation boundary. Test Mode remains unavailable; no build/test/runtime verification was performed.

## FND-04AN — setup wizard draft session scoping — 2026-11-16

`ServerSetupWizardSessionStore` now supports the immutable storage scope. The historical file constructor remains LIVE-compatible; the new plugin-root + scope constructor resolves the wizard draft under the selected namespace. `PlatinumCommand` passes the exact `ModuleRegistry.storageScope()` to its shared console/in-game wizard store. A TEST draft is therefore separate from LIVE and other test sessions. Added a focused store test for cross-session separation; not run. The Test Mode command allow-list still blocks approval/apply/config mutation and gameplay commands. Test Mode remains unavailable.

## FND-04AO — shared storage-scope invariant — 2026-11-16

`ModuleRegistry` now rejects construction when its immutable scope differs from the `DiagnosticService` scope. This prevents module data and diagnostics from silently writing to different namespaces. The TEST activation rejection remains first and unchanged. Added a focused mismatch test; not run. `Platinum` supplies the same captured LIVE scope to both services.

## FND-04AP — Test Mode setup command grammar correction — 2026-11-16

Corrected `TestModeCommandPolicy` against the actual command dispatcher: the safe wizard is nested under `/setup wizard ...`, not a flat `/setup start` route. The allow-list now includes profile, spawn and respawn steps and checks exact argument counts; catalogue remains separately allowed. Rewrote tests for both direct `/setup` and `/platinum setup` entry points, blocked help/apply, malformed input and unredacted diagnostics. Tests not run; Test Mode remains blocked.

## FND-04AQ — Test Mode tab-completion privacy — 2026-11-16

The command execution allow-list was not enough: `onTabComplete` still used the LIVE suggestion engine and could expose staff roots, online names, tombstone IDs, moderation targets and recovery records. Test Mode tab completion now returns only `/platinum setup`, safe catalogue categories/pages and the owner wizard's static questionnaire actions/options. All other command roots return no suggestions. Focused tests added but not run; Test Mode remains blocked.

## FND-04AR — expanded isolation register — 2026-11-16

Added five unverified boundaries to the central Test Mode isolation register: diagnostic reports/runtime health, setup wizard drafts, command and tab-completion surface, external API/direct plugin callers, and server logs/external diagnostics. All remain UNVERIFIED; no status was promoted merely because adapters or guards were added. The direct plugin-instance/public getter path remains explicitly unresolved despite disabling Bukkit service-provider registration. Focused registry assertions added but not run.

## FND-04AS — server-wide configuration and setup recovery guard — 2026-11-16

`ConfigurationEngine` now captures the same immutable scope as diagnostics and the module registry. Under TEST, startup requires an existing regular `config.yml` and validates it without calling `saveDefaultConfig`; config preview/impact, runtime reload, protected setup reload and save are blocked. Startup setup journal/config-digest/backup inspection is skipped under TEST. `ServerSetupTransactionExecutor` rejects TEST before constructing LIVE approval/backup/audit/journal stores and repeats the guard before apply. Added pure scope-policy tests, not run. The shared configuration remains a read-only LIVE input, not an isolated TEST config; `SERVER_CONFIGURATION_AND_SETUP_APPROVALS` remains UNVERIFIED and the global TEST activation barrier remains.

## FND-04AT — direct config-writer audit — 2026-11-16

A targeted source search found additional direct `config.yml` writers. `AdminModule` now skips developer-setting registration under TEST because those settings save the shared LIVE config. `SpawnVillageService.setServerSpawn()` and `saveRegionSelection()` refuse TEST before mutation; its module already refuses TEST startup because world state is not isolated. `PlatinumMenu` direct writers remain behind its TEST bootstrap skip; `PlatinumCommand` direct writers remain behind the strict command policy and absent inventory listener. This is a targeted search, not an exhaustive guarantee. The public plugin instance/getConfig getter remains an unresolved direct-caller boundary; server configuration and setup approvals remain UNVERIFIED.

## FND-04AU — inherited Bukkit config API guard — 2026-11-16

`Platinum` now detaches the `getConfig()` object under TEST scope and blocks inherited `saveConfig()`, `reloadConfig()`, `saveDefaultConfig()` and root `saveResource("config.yml")` calls. Initial TEST config loading uses `super.reloadConfig()` only after checking that the existing LIVE file is a regular non-symlink file. Root config resource detection normalizes dot segments and Windows separators. A focused path test was added but not run. This protects normal Bukkit entry points, not hostile filesystem/reflection access; direct external plugin callers and server configuration remain UNVERIFIED.

## FND-04AV — content definition namespace isolation — 2026-11-16

`ContentModule` now resolves both `content/` and `content-packs/` through its captured `ModuleContext.storageScope()`. LIVE keeps the historical paths; TEST reads only its own session directories. Built-in definitions remain shared immutable code. A path test was added but not run. Source inspection found only local Bedrock manifest/ZIP pack builders and no first-party client pack delivery call (`setResourcePack`/send equivalent); actual Bedrock/Geyser delivery remains unsupported/unverified. `RESOURCE_PACKS_AND_CLIENT_DELIVERY` remains UNVERIFIED.

## FND-04AW — first-party module Test Mode gates — 2026-11-16

Corrected existing Test Mode guards that previously logged and returned without `ModuleContext.markBlocked()`, which could leave a module incorrectly reported ENABLED. Shop, Forge, Economy, Properties, Community, Adventure, Population, Spawn Village, Profiles and Admin now report intentional BLOCKED state. Added early TEST gates to UI, HUD, item identity, equipment mastery, combat/encounters, sleeves, abilities, character builds, skills, professions, mob profiles/behaviour, movement/aerial abilities, vehicles, vitality, starter kits, majority sleep, Explorer and placeholders. These gates run before service creation/listeners/tasks. Platform detection remains read-only; Content and Audit use scoped paths. Global TEST registry barrier remains; tests not run.

## FND-04AX — diagnostic detail and shared-log containment — 2026-11-16

Under TEST scope, `DiagnosticService` now keeps detailed events/recovery notes in the session-scoped report and does not emit them to the shared Bukkit logger. `Platinum.writeDiagnosticReport()` logs only a generic report-updated message. The plugin captures scope before data-directory preparation and skips LIVE legacy-directory migration in TEST. External plugin inventory/legacy adapter scanning is also skipped in TEST. Added a test asserting no test diagnostic detail reaches the shared logger; not run. Bukkit/Paper/Geyser/third-party/host logs and direct logger calls remain outside this boundary; server logs and external plugin state remain UNVERIFIED.

## FND-04AY — isolation registry coverage and blocked-state regression — 2026-11-16

Added `CONTENT_DEFINITIONS_AND_CUSTOM_PACKS` and `MODULE_REGISTRY_AND_FEATURE_READINESS` to the fail-closed isolation registry; both remain UNVERIFIED. Extended the registry test to assert they block activation. Added a ModuleRegistry lifecycle test proving `markBlocked()` reports BLOCKED and rolls back tracked resources exactly once. Tests not run; no assessment status promoted.

## FND-04AZ — scoped diagnostics fallback and content/audit log containment — 2026-11-16

`ModuleContext` now creates its fallback `DiagnosticService` with the exact captured storage scope instead of silently defaulting to LIVE, and rejects a collector from a different scope. This also means `AuditModule` receives a scope-matched collector even when a registry is constructed without an explicit diagnostics service. `AuditLogService` validates collector/scope agreement and suppresses direct shared-logger fallback messages in TEST scope. `ContentModule` routes loader messages through a non-parenting logger into the session-scoped diagnostic report in TEST, while LIVE retains the normal plugin logger. Focused tests were added for scoped fallback and mismatch rejection; they have not been run.

## FND-04BA — block unscoped JavaPlugin resource copies — 2026-11-16

The inherited `JavaPlugin.saveResource(...)` API always writes beneath the shared plugin data folder. Blocking only `config.yml` was insufficient because a caller could target other LIVE stores. `Platinum.saveResource()` now rejects every call under TEST scope and fails closed if the storage scope has not yet been captured; LIVE behavior is unchanged. The resource-copy test now checks TEST rejection, LIVE compatibility and pre-bootstrap rejection. A future test resource must use a purpose-built scoped path helper. Test not run; direct filesystem/reflection access remains uncontained.

## FND-04BB — scope-preserving core diagnostic fallbacks — 2026-11-16

`ConfigurationEngine` and `ModuleRegistry` now create fallback `DiagnosticService` instances using their captured immutable scope and reject mismatched collectors. `ModuleContext` already had the same behavior from FND-04AZ. This prevents omitted optional diagnostics dependencies from silently creating LIVE reports or using shared logger fallback paths in future TEST-scoped execution. The ModuleRegistry TEST constructor barrier remains unconditional and is still enforced. No focused test added for these constructor paths; no tests/build/runtime run.

## FND-04BC — read-only Test Mode shutdown — 2026-11-16

`Platinum.onDisable()` now skips `ConfigurationEngine.saveConfigurations()` entirely under TEST scope and records an informational scoped diagnostic that shared LIVE config was left unchanged. The prior engine guard already prevented the write; this removes a misleading shutdown error and makes the no-write path explicit. LIVE shutdown save behavior is unchanged.

## FND-04BD — first-party gameplay isolation registry expansion — 2026-11-16

Added explicit UNVERIFIED Test Mode boundaries for player UI/HUD preferences, item factories/identity/PDC, combat/encounters, abilities/movement/cooldowns, mob AI/entity metadata, health/food/attributes, world time/weather/sleep, vehicles/entity ownership, starter-kit join delivery/receipts, placeholder player-data exposure, and plugin data migration/shutdown writers. Extended the registry test to assert these remain blockers. No status promoted; test not run.

## FND-04BE — detached config snapshot regression coverage — 2026-11-16

Extracted `Platinum.detachedConfigSnapshot(FileConfiguration)` and added a focused test proving that mutating the returned YAML snapshot does not mutate the loaded LIVE config object and that inherited defaults remain readable. Test is authored but not run; it proves the copy helper only, not filesystem sandboxing or third-party plugin isolation.

## FND-04BF — setup wizard failure logging scope — 2026-11-16

The owner setup wizard's scoped draft store could still emit raw `IOException` path/details to the shared Bukkit logger. In TEST scope, `PlatinumCommand` now records a generic setup-draft failure through the scoped `DiagnosticService`; LIVE retains its existing detailed log behavior. The in-game/console response remains generic. No Test Mode command or runtime was executed; no tests run.

## FND-04BG — diagnostic report failure containment — 2026-11-16

`Platinum.writeDiagnosticReport()` now routes report-write `IOException` evidence through the session-scoped `DiagnosticService` in TEST scope instead of emitting the stack trace to the shared server logger. LIVE behavior is unchanged. No report write was triggered; no tests/build/runtime were run.

## FND-04BH — safe Test Mode readiness catalogue entry — 2026-11-16

The read-only control catalogue now includes a synthetic `testmode.isolation` entry in the `diagnostics` category. It clearly reports Test Mode as CRITICAL/BLOCKED and shows the number of source-defined isolation boundaries still unverified, without exposing private data, exception details, permission nodes or actions. It explicitly states that the inventory is not yet connected to a durable owner-reviewed assessment workflow and no mode switch is exposed. A focused catalogue test was extended; not run.

## FND-04BI — prevent LIVE-default constructor bypasses — 2026-11-16

Added `Platinum.storageScope()` and changed convenience constructors for `ModuleRegistry`, `ConfigurationEngine`, `AuditLogService`, `RewardsManager` and `TombstoneService` to inherit the Platinum instance's captured scope rather than silently defaulting to LIVE. `MechanicsManager` now rejects TEST at construction as well as during `init()`. Non-Platinum compatibility constructors retain LIVE defaults. This closes accidental first-party constructor bypasses, not arbitrary third-party filesystem/API access. No tests/build/runtime run.

## FND-04BJ — direct public constructor guards — 2026-11-16

Added TEST-scope constructor rejection to `DefaultPlatinumApi`, `AtlasCommand`, `FeedbackCentre`, `PlatinumMenu` and `PlayerQualityOfLife`. This prevents a third-party plugin holding the Platinum instance from bypassing bootstrap skips by directly constructing these known first-party API/player-facing components. The owner setup command and safe catalogue remain the intended control surface. Arbitrary external plugin, reflection, Bukkit and path-only store access remain UNVERIFIED. No tests/build/runtime run.

## FND-04BK — plugin-bound constructor scope inheritance — 2026-11-16

Closed a convenience-constructor scope bypass: plugin-bound PlayerProfileService, PlayerProfileStore, NativeEconomyProvider, PropertyService, ShopService, ForgeTransactionService and BossStewardshipLedger constructors now inherit the captured Platinum scope. ModuleContext's convenience constructors do likewise, and its unreachable LIVE diagnostic fallback was removed. The Test Mode config snapshot now deep-copies defaults rather than sharing the LIVE defaults object; its focused test was extended. Low-level path-only compatibility constructors still require callers to choose/pass a scope explicitly. External direct filesystem/API access remains unverified. Tests/build were not run.

---

## V2-01P / V2-03I / V2-04C source continuation — 2026-11-16

Owner approved source-only continuation of the V2-01/V2-03/V2-04 foundation queue on `feature/standalone-core`.

- **V2-01P:** Explorer Scope now uses the named `explorer.scope` capability. Its existing permission node is declared with operator-only default, preserving the previous access boundary. Auto-Sell Chest and native spawner admin bypasses now use `admin.shop.manage` and fail closed if the capability service is unavailable. ModuleContext resource tracking rejects duplicate tracking of the same object and uses identity-based removal for untracking and completed/cancelled task cleanup.
- **V2-03I:** Added explicit `/platinum recovery forge-review <id> <reason>` and `guildbank-review <id> <reason>` escalation actions, plus `forge-refund-confirm` and `guildbank-commit-confirm` receipt-gated reconciliation actions. Confirmation requires exact durable provider evidence (Forge debit + deterministic refund receipts; Guild Bank exact transfer receipt) and changes journal status only. All actions require the named recovery capability and audit event. No refund, transfer, retry, item grant/removal or inventory mutation is performed. A tested `RecoveryReceiptPolicy` denies reconciliation when lookups are unsupported/incomplete or any required receipt is absent.
- **V2-04C:** Explorer Scope range and cooldown now have bounded typed schema entries and a single service-owned prepare/apply/verify/rollback participant. It registers only when the Scope listener was successfully activated. The complete current SERVICE_RELOAD inventory is three paths: HUD refresh plus Explorer Scope range/cooldown; the schema test asserts this exact set. Other unowned config paths remain restart-required.
- Focused tests were added for capability mapping, permission declaration, config reload policy and bounds, immutable Scope settings, and identity-safe resource removal. Existing Forge/Guild Bank journal tests cover durable manual-review state and restart persistence; new symlink-based write-failure tests verify fail-closed behaviour, target-file preservation and in-memory rollback for both journals.
- Tests are authored but **not run**. No Gradle build, CI, JAR, Paper runtime, provider operation, MineKeep/live-server, deployment, merge or release was performed.
- Batch reports: `PLATINUMBRIDGE_V2_01P_RESOURCE_OWNERSHIP_AND_EXPLORER_AUTHORIZATION_2026-11-16.md`, `PLATINUMBRIDGE_V2_03I_STAFF_MANUAL_REVIEW_ESCALATION_2026-11-16.md`, and `PLATINUMBRIDGE_V2_04C_EXPLORER_SCOPE_SERVICE_RELOAD_2026-11-16.md`.


## 2026-11-17 — Player Experience continuation

Latest source-only batch on feature/standalone-core: Character parent navigation is preserved across Skills, skill details, Equipment Mastery, Professions and active-job confirmation; skill details expose configured stat bonuses/reward sources; Community category destinations are flattened and click-time availability tests updated.
See PLATINUMBRIDGE_PX01_CHARACTER_SOURCE_AUDIT_2026-11-17.md and PLATINUMBRIDGE_V2_PLAYER_EXPERIENCE_WORKSTREAM_2026-11-17.md.
Build/test execution remains pending owner Termux verification.


## 2026-11-17 — Shared menu navigation foundation

Added MenuNavigationLayout with tested bottom-centre slot rules and migrated the main Character/Profile/Survival/Progression/Skills/Professions/Equipment Mastery/Forge, category-root and shop/market back controls. Emergency Respawn is now at the bottom-left of Player & Profile; confirmation back is bottom-centre. Source-only; Termux build/test and in-game acceptance pending.


Compact community navigation also migrated to shared bottom-centre back controls: Community Groups, Party Travel, Towns & Nations, faction/settlement confirmations and 36-slot Treasury History. The Handbook's existing back control is preserved because its centre-bottom slot contains Village Services.

## 2026-11-17 — Character gameplay integration, first pass

Wayfinder's Trail Mark is now registered as a real profile-entitlement-gated ability: nearest hostile compass mark, 8 stamina, 30-second cooldown, 8-second temporary target with safe conditional restoration. Bulwark's Unyielding and Duelist's Measured Strike now contribute source-labelled +0.02 defence and +0.02 damage through the canonical stat projection and bounded PvE combat adapter. Added CharacterBuildService regression coverage. Deep Survey remains a declared but unimplemented passive; mining speed and gathering yield are still projection-only. Source-only; no tests/build/runtime verification. See the PX-01 audit and V2 player-experience workstream documents.

## 2026-11-17 — HUD progression and temperature pass

The sidebar now keeps Thirst/Stamina and adds a fixed temperature meter using the configured cold/heat danger thresholds. Its rotating panels now cover Player, Character (profession and skill levels), and Survival. Temperature helper tests added. Mana remains deliberately absent pending a real resource owner, regeneration rules and gameplay costs. Source-only; local tests/build and Paper runtime verification remain pending. See the 2026-11-17 PX-01 audit and V2 player-experience workstream.

## 2026-11-17 — Visibility-aware mob tracker

Boss bars now require actual line of sight, a 3-second spotted-memory window, or a 6-second combat-engagement window. Engagement is recorded from targeting and damage events, including projectile shooters. Higher encounter ranks take priority, then engaged mobs within a rank, then distance. Per-viewer opt-in and scan budgets remain. Pure policy tests added; source-only and runtime verification pending. See the PX-01 audit and V2 player-experience workstream.

## 2026-11-17 — Companion marketplace navigation integration

Added a feature-gated Companions & Stable entry to Economy & Trading, routed to the existing owner-scoped catalogue and marketplace services. Category visibility and click-time availability use the actual Adventure companion feature readiness. Purchase history now distinguishes an unavailable marketplace journal from a valid empty history. Added CategoryMenuAvailability regression coverage. Marketplace prices remain unset/disabled until an approved balance is supplied; no prices or live settings were changed. Source-only; tests/build and Paper/Bedrock menu acceptance remain pending.

## 2026-11-17 — Test Mode catalogue command hardening

Tightened the fail-closed Test Mode command policy for the read-only setup catalogue. It now accepts only the documented category allow-list and, when supplied, a positive whole-number page. Unknown categories, zero/negative/non-numeric pages and excess arguments are rejected before dispatch. Added regression tests for all supported categories and malformed inputs. This does not change Test Mode activation readiness: all isolation-registry boundaries remain unverified and activation remains blocked. Source-only; build and runtime checks pending.


## 2026-11-17 — Test Mode storage symlink containment

Hardened `TestModeStoragePaths` beyond lexical traversal checks. Resolution now canonicalises the nearest existing filesystem ancestor (including symlinks) and rejects a TEST session root or nested path that resolves outside its selected scope. Missing descendant paths remain supported without creating directories, and symlinks that remain within the same TEST session remain valid. Added regression coverage for an escaping session-root link, an escaping nested link with a not-yet-created target, and an in-scope link. The check is explicitly resolution-time only; it does not claim to prevent a hostile filesystem race between path resolution and a later file open. Tests/build and filesystem portability checks have not been run.


The Test Mode isolation register now names `SCOPED_PLUGIN_STORAGE_PATHS_AND_SYMLINKS` as its own explicit boundary. It deliberately remains UNVERIFIED: the new helper hardens paths that call it, but the complete inventory of persistence adapters and their actual use of scoped resolution has not been proven. Test Mode activation remains blocked.


> **V2 player-experience continuation — combat/build verification (2026-11-17):** Traced the current character-stat bridge through `CharacterStatProvider`, `CharacterBuildGameplayEffects`, `CharacterBuildDamageModifier`, and the ordered `CombatService` pipeline. The existing PvE adapter applies bounded character damage/defence while excluding player-vs-player damage and named bosses; native health/mining effects and gathering-yield checks use the same canonical stat projection. Equipment mastery remains the existing per-item PDC system, with its own bounded weapon/projectile/armour effects; no parallel mastery system was introduced. Found and corrected a compile-blocking test import in `CharacterBuildCombatRulesTest`: the test called `assertTrue`/`assertFalse` while importing only `assertEquals`. Commit: `03c6d29ff468323f19c418e0587626ffc735ae2d`. Source-only verification; Gradle tests/build not run in this environment. Continue auditing combat-to-character stacking and equipment lifecycle before widening the gameplay effects.


> **Equipment mastery mitigation follow-through (2026-11-17):** Centralised the four-piece equipment mastery damage-reduction aggregation in `EquipmentMasteryCombatRules.totalArmourReduction` and wired `EquipmentMasteryService.onArmourMitigation` through it. The policy caps aggregate reduction to the configured finite non-negative maximum and fails closed to zero for non-finite inputs. Added regression coverage for cap, under-cap, negative and non-finite cases. Commits: `3cc6d593b8cdd75b0c9054f6fcf5842b05cc405b`, `92df7dac7b5da4b549ff275fa04d98890e2a1d63`, `33a2e89a5fbdb9607d9c627c39f3e1eb828d7658`. Source-only; tests/build still require the local Gradle run.



> **Ranged equipment mastery inventory persistence (2026-11-17):** Fixed a progression gap where a bow/crossbow projectile could hit an eligible target after the player switched weapons, but mastery XP was lost because the original item was only searched for in the main/off hand. The original per-item identity is now resolved across the player's storage inventory as well as both hands, and XP updates are written back to the exact slot found. Added a small pure lookup policy and regression tests for moved items, missing/invalid IDs and empty/malformed slots. No new mastery track or reward system was introduced. Source-only; Gradle tests/build and Paper runtime verification remain pending.


> **Equipment mastery configuration safety (2026-11-17):** A second combat audit found that the item-aware damage, projectile, armour, mining and durability wrappers used Math.max(0, configuredCap) before clamping. Java propagates NaN through Math.max, which could then propagate a non-finite modifier into an event if a configuration value was malformed. Added one shared finite/non-negative bound and applied it to all five item-aware effects plus the projectile-hit damage path. Aggregate armour mitigation now delegates to the same policy. Regression tests cover over-cap, under-cap, negative and non-finite inputs. Source-only; Gradle tests/build and Paper runtime verification remain pending.


> **Ranked mob equipment loot anti-farm (2026-11-17):** Closed a loot-farming gap in PX-05. The shared spawn reward policy already suppresses ordinary rewards for spawner, spawn-egg, dispenser-egg and trial-spawner mobs, but generated ranked mob gear still had its normal vanilla drop chance. MobProfileModule now persists a no-equipment-drops marker before applying a loadout for those origins; the gear remains equipped and functional, but generated pieces cannot drop. MobEquipmentRules now validates base drop chances and configured multipliers, failing closed for non-finite/invalid values. Added regression coverage for suppressed origins and bounded drop chances. Commits: 3d09108cd015441185729ff9a9ab908d69d2f856, fb6877802b857ed257be690d72a430f3dce92c72, 5cb200bd88a494f11c62a98cfee8568fe0646ef4. Source-only; Gradle and Paper runtime verification pending.


> **Ranked mob equipment loot budget (2026-11-17):** Balanced the six independent Bukkit equipment-slot drop rolls. The rank's documented per-mob chance is now divided across up to six generated slots, so a default 10% Boss budget yields about 1.67% per slot and less than 10% chance of any gear dropping when all slots are present. Updated the config explanation and added a combined-probability regression test. Commits: b999eb0b052595d71689658c1ec9aeaed6050fc6, c3b34f7c2ec8aeb9546e0930058de98a2f708250, e156c30061826ed8f4eefbff12e17d2450323bb7. Source-only; Paper loot behaviour remains to be verified.


> **Mob equipment reward-policy integration (2026-11-17):** Made the ranked equipment drop gate call the same shared MobSpawnRewardPolicy used by combat, skills, quests and professions, rather than duplicating spawn-reason strings. Added regression coverage proving SPAWNER, SPAWNER_EGG, DISPENSE_EGG and TRIAL_SPAWNER are suppressed while NATURAL and CHUNK_GEN remain eligible. Commits: e69811244903de095e4ead54622171cd26d9ce5c, 3dba12bc3453cd4c79744029a54e2fa8325569cb, d20f944fff7bdab578822a24ede5258e44cd3cf3. Source-only; Gradle and Paper runtime verification pending.

 
> **Complete spawn-origin equipment drop suppression (2026-11-17):** Followed the anti-farm path through mobs that do not receive a ranked loadout. Previously, the no-drop marker was only applied to newly generated ranked items; existing vanilla equipment on a spawner/egg/trial-spawner mob could retain its own drop chance, and common/hardened mobs returned before any drop chance was changed. The equipment pass now zeros all six equipment-slot drop chances for excluded spawn origins before checking whether a ranked loadout exists. Natural/chunk-generated equipment retains its existing vanilla drop chance. Added pure-rule regression tests for both behaviours. Source-only; Paper runtime validation remains pending.


> **PX-05 combat mastery transfer and mob-scaling eligibility (2026-11-17):** A deeper anti-farm audit found that combat mastery claims were stored as player-plus-item pairs. Passing the same physical item to another player therefore allowed it to claim mastery XP again from a mob it had already hit. Claims now follow the item's persistent UUID alone, so ownership transfers do not reset the one-item/one-target reward. Existing stored player:item claims are migrated when read, preserving prior claims without wiping entity metadata. UUID matching is canonicalised case-insensitively. Also excluded dead, spectator and creative players from nearby-player mob difficulty selection; only living survival/adventure players can influence progression and party scaling. Added regression coverage for transfer claims, legacy metadata migration, UUID case handling and eligible player modes. Source-only; Gradle tests/build and Paper runtime verification remain pending.


> **PX-05 equipment progression reward timing and mob scaling isolation (2026-11-17):** Equipment mastery for resource blocks is now awarded at MONITOR only after the block break remains successful, instead of at HIGHEST where a later handler could cancel the break after mastery XP had already been granted. The mining XP bonus remains at HIGHEST because it modifies the break event's XP drop. A shared pure eligibility rule and tests cover disabled mastery, creative/spectator modes and non-natural resources. Also separated player-progression and party-size mob scaling fallbacks: a missing profile/skill service no longer disables an otherwise available party-size adjustment, and a party-service failure no longer discards valid player progression scaling. Source-only; Gradle and Paper runtime verification remain pending.


> **PX-05 mastery completion hardening (2026-11-17):** Moved block-break mastery XP awards to MONITOR so a later cancellation at HIGHEST cannot grant progress for a block that never successfully broke. Kept the mining XP-drop adjustment at HIGHEST, where event mutation belongs. Added a shared block-reward eligibility rule with tests for disabled mastery, creative/spectator modes and non-natural resources. Isolated player-progression and party-size scaling fallbacks so one unavailable supporting service does not neutralise the other valid modifier. Finally bounded the public equipment mastery XP threshold helpers themselves (base, increment and maximum level), not only their config callers, with regression tests for negative and extreme inputs. Source-only; Gradle tests/build and Paper runtime verification remain pending.


> **V2 Community — settlement and nation authority audit (2026-11-18):** Tightened the town/nation boundary after reviewing invitation and election paths. Nation leadership is now considered valid only while the owner remains the mayor and a member of a town that is still linked to that nation. Nation details and pending nation invitations suppress stale-owner records; accepting a nation invitation rechecks the live owner, block relationship, capacity and duplicate town membership. Nation election votes now reject candidates whose town is no longer a valid member settlement, and final tally/fallback selection ignores stale or detached town records. This is source-only; no Gradle tests/build, CI, Paper runtime or live-server verification was performed. Diplomacy/alliances/wars are not implemented in the inspected faction/town services, so those remain future V2-19C scope rather than being represented as complete.


> **V2 Community — invitation and diplomacy consistency audit (2026-11-18):** Aligned faction and town invitation creation with the same current owner/mayor block relationship used by inbox visibility and acceptance, preventing invitations that could be sent but never accepted. Acceptance now rejects duplicate membership records. Town authority reads and invitation paths verify that the recorded mayor is still a town member; nation invitations require a valid target mayor, and nation election candidate lists omit invalid member-town records. The Community player chooser now filters faction/town invite targets using the canonical leader relationship. Diplomacy hardening: alliance proposals cannot overwrite an existing proposal or target a group with overlapping membership; stale/overlapping proposals are suppressed, alliance acceptance rechecks overlap, and peace actions require both groups to still exist. No dedicated CommunityDiplomacyService test class currently exists in the inspected test paths; no new tests, Gradle build, CI, Paper runtime or live-server verification was performed. Menu source review continues; no merge/deployment/release.


> **V2 Community — diplomacy menu and invalid nation-state follow-through (2026-11-18):** The settlement hub now hides nation membership/invitation actions when a town has a nation ID but its nation record cannot be validated; pending nation invitations are only returned to independent towns. This prevents a misleading “Create a Nation” or “Accept Nation Invite” action that the service would necessarily reject. The player chooser for faction/town invitations now applies the same leader-based block policy as the service. Source-only; no tests/build/CI/runtime verification.


> **V2 Community — canonical nation validity across diplomacy (2026-11-18):** Closed a remaining stale-state gap found during the menu-to-service audit. Diplomacy group discovery, leadership checks and member expansion now rely on a validated nation record whose owner remains the mayor/member of a linked town; detached or ownerless nation records no longer participate in alliances, wars, settlement membership expansion or treasury permissions. Nation town enumeration now filters invalid/detached town records and removes duplicate town IDs. Source-only; Gradle tests/build, CI, Paper runtime and live-server verification remain pending.


> **V2 Community — ambiguous membership and diplomacy group consistency (2026-11-18):** Hardened recovery from duplicate/stale membership records. Faction and town creation, invitations, pending-invite visibility and invite acceptance now check raw membership records across all groups, rather than relying only on the player lookup that intentionally returns no result when membership is ambiguous. This prevents a player with duplicate memberships from creating or joining another group while the corrupt state remains unresolved. Membership scans reuse one loaded YAML snapshot. Also made nation diplomacy membership, leadership, group discovery and player hostility checks depend on validated nation ownership and valid linked member towns. Source-only; no Gradle tests/build, CI, Paper runtime or live-server verification.


> **V2 Community — town authority and invitation chooser parity (2026-11-18):** The diplomacy service now rejects towns whose recorded mayor is no longer a member, and its member expansion uses only validated town records. The settlement menu also refuses the nation-creation action when a town retains an invalid nation reference. Finally, faction/town invitation player choosers now use the same raw-membership eligibility checks as their services, so ambiguous duplicate-membership records are not offered as valid invite targets. Source-only; no Gradle tests/build, CI, Paper runtime or live-server verification.


> **V2 Community — valid town and nation election boundaries (2026-11-18):** Extended the canonical validity checks to town diplomacy leadership: a town cannot be used as an active diplomacy group unless its recorded mayor remains a member, and invalid town membership lists are not expanded into diplomacy relationships. Nation town enumeration, mayor candidate lists and election timing/actions now also require a currently valid nation owner and linked member towns. This closes stale-record paths that could otherwise leave old leaders able to open diplomacy or write election votes after their settlement authority had become invalid. Source-only; Gradle tests/build, CI, Paper runtime and live-server verification remain pending.
