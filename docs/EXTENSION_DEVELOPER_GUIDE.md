# PlatinumBridge Extension Developer Guide

**Public API:** v1.1  
**Runtime target:** Java 25 / Paper 26.1.2  
**Status:** Initial API and example source implemented; build verification pending.

## 1. Supported integration route

Use only:
- `com.platinum.api.PlatinumApi`
- `com.platinum.api.event.*`
- Bukkit/Paper public APIs

Do not depend on `com.platinum.core.*`, `com.platinum.command.*`, implementation classes, persistence stores or mutable profile objects. Those are internal and may change without a public API compatibility promise.

Read [Public API v1](PLATINUMBRIDGE_PUBLIC_API_V1.md) for the supported methods and event timing.

## 2. Declare the dependency

Use `depend: [Platinum]` when the extension cannot function without PlatinumBridge. Use `softdepend: [Platinum]` when the extension can start without it and gracefully handle the API being absent.

Discover the service through Bukkit's ServicesManager. Do not use a static singleton or cast to the internal Platinum plugin class. Check `api.version().major()` before using the contract.

## 3. Threading and event rules

- Treat player, permission and progression reads as server-thread operations.
- `progression(...)` enforces the primary-thread requirement.
- The public domain events are synchronous Bukkit events.
- `PlatinumAbilityPreActivateEvent` is the only cancellable event in v1.1. Cancelling prevents the ability action.
- Ability permission, unlock and use requirements are checked again after pre-activation listeners run.
- Ability success, quest completion, challenge completion and boss defeat events are notifications after their documented action/encounter commit. They cannot cancel or reverse the completed result.
- Keep handlers fast. Do not perform blocking network, database or file I/O inside event callbacks. Schedule asynchronous work only after copying the minimal immutable data needed.

## 4. Permissions

Platinum capability IDs are stable identifiers, but current admin IDs intentionally map to the existing `platinum.admin` permission for compatibility. Do not assume separate fine-grained server grants exist yet. Unknown IDs fail closed.

Use your own extension permission nodes for extension-specific behaviour. Never grant a Platinum staff capability merely to access an ordinary player feature.

## 5. Configuration and restart policy

Platinum's typed schema exposes metadata for validated primitive settings. Until an owning module has a safe reload transaction, changed settings require a restart. `/platinum config preview` reports the difference; it does not apply changes.

## 6. Build the sample

See [the standalone example extension](../examples/platinumbridge-extension/README.md). It is intentionally separate from the main Gradle source set and is not bundled into the PlatinumBridge JAR.

## 7. Compatibility and support expectations

- API major version changes may break compatibility.
- Compatible additions may appear in minor versions.
- Keep the PlatinumBridge JAR compile-only; never shade its classes into an extension.
- Test against the exact Paper and PlatinumBridge versions deployed.
- Handle a missing API service, disabled modules and empty optionals without assuming startup succeeded.
- Report compatibility issues with the PlatinumBridge version, API version, Paper build and a minimal reproduction.

## 8. Data-only content packs

Optional content packs are loaded from:

`plugins/PlatinumBridge/content-packs/<namespace>/pack.yml`

Each pack directory name must exactly match its lowercase manifest `id`. Put its `.yml` or `.yaml` definitions in the manifest's one-segment `content-directory` (default: `content`).

Example `pack.yml`:

```yaml
schema-version: 1
id: example_pack
name: Example Pack
description: Optional platform-neutral content definitions
version: 1.0.0
content-directory: content
```

Each definition must use the pack namespace, for example `example_pack:storm_wolf`, and follow [the content definition schema](CONTENT_DEFINITION_SCHEMA.md).

Packs are loaded during startup before the canonical registry freezes. The loader is data-only: it does not execute scripts, load Java classes, grant permissions or hot-reload content. It rejects unsafe paths, symbolic links, invalid manifests, namespace mismatches, duplicate IDs and files outside its size/count limits. A rejected pack or definition is logged without blocking independent packs.

Content packs do not automatically create Java or Bedrock assets, register gameplay handlers or guarantee that every definition has a runtime renderer. Use the public API for supported integrations; do not reach into internal content classes from third-party extensions.
