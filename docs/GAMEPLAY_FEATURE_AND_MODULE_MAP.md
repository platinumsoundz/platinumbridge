# PlatinumBridge Existing Gameplay and Native Module Mapping

**Status:** Source-level behaviour map; intended final gameplay design still requires Owner decisions.
**Reviewed ref:** docs/fresh-server-gradle-foundation
**Scope:** Existing mechanics, command, menu, skills and level utility source. Documentation only.

## 1. Existing gameplay feature map

| Existing feature | Current implementation | What it actually does today | Intended native module boundary |
|---|---|---|---|
| Double jump (named BackDashHandler) | PlayerToggleFlightEvent | Cancels flight toggle and applies upward Y velocity; not a backward dash. 500 ms handler cooldown. | Movement ability service + input/action arbiter |
| Air dash | PlayerToggleSneakEvent | When block below is air, applies facing-direction velocity and configured downward force; uses AuraSkills agility placeholder. | Movement ability service + input/action arbiter |
| Floor slide | PlayerToggleSneakEvent | Sprint + sneak applies forward velocity and upward force; no explicit grounded check. | Movement ability service + stance/state validation |
| Combat roll | PlayerToggleSneakEvent | Only triggers when block below is air; applies horizontal velocity, sound and short Speed effect. This is an airborne burst, not a grounded roll. | Movement/combat ability service + state arbiter |
| Grapple | PlayerFishEvent | Detects a fishing rod by visible name “Grappling Hook”; reels/in-ground event pulls player toward hook. | Item identity + movement ability service |
| Platinum Sword | EntityDamageByEntityEvent | Detects held item by display name “Platinum Sword”; multiplies damage and periodically pushes target/plays sound. | Item definitions + combat modifier pipeline |
| Crossbow “gun” | EntityShootBowEvent | For every player-fired crossbow event, removes one ordinary arrow from inventory if any exist. No custom projectile, ammo model, reload, fire mode or weapon identity. | Weapon/ammunition service + combat pipeline |
| Step counter | PlayerMoveEvent | Adds movement distance while block below player's current location is non-air. It is distance, not a count of footsteps. | Player statistics / activity tracker |
| Combined skill level | AuraSkills API | Sums levels across all registered AuraSkills skills and caches result in memory on skill-level-up / join paths. | Progression adapter + derived-stat service |
| Player level | AuraSkills API | Returns AuraSkills power level; fallback is 1. | Progression adapter; should not be mistaken for Platinum-owned level |
| Menu item | PlatinumMenu | Gives a Nether Star in fixed slot 8, blocks moving/dropping it, and runs shop_menu on right-click. | UI/menu coordinator + persistent item identity |
| /bridgereload | BridgeReloadCommand | Permission-gated call to BridgeManager.reload(); reports success regardless of individual adapter failures. | Admin diagnostics / lifecycle operations |
| /open_sellgui | BridgeCommand | Player-only command that runs sellgui all as that player; no permission check in executor. | Menu routing / command permissions |
| /platinum | CommandHandler | Stub returns true; not bound in inspected bootstrap. | Main command router |
| /menu | No executor in bootstrap | Declared in plugin.yml, but no command handler is assigned in inspected bootstrap. | Menu router |
| Placeholder values | Two PlaceholderExpansion subclasses | Exposes a mixture of cache values, AuraSkills-derived values and step count. | Placeholder facade over service APIs |

## 2. Mechanics-specific correctness and safety risks

### Input and movement arbitration
- AirDash, FloorSlide and CombatRoll all react to the same sneak-toggle event. They do not share a single ability decision or priority system. Conditions overlap, especially while airborne.
- BackDashHandler is a double-jump-style upward impulse despite its class name.
- CombatRoll only runs when the block beneath the player is air. Its name and actual condition do not match.
- FloorSlide does not explicitly require the player to be grounded or moving along the ground.
- Cooldowns are stored in handler-local maps using wall-clock milliseconds. There is no common cooldown service, quit cleanup or central ability lock.
- Ability checks do not consistently exclude spectators, vehicles, swimming, gliding, teleportation or other movement states.

### Weapon and item identity
- Grapple and sword identity rely on visible display-name strings. Renaming, formatting changes, anvil changes or lookalike items can affect recognition. Use namespaced persistent item IDs in a future item-definition service.
- CrossbowGunHandler appears to remove an additional arrow from inventory on top of normal crossbow ammunition handling. Confirm event semantics on the selected Paper version before changing it; do not remove this handler blindly.
- AttackHandler applies to any entity damaged by the player while the named sword is held; PvP and non-player targets are not distinguished. The target velocity is overwritten rather than composed with existing velocity.
- Reward providers add items without checking overflow/leftovers; future inventory rewards need a delivery/mailbox policy.

