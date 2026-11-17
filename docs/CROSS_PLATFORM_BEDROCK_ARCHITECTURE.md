# PlatinumBridge Cross-Platform Content Architecture

**Status:** Architecture baseline approved for development; implementation and live compatibility are not yet verified.
**Primary test client:** Minecraft Bedrock Edition on Samsung Galaxy S23+, joining the user's MineKeep server.
**Server topology:** MineKeep-managed Java server with Geyser/Floodgate cross-play at the network proxy, according to MineKeep's public documentation.
**Current configured PlatinumBridge build target:** Paper API `26.1.2.build.74` / Java 25 (from `build.gradle`; this is not confirmation of the live MineKeep version).

## 1. Compatibility decision

PlatinumBridge will use one server-authoritative gameplay model and separate presentation/delivery adapters for Java and Bedrock.

This is a supported architecture for ordinary plugin gameplay and Geyser cross-play. It is not a promise of perfect feature parity. Every advanced feature must declare its Java and Bedrock support level and be tested on the actual MineKeep route.

The project must not add a hard dependency on Floodgate or Geyser classes to the core plugin until the actual MineKeep integration boundary is confirmed. MineKeep currently documents Geyser and Floodgate as services running at its top-level proxy. A backend Paper plugin may not be able to access proxy folders, install Geyser extensions, or alter proxy mappings.

## 2. MineKeep-specific constraints

MineKeep's public website states:
- Java and Bedrock cross-play is enabled at the proxy using Geyser and Floodgate.
- Paper and Spigot plugin servers are supported.
- Java and Bedrock have distinct server address formats.
- Server files and plugins are managed through the MineKeep dashboard.

MineKeep documentation also states:
- Server resource-pack URLs are subject to a host whitelist. The published list includes `*.minekeep.dev`, `github.com`, `raw.githubusercontent.com`, and several pack hosts. A pack URL must be a direct download URL.
- MineKeep supports exposing selected HTTP ports for self-hosted services.
- Its public plugin-install guide documents uploading plugins to the backend server's `plugins` folder.

**Important unresolved host question:** MineKeep documents Geyser/Floodgate as top-level proxy services, but its public documentation does not establish that ordinary server owners can write to the proxy's Geyser `packs` or `custom_mappings` folders, install proxy extensions, or configure proxy-level pack delivery. Do not assume backend SFTP access grants proxy access.

Until that is confirmed, PlatinumBridge will:
1. Generate and validate Bedrock pack and mapping artifacts independently of deployment.
2. Keep Java pack delivery independent.
3. Expose a provider-neutral pack publication interface.
4. Support a MineKeep-managed-proxy deployment adapter only when the host exposes a supported configuration path.
5. Never attempt to edit proxy files or live server settings automatically.

## 3. Canonical content model

Every custom asset has a stable PlatinumBridge identifier, for example:
- `platinum:platinum_sword`
- `platinum:grappling_hook`
- `platinum:forest_stag`
- `platinum:platinum_motorcycle`

The canonical definition owns gameplay data:
- stable ID and schema version
- display/localisation keys
- item/entity/vehicle category
- stats, rarity, abilities and requirements
- interaction and lifecycle rules
- permissions and ownership rules
- asset references and platform capability declarations

Gameplay state, damage, cooldowns, inventory identity, progression, vehicle state and rewards remain authoritative on the Java server. Client packs are presentation assets, not trusted gameplay logic.

## 4. Platform output pipeline

A single source definition can produce separate outputs:

### Java output
- Paper item identity using PersistentDataContainer
- Java resource-pack assets and model definitions
- Java-side entity/vehicle representation
- Java resource-pack delivery configuration where the host supports it

### Bedrock output
- Bedrock resource-pack manifest, textures, models, attachables and supported UI/sound assets
- Geyser custom item/block mappings where supported
- A versioned `.mcpack` or supported archive
- Proxy-side publication instructions or an approved host integration

