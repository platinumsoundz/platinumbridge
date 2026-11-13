# Ecosystem alignment — PlatinumBridge

**Updated:** 2026-11-13  
**Purpose:** keep PlatinumBridge's product boundary and optional SmartHub relationship clear.

## Identity and ownership

PlatinumBridge is an independently owned Minecraft Paper plugin. Its product roadmap is the PlatinumBridge V2 Universal Modular Platform plan. It is not the same product or runtime as Platinum Studio, The Guild, Sanctuary or The 5 Sleeves.

## SmartHub relationship

PlatinumBridge may have an optional project-registry entry in SmartHub. Any future connection must preserve separate code, runtime, user identities, permissions and gameplay data. A SmartHub connector is not required for the plugin to run.

Do not add remote control, account linking, authentication, player-data synchronization or deployment actions until a concrete use case, least-privilege scopes and approval workflow are separately agreed.

## Product direction

- Paper server remains authoritative for Minecraft gameplay, inventories, player progression and world state.
- PlatinumBridge owns its approved native gameplay systems and uses optional adapters for specialist infrastructure.
- Existing third-party plugins may remain installed during a gradual, explicitly configured migration. Do not disable, replace or reconfigure a legacy plugin automatically.
- SmartHub is optional development/operations coordination, not a gameplay dependency.

## Operating rules

- Keep PlatinumBridge source and runtime independent.
- Normal player features should be reachable through the Nether Star interface; commands are optional shortcuts.
- Staff/owner actions remain capability-gated.
- Keep server, player and world data private.
- Distinguish source implementation, automated verification, Paper runtime verification, player acceptance and live deployment.
- No production server, provider, DNS, payment, account or permission changes without explicit approval.

## Source of truth

Use the V2 Universal Platform Plan, V2 Feature Register, V2 Phases and Batches, Active Work and Release Readiness for current scope and implementation status. This document records ecosystem boundaries only.
