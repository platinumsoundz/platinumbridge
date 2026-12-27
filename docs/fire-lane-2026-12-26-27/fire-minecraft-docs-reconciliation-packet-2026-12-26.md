# PlatinumBridge docs reconciliation — local checkpoint packet
Date: 2026-12-26. Ashley: "Minecraft joins Multiverse, update docs".
Status: local packet only. Own branch + draft PR through Cipher when driver/hold clears; no merge/publish without Ashley exact approval. Base head b057fac4 (2026-12-17).
Branch planned: fire/minecraft-multiverse-docs-2026-12-26

## Exact doc changes (apply verbatim intent, preserve unrelated content)
1. README.md header/tagline: "A modular Minecraft Paper platform for Platinum Survival" -> "The 5 Sleeves Multiverse on Minecraft — a modular Paper platform (PlatinumBridge)". Player-facing brand first, tech name retained.
2. README project-at-a-glance: Deferred scope row "The 5 Sleeves is on hold and excluded from the V2 universal roadmap" -> "The 5 Sleeves Multiverse is in scope (Ashley decision 2026-12-26): same branding/equivalent gameplay as Unity/three.js/Roblox/Unreal/UEFN, native Minecraft systems stay native". First target row: Platinum Survival -> "The 5 Sleeves Multiverse (Platinum Survival world)".
3. README V2 direction paragraph: remove "The 5 Sleeves is on hold and excluded from this universal scope." Replace with scope note + link to parity packet summary (Operative, element, 2-of-25, Sleeve offhand+actionbar+Sleeve OS GUI, Rebind, Training Yard/towers).
4. docs/PLATINUMBRIDGE_V2_UNIVERSAL_PLATFORM_PLAN.md, V2_FEATURE_REGISTER, V2_PHASES_AND_BATCHES, V2_MINECRAFT_LOOP_REGISTER, V1_CLOSEOUT_AND_V2_HANDOVER, ACTIVE_WORK, RELEASE_READINESS: search "5 Sleeves" / "on hold" / "excluded" / "deferred"; each exclusion line replaced with in-scope note dated 2026-12-26, or marked superseded with pointer. No feature rows claimed complete by this change.
5. docs/SLEEVE_DEVELOPMENT_SANDBOX.md: header note — sandbox is now the Multiverse Sleeve module path, flag-off until proof ladder passes, player-facing name The 5 Sleeves Multiverse.
6. Add docs/MULTIVERSE_PARITY.md: branding rules, shared schemas (modules/map/save JSON), HUD naming, proof ladder (build -> Paper boot flag-off/on -> Java screenshots -> Bedrock/Geyser -> Ashley verdict), credits never convert, server authority.
7. AGENTS.md: add standing order "port and rewrite, best of everything, single owner, native stays native" + merge/publish Ashley exact approval, if not already present (verify first, do not duplicate).

## Verification before PR
- grep -ri "excluded\|on hold" docs README: zero Sleeves exclusions remain (other holds untouched).
- No code changes in this packet; build state unchanged and stated honestly in PR body.
- PR body: base b057fac4, doc-only, scope decision quote, next proof step = first Gradle build verify.