Geyser does not automatically convert Java resource packs or generate all custom mappings. Bedrock assets and mappings must be generated/maintained as a distinct output. Custom item mappings require Geyser custom content to be enabled and a matching Bedrock pack.

## 5. Runtime adapter boundaries

Keep platform-specific dependencies isolated behind interfaces:
- `ClientPlatformResolver`: JAVA, BEDROCK, UNKNOWN
- `CrossPlatformPlayerAdapter`: safe platform-specific player capabilities
- `ContentDefinitionRegistry`: canonical content IDs and definitions
- `JavaAssetPublisher`: Java pack build/publication
- `BedrockAssetPublisher`: Bedrock pack build/publication
- `GeyserMappingExporter`: version-aware mapping generation
- `PackDeliveryProvider`: host-specific pack distribution
- `EntityPresentationAdapter`: Java/Bedrock entity representation
- `VehiclePresentationAdapter`: platform presentation and interaction adaptation

Core modules must not import Geyser implementation classes. A future optional Geyser integration module/extension can use the Geyser API if the proxy integration is available. Unknown platform must degrade safely to vanilla-compatible behaviour.

## 6. Compatibility and version policy

Before enabling custom content on MineKeep, record:
- live Paper/Purpur version and Minecraft Java protocol version
- live Bedrock client version on the S23+
- Geyser build/version and deployment location
- Floodgate availability and username/authentication behaviour
- whether MineKeep exposes proxy-level custom mappings, packs or extension installation
- whether Bedrock custom content is enabled
- Java resource-pack URL and Bedrock pack-delivery route

The current Gradle build targets Paper API `26.1.2.build.74` / Java 25. This is the repository's configured compile target, not proof of the live MineKeep runtime. Geyser's newer item-model mapping path is for Java 1.21.4+; legacy CustomModelData mappings remain relevant for earlier Java versions. Do not use the 1.21.4+ item-model path unless the actual backend and Geyser versions support it.

All version-specific pack and mapping output must declare its target version. A server or client update must not silently reuse incompatible generated artifacts.

## 7. Feature support expectations

| Feature | Java | Bedrock via Geyser | Policy |
|---|---|---|---|
| Server-side stats, XP, cooldowns, rewards | Yes | Yes | Same authoritative logic |
| Custom item gameplay | Yes | Yes, with mapping constraints | Prototype and test |
| Custom item textures/models | Java pack | Bedrock pack + Geyser mapping | Separate assets |
| Custom blocks | Yes, depending on implementation | Possible, more version-sensitive | Isolate and test |
| NPCs/creatures | Server entity or display strategy | Custom entity support varies | No unconditional parity promise |
| Vehicles | Server-controlled mechanics possible | Presentation/input differences | Prototype before committing to full support |
| Item/creature animation | Pack/entity dependent | Pack/entity dependent | Declare capability per asset |
| Player-specific combat animation | Client-limited | Client-limited and translated | Do not promise arbitrary animations |

Geyser's custom entity API is experimental and must remain behind a dedicated adapter. Prefer stable server-side mechanics and conservative entity representations until a Bedrock prototype proves a chosen approach.

## 8. S23+ Bedrock acceptance tests

The first cross-platform test should be deliberately small and repeatable:

1. Join MineKeep from the S23+ Bedrock client using the normal Bedrock address and port.
2. Confirm the player is recognised as Bedrock without relying on guessed username prefixes.
3. Verify baseline movement, inventory, chat, commands, permissions and reconnect behaviour.
4. Deliver a minimal test Bedrock pack through the confirmed MineKeep/Geyser route.
5. Confirm the client receives, downloads and loads the pack; record any prompt/acceptance behaviour.
6. Give the test player one mapped custom item and verify inventory icon, held model, dropped item, pickup, death/drop, restart and reconnect.
7. Verify the same item's server-side identity and gameplay on Java and Bedrock.
8. Record screenshots, server logs, client version, pack hash and mapping version.

