# FND-04AV — Session-scope external content definitions — 2026-11-16

`ContentModule` previously loaded both `content/` and `content-packs/` directly from the plugin's LIVE data root. These are read-only definitions rather than player progression, but sharing them with a future Test Mode would let test-specific content definitions be mixed with the normal server catalogue.

The module now resolves both directories through the immutable `ModuleContext.storageScope()` using `TestModeStoragePaths`. LIVE retains the exact historical paths. TEST uses `test-<session-uuid>/content/` and `test-<session-uuid>/content-packs/`, so test definitions and packs cannot replace or be loaded from the LIVE directories. Built-in definitions remain registered in both scopes.

Added a focused path test verifying LIVE and TEST content directories remain distinct. It is authored but not run.

## Resource-pack delivery status

Source inspection found only manifest and ZIP archive builder utilities. They generate local files and explicitly do not publish them or configure a host delivery endpoint. No `Player.setResourcePack`, resource-pack status listener or equivalent client-delivery call was found in the inspected source. Therefore there is no current first-party client pack-delivery path to activate under Test Mode; actual Bedrock/Geyser delivery remains unsupported/unverified and must stay disabled until a host-compatible isolated delivery design exists.

The central `RESOURCE_PACKS_AND_CLIENT_DELIVERY` isolation boundary remains UNVERIFIED; absence of a current delivery call is not a claim that third-party plugins or host proxy configuration are isolated.

No content directory, resource pack, player/world data or live server was modified. Tests/build/runtime verification were not run.