### Step tracking and derived stats
- The step counter records Euclidean movement distance, not actual steps. It can count movement from teleports or other position changes if they produce PlayerMoveEvent and the player is considered grounded.
- It reads the player's current location rather than event.getTo() when checking ground state.
- It does not persist or evict UUID entries on quit.
- Combined skill level is a sum of every registered AuraSkills skill; AuraSkills power level is a distinct API concept. These values must not be conflated.
- AuraSkills placeholders are fetched as strings through PlaceholderAPI inside movement and combat handlers. This introduces a string/third-party placeholder dependency into hot gameplay event paths.

## 3. Configuration-to-code mismatches

| Config key / section | Source behaviour | Audit note |
|---|---|---|
| mechanics.double-jump.enabled | Registers BackDashHandler | Feature is upward double-jump behaviour, not backward dash |
| mechanics.air-dash.enabled | Registers AirDashHandler | Uses config multiplier and downward force |
| mechanics.floor-slide.enabled | Registers FloorSlideHandler | Uses multiplier and upward force; no grounded check |
| mechanics.grapple.enabled | Registers GrappleHandler | Uses multiplier; visible-name identity |
| mechanics.combat-roll.enabled | Registers CombatRollHandler | Airborne-only trigger despite roll name |
| mechanics.attack.enabled | Registers AttackHandler | Uses sword multiplier; strength from placeholder |
| mechanics.crossbow-gun.enabled | Read by manager with fallback true | Key is not present in inspected config.yml |
| mechanics.step-counter.enabled | Read by manager with fallback true | Key is not present in inspected config.yml |
| mechanics.wall-run.enabled | No matching handler registration or implementation found | Config key is currently inert |
| scoreboard.*, bossbar.*, nametags.* | No corresponding renderer found in inspected Java source | Configuration is not proof these displays are implemented |

## 4. Recommended native module boundaries (design only)

1. **Input & Ability Engine:** centralises input interpretation, state eligibility, priority, cooldowns, cancellation and movement arbitration. Ability definitions remain configurable and data-driven.
2. **Movement Engine:** owns movement modifiers and composes velocity safely rather than each handler overwriting it independently.
3. **Combat Engine:** one ordered damage pipeline with source/target context, PvP/PvE rules, modifiers, knockback and audit events.
4. **Item & Weapon Engine:** persistent item IDs, item definitions, ammo/reload models, custom item metadata and inventory-safe reward delivery.
5. **Progression Engine:** adapter interfaces for AuraSkills and other providers; distinguish external power level from Platinum-owned progression and derived stats.
6. **Player Profile & Statistics:** UUID identity, versioned persistence, session lifecycle and explicit statistic definitions (distance walked vs steps).
7. **UI/Menu Engine:** routes all menu entry points and HUD channels through the central coordinator.
8. **Admin/Developer Tools:** inspect and tune approved variables through permission-checked, validated and audited controls. Do not expose arbitrary unsafe server mutations.

## 5. Suggested first vertical slice after Phase 0

The safest first gameplay slice is **player profile + one movement ability + UI feedback + persistence**, not a broad rewrite of every mechanic.

Candidate scope:
- Profile service loads one UUID-keyed profile and exposes a small typed API.
- Ability service registers one existing ability behind a feature flag and one central cooldown/state decision.
- UI coordinator sends one clear ability status/feedback message without competing with external HUD writers.
- A restart test proves the selected persisted field survives reload.
- Existing ability implementation remains available behind a rollback flag until parity tests pass.

This is a proposal, not an approved scope. The exact first ability and whether movement distance should be retained, renamed or replaced must be confirmed before implementation.

## 6. Owner decisions still needed

- Should the current “double jump” remain upward, or was an actual backward dash intended?
- Should combat roll be a grounded dodge, an airborne recovery, or both as distinct abilities?
- Is the crossbow intended to become a custom gun with magazine/reload/fire-rate mechanics, or should it remain a normal crossbow?
- Should the step statistic mean actual steps, blocks travelled, or measured walking distance? How should teleportation, mounts, flying, swimming and gliding count?
- Are Platinum Sword and Grappling Hook intended to be craftable custom items, admin-granted items, or normal items with custom IDs?
- Which economy/reward events are the intended authoritative reward triggers?

**Approval boundary:** No mechanic, command, config key or player data was changed. This map is a source-based explanation and a planning aid only.