No live test should be attempted until the pack route is known and the user explicitly approves the server-side change. A decline/download failure must never corrupt gameplay; use a safe vanilla fallback where practical.

## 9. Implemented foundation (not yet build-verified)

The current development branch now contains:
- `ClientPlatform` and provider-neutral `PlatformIdentityProvider` / `ClientPlatformService`; no Geyser/Floodgate dependency is required by core, and unresolved players safely report `UNKNOWN`.
- `ContentId`, `ContentKind`, `ContentDefinition` and `ContentRegistry` for stable namespaced content identities.
- `PackVersion` for explicit three-part pack versions.
- `BedrockPackManifest` for Bedrock resource-pack manifest generation with caller-supplied UUIDs and minimum engine version.
- `BedrockPackManifestWriter` for UTF-8 manifest output using temporary-file replacement.
- `JavaPackMetadata` and `JavaPackMetadataWriter` for Java `pack.mcmeta` generation and safe file output using a caller-supplied pack format.
- Initial JUnit tests for ID validation, registry duplicate handling, optional platform detection, pack versioning, metadata escaping and Java/Bedrock metadata writing.

The latest observed GitHub Actions run associated with this branch was an hourly build/roadmap workflow failure. GitHub returned no step summaries and its log artifact returned `BlobNotFound`, so the failure cannot currently be attributed to compilation, tests or the workflow itself. No successful Gradle build has been confirmed.

The manifest and metadata generators only create metadata files. They do not yet generate textures, models, sounds, item mappings, ZIP/`.mcpack` archives, upload assets or configure MineKeep. Those are subsequent steps. The minimum Bedrock engine version and Java pack format must come from the verified target versions; current test values are examples, not a declaration of the live server/client versions.

## 10. Development sequence

1. **Foundation:** canonical IDs, content schema, platform-neutral capability model and pack manifest/version model.
2. **Build pipeline:** generate Java and Bedrock pack skeletons from the same source asset registry; validate manifests and mapping JSON.
3. **Runtime detection:** optional platform detection adapter with no hard Geyser dependency in core.
4. **First vertical slice:** Platinum Sword or Grappling Hook with server-authoritative behaviour and separate Java/Bedrock visuals.
5. **S23+ test:** verify pack delivery, mapping and gameplay parity through MineKeep.
6. **Expand content:** custom items, then blocks, entities, animations and vehicles, each with a working cross-platform test.

## 11. Safety and approval boundaries

- Preserve the existing PlatinumBridge plugin and legacy mechanics while new systems are introduced.
- Do not modify MineKeep live files, proxy configuration, installed plugins, resource-pack settings or worlds during development.
- Do not assume the user's backend SFTP connection grants proxy-level Geyser access.
- Do not merge or deploy a branch without explicit user approval.
- Build and CI failures must be reported honestly; a committed source file is not proof of compilation or runtime compatibility.

## References

- MineKeep: https://minekeep.net/
- MineKeep plugin installation: https://docs.minekeep.net/server-administration/adding-plugins
- MineKeep resource-pack host whitelist: https://docs.minekeep.net/player-protection/resource-pack-whitelist
- MineKeep HTTP ports: https://docs.minekeep.net/opening-http-ports
- Geyser FAQ: https://geysermc.org/wiki/geyser/faq/
- Geyser custom items: https://geysermc.org/wiki/geyser/custom-items/
- Geyser custom content: https://geysermc.org/crp/wiki/geyser/custom-content/
- Geyser resource packs: https://geysermc.org/wiki/geyser/packs/
- Microsoft Bedrock resource-pack guide: https://learn.microsoft.com/minecraft/creator/documents/resourcepack
- Microsoft Bedrock pack manifest reference: https://learn.microsoft.com/minecraft/creator/reference/content/addonsreference/packmanifest


