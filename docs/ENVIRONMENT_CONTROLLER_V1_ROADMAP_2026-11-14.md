# PlatinumBridge V1 — Environment Controller Roadmap
Date: 2026-11-14
Status: Planned — documentation only; no implementation is included in this checkpoint.
Target branch: `feature/standalone-core`

## Purpose

Give server staff and event systems controlled, predictable management of each world's weather, time of day and environmental atmosphere. Environment changes should support ordinary survival play as well as scheduled events and temporary story moments.

This is a native PlatinumBridge feature. It must remain optional, permission-gated and safe to use alongside normal Minecraft world behaviour.

## Planned capabilities

### 1. Weather control
- Set a world to clear, rain or thunder.
- Configure how long a weather state lasts.
- Allow normal Minecraft weather to resume after a temporary override.
- Support event-owned weather requests so one event cannot accidentally cancel another event's active request.
- Keep weather control separate per world unless an administrator deliberately applies a multi-world action.

### 2. Time and day/night control
- Set a world's time to dawn, morning, midday, afternoon, sunset, night or a precise Minecraft time.
- Offer optional scheduled day/night cycles, including a configurable cycle speed or a fixed-time lock.
- Allow temporary event overrides such as holding the world at sunset or midnight.
- Restore the world's previous time and time-control behaviour when an override ends, where the saved state is still valid.

### 3. Daylight and atmosphere
- Treat the vanilla sun/moon position and sky brightness as consequences of the world's time, rather than pretending they are independent global switches.
- Provide practical atmosphere controls through time, weather and supported server-side effects.
- Document that fully custom skies, fog or client-side lighting presentation may require a resource pack or client-side support; do not promise a server-only control that Minecraft does not provide.

### 4. Event integration
- Let approved events request a named environment profile, for example:
  - **Storm Warning:** thunder and rain for a bounded duration.
  - **Sunrise Gathering:** hold dawn during the opening sequence.
  - **Night Watch:** hold night for the event window.
  - **Blood Moon:** night-time event atmosphere with its own visual/audio hooks where supported.
  - **Clear Skies:** temporarily clear weather for a ceremony or tournament.
- Event requests must have an owner/source ID, priority and expiry or explicit release.
- When an event ends, restore the prior environment state only if the event still owns the active override. Do not overwrite a newer administrator choice or another higher-priority event.
- If the server restarts during an event, recover safely: never leave a permanent override because an event failed to finish.

## Administration and safety

- All manual controls require dedicated PlatinumBridge permissions.
- Validate world names, time values, durations and configured schedules.
- Default to vanilla world behaviour; do not silently change existing worlds on installation.
- Keep settings per world and make the active override/source visible to staff.
- Provide read-only status showing current time, weather, schedule mode and active override owner.
- Log who or what requested a change, the affected world, the previous state, the new state and the restoration result.
- A manual administrator action must be able to supersede an event override safely.
- Avoid repeatedly writing world state every tick; use bounded scheduled updates and event-driven changes.

## Suggested implementation order

1. **Read-only world status:** inspect current time/weather and report the world's configured mode and active override.
2. **Manual staff controls:** add permission-checked weather and time actions for one selected world.
3. **Temporary override service:** capture prior state, apply a bounded override and restore it safely.
4. **Event integration:** connect event-owned requests with priority, expiry, cancellation and restart recovery.
5. **Optional schedules and profiles:** add per-world day/night schedules and reusable named environment profiles after the core override path is proven.

## Acceptance checks

- A staff member without the required permission cannot change a world's environment.
- Weather and time changes affect only the selected world.
- Temporary overrides restore the saved state when they expire or are cancelled.
- A newer administrator choice is not overwritten by an older event's cleanup.
- Two competing event requests follow the documented priority and ownership rules.
- Restart or event failure cannot leave an orphaned temporary override indefinitely.
- Default configuration preserves existing vanilla weather and time behaviour.
- Status and audit output identify the active source of an override.
- Tests cover invalid inputs, expiry, cancellation, priority, restart recovery and per-world isolation.

## Scope boundary

This roadmap entry does not implement the controller, add commands or menu pages, change world settings, or enable automatic weather/time schedules. It does not promise custom client skies or fog. Implementation should be split into small, independently testable V1 slices after the currently discussed player-menu and Miner/economy work has been reviewed and prioritised. No build, server installation, deployment or live-world change is authorised by this document.
