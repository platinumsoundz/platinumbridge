# CORE-06 — Permission and Capability Matrix

**Date:** 2026-11-13  
**Branch:** `feature/standalone-core`  
**Status:** Source cross-reference complete; live permission/provider acceptance pending.

## Central rule

All named Platinum capabilities are resolved through `CapabilityService`. Unknown or malformed capability IDs deny access. Duplicate capability registration is rejected. The service maps a stable capability ID to one Bukkit permission node; command and menu code does not invent a second role hierarchy.

The current standard catalogue contains 67 capability IDs. The plugin descriptor declares 47 permission nodes. All individual declared permission nodes are represented in the capability catalogue; `platinum.moderator` is the deliberate composite role whose five children each have their own capability.

## Player and staff command roots

| Command root | Access boundary |
|---|---|
| `/platinum` | General player root; individual subcommands gate staff operations at the action boundary. |
| `/menu` and `/platinum:menu` | Player menu entry; privileged categories/actions are hidden or rechecked by capability at click time. |
| `/population` | View/create/spawn routes use the dedicated Living Population capabilities; action execution revalidates the player and NPC context. |
| `/grave` and `/tombstones` | Owner/public access is enforced by the tombstone service; interrupted-claim review uses `admin.tombstones.review` mapped to `platinum.tombstone.admin`. |
| `/atlas` | Personal World Atlas route uses `explorer.atlas` mapped to `platinum.explorer.atlas`. |

The `/platinum` root includes staff subcommands for diagnostics, plugin inventory, economy, marketplace, shop, moderation, configuration, setup, rewards, progression and abilities. The reviewed handler checks the corresponding capability at the command action. Moderator actions accept either `admin.panel` or the exact moderator capability; ordinary moderator access does not imply admin or developer access.

## Permission families

- **Administrator:** `platinum.admin` maps to named admin capabilities for panel, health, modules, platform, rewards, economy, marketplace, shop, skills, progression, abilities, plugins and configuration.
- **Developer:** `platinum.developer` maps to developer tools, settings, diagnostics and spawn editing. It is not implicitly granted by VIP or moderator permissions.
- **Moderator:** `platinum.moderator` is a composite Bukkit role with exactly five children: report review, warn, mute, kick and temporary ban. Each child has a separate named capability.
- **Tombstone review:** dedicated `platinum.tombstone.admin`; not inherited from moderator or VIP.
- **VIP and Atlas:** dedicated `platinum.vip` and `platinum.explorer.atlas`.
- **Living Population:** seven base permissions plus 29 action-specific permission nodes, all explicitly mapped.

## Menu and action checks

- `PlatinumMenu` uses named capabilities for developer/admin/moderator/VIP/Atlas surfaces and checks privileged clicks again rather than trusting the displayed icon.
- `PlatinumCommand` routes privileged command actions through `requireCapability`, which records denied actions where the audit service is available.
- `PopulationInteractionMenu` translates only the registered `platinum.population.action.*` namespace to a named capability; unknown permission prefixes deny. It binds the menu to the opening player and NPC identity, then rechecks both before dispatch.
- `PopulationActionRegistry` is frozen before execution, bounds registered actions, checks allowed roles, owner requirements, protection flags and the supplied permission predicate. It never dispatches arbitrary console commands.
- Property claim rules deny build access when claim data is invalid. Furniture requires a claimed target and build permission; unattributed ignition is denied.

## Third-party and protection adapters

The current standalone bootstrap explicitly does not load or require third-party gameplay bridges. The legacy integration registry performs isolated read-only inspection; adapter failures are recorded without stopping unrelated adapters. Plugin inventory is informational only and does not disable, take over or trust another plugin.

No external protection adapter currently grants Platinum permissions. First-party property claim data remains the authority for the inspected claim rules. Missing/invalid claim state fails closed. If a future WorldGuard/claim-provider adapter is introduced, it must be optional, capability-scoped, read-only for inspection until separately approved, and fail closed when unavailable; it must not replace Platinum's actor permission checks.

## Source guardrails added

- Added a descriptor-to-capability coverage test that reads `plugin.yml` and requires every declared permission node (including each moderator child) to be represented by a named capability.
- Added an explicit 29-action coverage test for the built-in Living Population permission family.
- Existing tests already cover unknown capability denial, malformed IDs, duplicate IDs, dedicated domain nodes, VIP isolation, moderator isolation, tombstone review and NPC action mapping.

## CORE-06 exit status

**Source cross-reference and permission catalogue coverage complete.** No permission defaults or role inheritance were changed. Runtime checks with real Bukkit groups and third-party claim plugins remain unverified. No tests/builds were run.