## 10. First-party content catalog and legacy identity bridge

The first vertical slice uses two items confirmed in the existing source code:
- Platinum Sword: existing server identity `weapon.platinum_sword`
- Grappling Hook: existing server identity `utility.grappling_hook`

The cross-platform catalog assigns stable namespaced identities:
- `platinum:platinum_sword`
- `platinum:grappling_hook`

These are additional canonical identities, not replacements for the existing item IDs. `LegacyContentIdentityRegistry` resolves the old IDs to canonical IDs and can resolve a canonical ID back to its original legacy ID. Existing `ItemIdentityService` values and item factory constants remain unchanged.

The built-in catalog currently registers these two item definitions with schema version 1 and no asset references. This is intentional: metadata registration does not imply that Java/Bedrock textures, models, or mappings exist yet. The next asset milestone must attach verified platform outputs without changing the legacy identity values.

A packaging utility, `ResourcePackArchiveBuilder`, now creates ZIP-based Java and Bedrock pack archives from prepared directories. It checks for the required root descriptor (`pack.mcmeta` or `manifest.json`), rejects symbolic links and unsupported filesystem entries, prevents writing the archive inside its own source tree, sorts entries, and writes through a temporary file before replacement. It performs no upload or server publication. Automated tests cover both archive types and the validation boundaries.



## 12. The Five Sleeves framework

The development brief establishes a full five-Sleeve system with both passive equipped effects and activated abilities. The implementation deliberately separates canonical IDs from canon-authored content:

- Reserved technical IDs: `the5sleeves:sleeve_01` through `the5sleeves:sleeve_05`.
- These IDs reserve exactly five slots in the content registry. They are not canon names and do not imply an order, element, power, colour, history, or tribe.
- `SleeveDefinition` accepts a canon-approved display name/description, passive modifier data, and a list of active ability IDs.
- `SleeveRegistry` only registers one of the five reserved IDs and rejects duplicates. Startup registers five inert `Uncatalogued Sleeve 01–05` placeholders with no passive or active powers; an explicit replacement operation allows future canon-approved definitions.
- `SleeveLoadoutService` enforces ownership, one equipped Sleeve at a time, passive modifier lookup, and activation gating through the existing shared `AbilityService`.
- `SleeveItemFactory` creates identifiable prototype inventory items using a neutral paper placeholder and persistent canonical IDs. Right-clicking a registered prototype uses the `SleeveItemListener` to grant and equip it in the player's profile; the prototype item is consumed.
- Player profile schema version 2 stores Sleeve ownership and the equipped Sleeve. Existing schema 0/1 profiles remain readable; invalid or non-canonical Sleeve IDs are ignored with a warning.
- The Sleeve module is registered in the plugin bootstrap alongside the existing modules.

The one-equipped-Sleeve rule is the initial equipment-slot model. Players can own multiple/all five and switch the equipped one. This can later be expanded if the original game design calls for multiple simultaneous slots.

**Not yet implemented:** final Sleeve textures/models, a staff command or reward/drop path to issue prototype items, a dedicated loadout GUI, actual Bukkit attribute application, canon-approved active ability definitions and their input trigger, animation/visual effects, pack assets and Geyser mappings. The five startup placeholders are inert and deliberately grant no gameplay effects. The framework provides data and service boundaries for these features, but it does not grant invented powers. Canonical names and mechanics must be supplied from the user's established *The 5 Sleeves* material before content definitions are activated.


## 13. Production survival and Five Sleeves development separation

PlatinumBridge's primary release target is the user's survival servers. The Five Sleeves adaptation is a separate developer-testing direction inside the same plugin codebase; it is not part of the normal survival player experience.

