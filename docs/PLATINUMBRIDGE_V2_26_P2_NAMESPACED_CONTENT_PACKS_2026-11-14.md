# V2-26 P2 — Namespaced content pack loading

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** Source loader and registry integration complete; verification pending.

## Delivered

- Added a versioned `pack.yml` manifest contract with a safe namespace ID, display name, description, numeric semantic version, schema version and one-segment content directory.
- Added optional pack discovery under `plugins/PlatinumBridge/content-packs/<pack-id>/`.
- Each pack contains `pack.yml` and a `content/` folder of YAML content definitions.
- Content definitions must use the namespace declared by their pack manifest.
- Packs load into the existing canonical ContentRegistry before it freezes; built-in and existing flat `content/*.yml` definitions remain supported.
- Invalid packs and invalid individual definitions are isolated and logged; one bad pack/file does not block independent packs.
- Added bounds: 100 pack directories, 1,000 definitions per pack, 5,000 total pack definitions, 64 KiB manifests and 1 MiB definition files.
- Symbolic links, unsafe directories, unsupported manifest schemas, invalid versions, duplicate namespaces, duplicate content IDs and namespace mismatches are rejected.
- An absent optional pack directory is treated as an empty set and is not created by the loader.

## Example manifest

```yaml
schema-version: 1
id: my_pack
name: My Content Pack
description: Optional custom content
version: 1.0.0
content-directory: content
```

## Deliberate limits

- This is a data-only pack loader. It does not execute scripts, load Java classes, register arbitrary event handlers or grant code-level permissions.
- Content definitions remain platform-neutral metadata; asset generation, Java/Bedrock resource-pack delivery and live gameplay bindings are separate systems.
- Pack dependency resolution, signatures/trust policy, hot reload and an in-game pack manager remain open.
- Packs are loaded at module startup and the canonical registry is frozen afterward.

## Verification

Focused loader tests are authored but not run. No build, compilation, JUnit, CI, JAR, Paper runtime, Java/Bedrock client, MineKeep/live server, deployment, merge or release operation was performed.
