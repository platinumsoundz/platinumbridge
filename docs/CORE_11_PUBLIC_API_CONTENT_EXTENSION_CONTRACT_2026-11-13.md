# CORE-11 — Public API, Content Extension and Compatibility Contract

**Date:** 2026-11-13  
**Branch:** `feature/standalone-core`  
**Status:** Source contract reviewed and hardened; third-party integration acceptance pending.

## Public API v1

- `com.platinum.api.PlatinumApi` exposes semantic API version `1.1`, separate from the plugin implementation version.
- Platinum registers `DefaultPlatinumApi` through Bukkit `ServicesManager` after module startup and unregisters it during plugin shutdown.
- The surface is read-only: module/feature status, named capability checks and progression snapshots.
- Mutable profile objects, internal services and persistence stores are not exposed.
- Progression lookup is server-thread-only, does not trigger profile I/O and returns empty for unloaded or inaccessible profiles. A requester may inspect their own progression; another player's progression requires the named admin capability.
- Feature/module absence is a normal optional state; integrations must handle missing IDs and empty results.
- Compatibility policy is now documented on the interface: breaking contract changes require a major version increase; additive backward-compatible changes increase the minor version.

## Public Bukkit events

The following public events are present and wired into their owning flows:

- `PlatinumAbilityPreActivateEvent`: synchronous and cancellable; fired after Platinum's built-in ability checks and immediately before action execution.
- `PlatinumAbilityActivatedEvent`: synchronous notification after a successful ability action.
- `PlatinumQuestCompletedEvent`: synchronous notification after the quest reward transaction commits.
- `PlatinumChallengeCompletedEvent`: synchronous notification after the daily/weekly challenge reward commits.
- `PlatinumBossDefeatedEvent`: synchronous notification after the Encounter Director commits a boss defeat, with immutable entity/world identity and contribution snapshot.

These events expose Bukkit `Player` references and immutable scalar identifiers/metadata. Consumers must respect Bukkit's main-thread event model and must not block the server thread.

## Legacy reward hook

`RewardProvider` remains as a legacy callback interface for existing reward integrations. Its context is a mutable `Map<String,Object>` by signature and it can perform side effects; it is not equivalent to the read-only `PlatinumApi`. Its documentation now directs new integrations to the versioned API for discovery/capability checks and asks providers to override `providerId()` with a stable identifier. Do not change this legacy method signature without an explicit compatibility migration.

## Canonical content contract

- `ContentId` uses stable `namespace:value` identities.
- `ContentDefinition` is platform-neutral and immutable, with a bounded supported schema range (currently 1–2), typed kind, Java/Bedrock asset references, tags, finite numeric attributes and namespaced extension references.
- `ContentDefinitionLoader` reads local YAML definitions independently; one invalid file does not block later valid files.
- External definition loading now rejects symlinked/non-regular files, unsafe directory ancestry and files over 1 MiB; it processes at most 5,000 YAML files in one load.
- `ContentRegistry` rejects duplicate IDs, returns a stable sorted snapshot and freezes after built-in plus local content loading. Late mutation is rejected.
- `LegacyContentIdentityRegistry` preserves existing item/content identifiers through explicit bidirectional mappings; it does not rewrite old IDs.

## Extension and compatibility boundaries

- Third-party integrations should discover the API through Bukkit ServicesManager and check the API major version before depending on new behavior.
- Content YAML is the supported current extension route. Arbitrary runtime code registration after startup is not supported by the frozen registry.
- The public API source currently ships inside the PlatinumBridge plugin artifact; a separate published API-only Maven artifact is not yet established.
- Java/Bedrock asset references are metadata contracts only; they do not prove that a resource pack, Geyser mapping or Bedrock client rendering is installed or compatible.
- No third-party plugin compatibility is implied by plugin inventory detection.

## CORE-11 exit status

**API v1.1, public events, legacy reward boundary and canonical content contract are documented and source-reviewed.** Added bounded/safe content loading, schema limits and a frozen registry with authored tests. API/content tests were not run; third-party plugin, resource-pack and Java/Bedrock compatibility acceptance remains pending. No tests/builds were run.
