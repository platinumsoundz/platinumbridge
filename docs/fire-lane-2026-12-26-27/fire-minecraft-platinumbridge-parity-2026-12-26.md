# Minecraft PlatinumBridge — 5 Sleeves Multiverse parity/branding detail
Date: 2026-12-26. Ashley: "Ok great, dont forget my minecraft plugin too" / "I essentially want them all to share the same the5sleeves-multiverse branding and gameplay".
Standing direction: same branding + equivalent gameplay every lane, native systems stay native. Spec/verification only, no publish, no paid, sequenced after current proofs.

## Verified state (read-only, 2026-12-26)
- Repo platinumsoundz/platinumbridge, head b057fac4 2026-12-17 "Overnight gap build + reference improvements, flag-off [skip ci]". [skip ci] = build NOT verified by CI on that commit. Records correct: build never verified.
- README: modular Minecraft Paper platform, Java 25 target (host compatibility unconfirmed), Gradle, one plugin JAR, Nether Star menu/GUI framework, master default, status in development / not ready, private repo.
- README status 2026-11-13: source sequence B1-B41 complete 41/41; source completion not release certification; builds/tests, disposable Paper, Java+Bedrock acceptance open. V2-01B reconciliation current task then.
- IMPORTANT CONFLICT: README says "The 5 Sleeves is on hold and excluded from the V2 universal roadmap" (deferred scope). Ashley's 2026-12-26 direction supersedes intent, but repo docs/roadmap still say excluded — doc reconciliation is step 0, Ashley/Cipher to confirm V2 scope change before code.
- Sleeve code exists despite exclusion: search 135 Sleeve matches; src/main/java/com/platinum/core/sleeve/SleeveIds.java (sleeve_02.. content ids), docs/SLEEVE_DEVELOPMENT_SANDBOX.md (test commands, /platinum sleeves status, survival works with Sleeve module disabled = flag-off pattern). So Sleeve is a disabled/sandbox module, not player-facing.
- Java first, Bedrock via Geyser/Floodgate route per README. Parked batch note: flip platinumbridge private stays parked (repo already private per README badge/search; do not act).

## Shared identity mapping (equivalent gameplay, Minecraft-native)
- Branding: The 5 Sleeves Multiverse name/logo/colours in plugin display, Nether Star menu title, MOTD/tablist/scoreboard, join message, resource pack if used (optional, never required to play). PlatinumBridge stays plugin/tech name; player-facing brand = 5 Sleeves Multiverse.
- Operative: player profile (name, element, level/XP, credits server-side) — reuse OperativeProfile fields, Java record mirror of save schema.
- Element pick: first-join GUI (Wind/Water/Earth/Fire), stored server-side, change only via Sensei/tower rule.
- 2-of-25 modules: catalogue JSON shared (modules.v<n>.json same file as other engines, Java parses bounded), loadout GUI 2 active slots, server validates every cast (cooldown, energy, range, line of sight), starter-8 first.
- Sleeve left forearm as Minecraft allows: no forearm attachment in vanilla; representation = offhand item (custom model data resource pack optional) + green particle/armour trim accent + actionbar 2 module icons + Sleeve OS = chest GUI (tablet style) opened by offhand use / Nether Star. Never claim forearm mesh vanilla cannot do. Bedrock/Geyser: GUI forms fallback, actionbar limits tested.
- Rebind loop: tower structure (schematic/worldgen placement), 3 rings (elytra/particle rings or checkpoint blocks), 3s channel at core (stand + hold, interrupt on damage/move), stabilise unlocks region/fast travel/local improvement, score/time like Rebind Rush.
- Training Yard + towers: Blueprint A scaled to Minecraft blocks (1 block=1m, settlements/towers coordinates from map.v<n>.json adapter, Minecraft north -Z matches JS/Roblox, no axis flip), Sensei NPC (villager/custom entity + dialogue GUI), Ajaye NPC cameo.
- HUD/naming: scoreboard sidebar (element, level, credits), actionbar (module cooldowns, prompt), bossbar for Rebind channel; same names/terms as other lanes (Operative, Sleeve OS, Rebind, Sensei).
- Catalogue/save reuse: modules.v<n>.json + map.v<n>.json + save envelope fields; server DB/file store, checksummed, quarantine tamper, credits never client-trusted, never convert to money.
- Server authority: Paper server validates all; anti-cheat = vanilla movement checks + plugin validation; permissions via LuckPerms-style nodes if present (verify in repo before assuming).

## Proof ladder
1. Doc reconciliation (V2 scope) Ashley/Cipher decision.
2. Build verify: gradlew build on disposable checkout, Java version pinned, exact hash + log. First time build proven.
3. Disposable Paper server boot, plugin enable flag-off then Sleeve flag-on, screenshot console + join.
4. Java client screenshots: element pick, Sleeve OS GUI, 2 modules cast, Training Yard, Rebind channel, scoreboard/actionbar.
5. Bedrock via Geyser screenshot pass (GUI fallback).
6. Ashley play verdict. Publish/server hosting separate exact approval, paid hosting never assumed.

## Blockers
V2 scope conflict decision; build never verified + [skip ci] head; Java 25 host compatibility; catalogue canon 25 (Session A); map coordinates/names; resource pack optional decision; Bedrock GUI limits; server hosting choice (local/tailnet first, no paid).
Sequenced after slot-1/Tier1/Studio proofs; Minecraft driver slot via Cipher, one driver per repo.
