# V2-03A — Canonical Cross-Domain Identity Contract

**Date:** 2026-11-12  
**Repository:** platinumsndz/PlatinumBridge  
**Branch:** work/batch-14-and-source-backlog-2026-11-12  
**Work package:** Phase 1 / V2-03 Shared Data, Identity and Migration / sub-batch A  
**Status:** Implemented in source; full CI verification pending

## Existing identity baseline

The source audit found several useful domain-specific identities, but they are not represented by one typed cross-domain key:

| Domain | Existing source of truth | Current shape |
|---|---|---|
| Player | `PlayerProfile.playerId` and profile filenames | UUID; one current profile/character per player |
| Content definition | `ContentId` and `ContentRegistry` | validated `namespace:value` |
| Item | `ItemIdentityService` | persistent item ID string plus optional canonical ContentId metadata |
| Content instance | `ContentInstance.instanceId` | UUID distinct from the definition ID |
| World | Bukkit namespaced world key in `WorldProfileContext` | lower-case world key |
| Client platform | `PlatformIdentityProvider` | optional Java/Bedrock client detection by player UUID; not a server/network identity |
| Server/network player | no complete first-party network identity service found | future work |

`PlayerProfileStore` uses profile schema version 6 and reads older schemas through its compatibility logic. This is not yet a shared migration framework.

## Implemented

Added `com.platinum.core.identity.IdentityKey`, a typed, stable representation for:

- `player:<uuid>`
- `content:<namespace:value>`
- `item:<item-id>`
- `content-instance:<uuid>`
- `world:<world-key>`
- `server:<server-id>`
- `network-player:<server-id>/<uuid>`

The key includes a domain kind, so two different domains cannot be confused simply because their textual values match. It validates and canonicalises each value and supports stable parsing/serialization.

Additive adapters were added to:

- `PlayerProfile.identityKey()`
- `ContentInstance.identityKey()`
- `ItemIdentityService.identityKey(item)`
- `ItemIdentityService.contentIdentityKey(item)`
- `WorldProfileContext.playerIdentityKey()` and `worldIdentityKey()`

## Compatibility boundary

- Existing UUID profile filenames and YAML fields are unchanged.
- Existing item PDC keys and item ID strings are unchanged.
- Existing ContentId values and legacy content mappings are unchanged.
- Existing world-profile assignment keys are unchanged.
- No network/proxy identity provider is claimed to exist. Server/network key kinds are a stable contract for later adapters, not proof of cross-server functionality.
- There is no separate character ID today: the current player profile is the player's one character/progression record. Multiple characters per account would need an explicit future migration and product decision.

## Tests and acceptance

- [x] Typed identity kinds and stable serialization.
- [x] Parse/round-trip tests for player, content, item, world and network-player keys.
- [x] Distinct content definition and content instance identities.
- [x] Validation of malformed UUIDs, IDs, kinds and world values.
- [x] Limited local JDK 21 smoke compile/run for player/content/item/network-player identities.
- [ ] Full Java 25 / Paper 26.1.2 CI compile, JUnit and JAR verification.
- [ ] Integrate typed keys into audit/reward transaction metadata where appropriate.
- [ ] Define a versioned network/server identity provider before enabling cross-server persistence.
- [ ] Define central schema migration/backup/recovery contracts in V2-03B.

## Safety

This change is additive. It does not rewrite stored identities or migrate player data. No live server, world, economy, MineKeep, merge or deployment changes were made.
