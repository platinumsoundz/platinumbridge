# PlatinumBridge — Current Bootstrap and Lifecycle Map

**Purpose:** show the real current startup sequence and why the first foundation batch must address lifecycle before adding features.  
**Status:** design/audit only; no source changes.

## 1. Current observed startup order

```mermaid
flowchart TD
    A[Paper calls Platinum.onEnable] --> B[Set static Platinum instance]
    B --> C[Create ConfigurationEngine]
    C --> D[Save default config]
    D --> E[Create BridgeManager]
    E --> F[BridgeManager.init]
    F --> G[Create and initialise bridge adapters]
    G --> H[Adapters register Bukkit listeners]
    H --> I[Reward providers call getRewardsManager]
    I --> J[RewardsManager is still null]
    J --> K[BridgeManager catches adapter exception]
    K --> L[Create and initialise MechanicsManager #1]
    L --> M[Create RewardsManager]
    M --> N[EventsRegister.registerAll]
    N --> O[Register menu and reward listeners]
    O --> P[Create and initialise MechanicsManager #2]
    P --> Q[Bind bridgereload and open_sellgui]
    Q --> R[Register step PlaceholderAPI expansion]
    R --> S[Log successful enable]
```

The diagram reflects source order. The exact runtime impact of every failed adapter depends on whether it registered resources before the exception. At least some adapters register listeners before trying to access RewardsManager, so an init failure can leave an active listener that BridgeManager does not own for shutdown.

## 2. Current shutdown

```text
onDisable:
  if BridgeManager exists -> shutdown tracked active bridges
  if MechanicsManager exists -> shutdown (currently empty)
  if ConfigurationEngine exists -> save config
  clear static plugin instance
```

Bukkit will disable plugin-owned registered listeners as part of plugin shutdown, but the bridge abstraction still needs to own and reverse every registration it creates, especially during reload or partial startup failure. The current BridgeManager reloads bridges without rebuilding the other managers or explicitly unregistering/re-registering PlaceholderAPI expansions.

## 3. First foundation target (proposed, not yet approved)

```mermaid
flowchart TD
    A[Paper calls plugin onEnable] --> B[Create lifecycle/diagnostics context]
    B --> C[Load and validate configuration]
    C --> D[Create core services and repositories]
    D --> E[Create Rewards service and contracts]
    E --> F[Create one Mechanics service]
    F --> G[Resolve required/optional capabilities]
    G --> H[Initialise adapters transactionally]
    H --> I[Register listeners/tasks through lifecycle owner]
    I --> J[Register commands with metadata validation]
    J --> K[Register placeholders after providers are ready]
    K --> L[Mark plugin READY]
    L --> M[Publish startup capability summary]
```

Failure at any stage should unwind successfully created resources in reverse order and leave the plugin in a known disabled/not-ready state. Optional adapter failures should disable only that capability and report the reason, not leave partially registered resources behind.

## 4. Required lifecycle contracts

- One owned instance per service; no hidden `new MechanicsManager(...)` inside an event registrar.
- Constructor/factory dependencies are explicit and available before adapter initialisation.
- Adapter init is transactional: either it returns a complete registration handle or cleans up its own partial work before returning failure.
- A lifecycle registry owns listeners, scheduled tasks, PlaceholderAPI expansions, service registrations and other closeable resources.
- Shutdown is reverse-order, idempotent and safe after partial startup.
- Reload validates new configuration first, previews changes, then applies a controlled transition. It must not duplicate registrations.
- Commands declared in plugin metadata must be bound or explicitly documented as intentionally unavailable.
- Startup diagnostics distinguish required core services from optional capabilities and include the reason an adapter is unavailable.
- Tests cover repeated enable/disable, adapter failure midway through init, absent optional dependencies and reload without duplicate listeners/providers.

## 5. Scope boundary

This document does not authorise changing startup code. It is evidence for backlog PB-0101 (Deterministic bootstrap and lifecycle), PB-0103 (Module and service registry), PB-0106 (Permissions and security policy) and PB-0107 (Audit and diagnostics). The first implementation batch should be proposed only after Phase 0 is complete and the Owner approves it.