- The sleeves module is disabled by default through core.modules.sleeves.enabled: false.
- Enabling the module is an explicit development-server configuration choice.
- Sleeve prototype interaction additionally requires the platinum.developer permission.
- Prototype items are not issued to ordinary players and no survival progression, rewards, economy or drop tables are changed by the Sleeve sandbox.
- The shared content registry, profile foundation, ability engine and platform adapters may be reused where useful, but production features must not depend on the Sleeve module being enabled.
- Release checks must verify the default configuration keeps the Sleeve module disabled.
- Future developer commands, GUI controls and test rewards must enforce the same developer-only boundary.

The delivery priority is: (1) complete and stabilise the survival plugin, (2) finish its Java/Bedrock compatibility and packaging, and (3) continue the Five Sleeves sandbox in parallel only where it does not delay or destabilise the survival release.


## 14. First S23+ test decision — 2026-11-09

Paper is the selected first-test server platform. PlatinumBridge already targets the Paper API, and the immediate objective is to establish a stable, reproducible Paper build before testing optional Paper-derived alternatives. Purpur is a possible later compatibility target because it is Paper-derived, but it does not replace Geyser/Floodgate or Bedrock pack/mapping work. Do not change the MineKeep server software merely to begin the first test.

The primary client is Minecraft Bedrock on the Samsung Galaxy S23+. The first acceptance pass deliberately prioritises normal connection, touch controls, Nether Star navigation, player progression, survival systems, event HUD, mobs and shared world behaviour. Use vanilla-compatible item representations first. Custom Bedrock packs and Geyser custom mappings are a later, separately verified milestone.

The exact test sequence, mobile usability checks, version capture and safety gates are in [S23 Bedrock Test Plan](S23_BEDROCK_TEST_PLAN.md). Before installation, record the actual MineKeep backend software/version and Java runtime, Bedrock client version, Bedrock address/port and the MineKeep-managed Geyser/Floodgate versions. The configured Paper API/Java target must be reconciled with the host's actual runtime; never assume they match.

**Current source status:** platform resolver and pack metadata/archive utilities exist in source, with unit tests present. The core resolver intentionally returns `UNKNOWN` until an approved integration provider can reliably identify the client. The pack archive builder packages prepared assets only; it does not generate custom textures/models, install proxy mappings, publish packs or configure MineKeep. No S23+ runtime test has yet been recorded.
## 15. Bedrock-first Founding, Setup and Test Mode requirements (2026-11-16)

The Owner has confirmed that PlatinumBridge should be **primarily playable on Bedrock**, with MineKeep as the current hosting constraint. This applies to the founding/setup assistant, Control Catalogue, Test Mode, voting, Kingdom Hub and gameplay workflows—not just custom item rendering.

- Console and in-game setup must share one durable session. In-game setup and voting must be usable through Bedrock touch/controller controls.
- Prefer vanilla-compatible server-authoritative mechanics, short navigable menus, clear confirmation/back/close actions, and chat/command alternatives.
- Do not assume Java inventory menus are equivalent on Bedrock. Bedrock forms are optional/conditional: use them only if the MineKeep-managed Geyser/Floodgate route exposes a supported backend API path.
- Keep Geyser/Floodgate implementation classes out of core. Do not install duplicate backend Geyser/Floodgate jars or assume proxy filesystem/configuration access.
- Test Mode must isolate data server-side; UI visibility does not grant action permissions.
- Test the actual MineKeep Bedrock route and record device/client, backend Paper/Java and proxy bridge versions. The repository's configured Paper 26.1.2 / Java 25 target is not proof of the live runtime.
- Custom Bedrock packs, mappings, custom entities, forms and proxy-side publishing remain conditional on host support. If the host cannot expose the required capability, use a vanilla/chat fallback or defer the feature.

The detailed cross-system requirements and acceptance gates are in [Founding, Setup, Test Mode and Bedrock-First Plan](PLATINUMBRIDGE_V2_FOUNDING_SETUP_TEST_MODE_AND_BEDROCK_FIRST_PLAN_2026-11-16.md). No MineKeep configuration or proxy operation is authorised by this documentation.
