# V2-07B21 — Guided owner setup wizard

**Date:** 2026-11-13  
**Branch:** `feature/standalone-core`  
**Status:** Source implemented; verification pending.

## Purpose

Add a guided first-run server setup flow on top of the existing profile catalogue, spawn-mode primitives and protected owner transaction workflow. The wizard gathers the owner’s choices in a clear sequence, then produces the same read-only plan and preset preview used by the existing setup commands.

## Source delivered

- Added immutable `ServerSetupWizardSession` with ordered profile → spawn mode → respawn mode → preview steps.
- Sessions are keyed to the authenticated configured-owner UUID, held in memory only and expire after 15 minutes.
- Added owner-only commands:
  - `/platinum setup wizard start`
  - `/platinum setup wizard profile <profile>`
  - `/platinum setup wizard spawn <WORLD_SPAWN|CUSTOM|VILLAGE_HUB>`
  - `/platinum setup wizard respawn <WORLD_DEFAULT|SERVER_SPAWN>`
  - `/platinum setup wizard preview`
  - `/platinum setup wizard cancel`
- Preview uses the current allowlisted configuration snapshot, the existing spawn validator and the existing server preset recommendation view.
- The wizard does not save, approve, reload, apply, create worlds, place blocks, change module settings or alter player data.
- The owner must separately approve each effective setting through the existing individual approval workflow, review readiness and invoke the existing protected apply command.
- Added focused session tests for step order, owner binding, expiry, invalid timestamps and incomplete states. Tests were authored only and were not run.

## Safety and limitations

- Wizard drafts are intentionally not persisted; a restart clears an unfinished draft.
- The wizard currently configures only the already-supported spawn mode and respawn mode. It does not silently infer module enablement, world ownership, starter kits, tutorial content or hub placement.
- The existing transaction executor remains the only apply route; the wizard does not bypass its approval, backup, verification, rollback, journal or audit requirements.
- Runtime command, permission, persistence and Paper acceptance remain unverified under the source-only instruction.

## Exit

**V2-07B21 source slice complete.** The guided owner setup path now connects the existing profile and spawn previews to the individual approval/apply workflow without broadening the apply allowlist. Remaining V2-07 player-journey work includes tutorial/help routes, starter kits, information points, optional portal/server selectors and reversible NPC hub templates.
