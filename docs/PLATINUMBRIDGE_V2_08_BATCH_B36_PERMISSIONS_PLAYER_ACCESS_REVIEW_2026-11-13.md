# PlatinumBridge V2-08 B36 — permissions and player-experience access review (2026-11-13)

Working branch: `work/batch-14-and-source-backlog-2026-11-12`

## Purpose

Review the player-facing menu, disabled-feature feedback and staff permission boundaries. This is a source inspection, not a runtime security certification. No permission grant is widened by this batch.

## Permission model found in source

The central `CapabilityService` is an allowlist. Capability IDs are normalised, duplicate registrations are rejected, and unknown or invalid capability IDs fail closed.

Current standard mappings include:

| Capability | Bukkit permission | Intended access |
|---|---|---|
| `admin.panel` and admin capabilities | `platinum.admin` | Server administration |
| `developer.tools`, `developer.settings`, `developer.diagnostics` | `platinum.developer` | Developer tools and diagnostics |
| Moderation reports | `platinum.moderator.reports` | Review and resolve reports |
| Moderation warn/mute/kick/tempban | Matching `platinum.moderator.*` nodes | Specific moderation actions |
| World Atlas | `platinum.explorer.atlas` | Personal Atlas and waypoint access |
| VIP Ender Chest | `platinum.vip` | VIP convenience only |

The plugin descriptor defaults admin and developer permissions to operators, moderation permissions to false, VIP to false, and the personal Atlas permission to true. The moderator role expands only to the five listed moderation nodes; it does not grant admin or developer access.

The public player menu is intentionally not staff-gated. `/platinum`, the menu item and the player-facing menu are available to ordinary players. The command routes `admin` and staff fallback panels through the admin capability check. Developer diagnostics/tools have their own checks, and the developer category is only shown to a player with developer or admin capability.

## Player-facing behaviour confirmed

- `PlatinumMenu.openPlayerMenu` is documented as available to every player.
- A menu-opening runtime or linkage failure is logged/recorded for staff diagnostics and produces a plain player-facing error message.
- Main and category menus use grey glass panes to indicate disabled/unavailable destinations; the category header explicitly explains that grey entries are unavailable on the server.
- Economy/shop/marketplace/forge destinations and player trading have click-time availability checks and return a player-readable unavailable message.
- The spawn return action checks both module availability and the spawn-village config switch before attempting the teleport.
- VIP Ender Chest access is checked again when opened; a grey icon is not the only access control.
- Developer diagnostics and test-item actions have separate capability checks. Hiding the developer category is not treated as the security boundary.

## Consistency gap found — disabled category entries

Some category pages render a grey disabled icon based on module state, but their category click handler still routes the slot to its destination without repeating the same module check at that boundary.

The affected category routing includes:
- Player & Profile: Character Build, Sleeve Collection and Survival & Health.
- Skills & Progression: Skills, Platinum Progress and Leaderboards.
- World & Adventure: Adventure, Quest Board, My Property and Movement.

Some destination methods contain their own availability or permission checks, while others begin by accessing their module/service. The behaviour is therefore not uniform. The evidence supports a **disabled-state feedback and defensive-routing gap**, not a demonstrated privilege escalation. No claim is made that a grey item grants staff access or bypasses the destination's internal controls.

Recommended correction before release:
1. Represent each category entry's enabled state explicitly, rather than relying only on its icon material.
2. Recheck that state in the click handler immediately before opening or invoking the destination.
3. For a disabled entry, keep the player on the category page and show a concise reason (disabled by server, unavailable service, or permission required).
4. Retain destination-level permission and module checks as defence in depth.
5. Add focused tests for enabled/disabled click routing and staff/player permission separation. These tests must be authored but not run until the owner's consolidated verification window.

## Player-facing wording recommendations

- Say **unavailable** when a required service/module is not running.
- Say **disabled by the server** when the feature's configuration switch is off.
- Say **requires a permission** only when the feature is permission-restricted; do not imply that an ordinary player did something wrong.
- Do not label every grey entry as a permission problem; many are simply disabled or not configured.
- Avoid promising that a feature is ready because its menu category exists.

## Scope and safety boundary

This batch is a source-level review and documentation checkpoint. No Java source, permission defaults, permission nodes, plugin descriptor, configuration, player data or live server was changed. No permission was granted or broadened.

No Gradle/build/test/CI/Paper runtime/Java or Bedrock client tests were run. No merge, release, deployment or live-server action was performed.

## B36 outcome

- Confirmed the public player-menu boundary and the separate admin, developer, moderator and VIP permission nodes.
- Confirmed fail-closed handling for unknown capabilities and the relevant click-time checks already present.
- Recorded the grey-disabled-entry routing inconsistency and a concrete safe correction plan.
- Kept the finding correctly scoped as a player-experience/defensive-routing issue, not an unsupported security-bypass claim.

## Next

B37 — final release-readiness review: consolidate remaining source, documentation and verification blockers; keep the protected setup apply command disabled until B29's transaction executor requirements are actually met.
