# PlatinumBridge — Tree Felling and Vein Mining Parity Review

**Branch:** `feature/standalone-core`  
**Review date:** 2026-11-12

## Why this review exists

The project already contained an early `GatheringChainService`, but both gathering features were disabled by default. The previous implementation used one shared sneak requirement, an eight-block chain cap, a four-block search radius, exact material matching, and no natural-tree validation. That was not feature parity with a mature tree-felling or vein-mining plugin.

## Reference projects checked

### TreeChopper — Etoryx

- Source: https://github.com/Etoryx/TreeChopper
- Licence: MIT (the repository includes its MIT licence file).
- Relevant design ideas reviewed: axe-gated felling, trunk discovery, 2×2 trunk handling, bounded connected-log search, leaf evidence, protection checks, and separation of adjacent trees.
- The project also supports falling-block animation, leaf cleanup, optional auto-replanting and integrations with protection plugins.

### VeinMiner — 2008Choco

- Source: https://github.com/2008Choco/VeinMiner
- Licence: GNU GPL v3.
- Relevant design ideas reviewed: configurable block lists, bounded connected-block searches, tool and durability checks, activation patterns, and per-block break events.
- Its source was not copied into PlatinumBridge. A derivative of GPLv3 code would carry reciprocal licensing obligations that are not assumed for this project.

## PlatinumBridge implementation

The native implementation is in `GatheringChainService` and is connected to the existing profession event system.

| Behaviour | PlatinumBridge setting / rule |
|---|---|
| Tree felling | Enabled by default; axe required |
| Tree activation | No sneak required by default |
| Tree safety | Connected log-family search plus nearby leaf-evidence check |
| Tree bounds | Up to 256 additional logs; 12-block horizontal radius and 32-block vertical bound |
| Vein mining | Enabled by default; pickaxe required |
| Vein activation | Sneak required by default |
| Ore matching | Connected matching ore family; normal and deepslate variants are treated as one family |
| Vein bounds | Up to 64 additional blocks; 8-block search radius |
| Protection | Extra blocks are broken through `Player.breakBlock`, preserving individual block-break event handling |
| Profession reward | Logs award Woodcutter XP; leaves remain Forager work |

Existing installations receive a one-time configuration migration because their old configuration explicitly stored both features as disabled. The migration enables the new native features once; subsequent settings changes are preserved.

## Deliberate differences and remaining work

- PlatinumBridge uses a native bounded break cascade rather than importing another plugin or its dependencies.
- The first implementation does not yet reproduce TreeChopper's physical falling-block animation, leaf-layer cleanup, or auto-replanting.
- Tree safety uses a bounded leaf-evidence check; it is not a full structural classifier. Test player-built log structures and large trees on a staging world before production use.
- Vein mining is limited to matching ore families and currently does not expose a custom material whitelist UI.
- Protection plugins and custom server rules still need an in-game compatibility test on the target MineKeep Paper build.

This review is a source and design comparison, not a claim that the gameplay has already passed live-server testing.
