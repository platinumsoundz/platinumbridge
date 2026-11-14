# PlatinumBridge V2-16 P3-01 — Bounded Instance Lease Policy — 2026-11-14

## Added

Introduced an adapter-neutral, fail-closed lease policy for future dedicated dungeon instances:

- Stable lease/run/template/world identifiers are validated.
- Templates must appear in an explicit approved-template set.
- Instance world names must use the `pb-dungeon-` managed prefix.
- Party capacity is bounded by the existing dungeon participant maximum.
- Lease lifetime is capped at two hours.
- Allocation is bounded to at most eight active leases (with a lower configured cap permitted).
- Entry requires a loaded/in-use lease, a free participant slot and an unexpired lease.
- Release requires explicit RELEASING state, zero online players, zero tracked entities and an already-unloaded world.
- ORPHANED leases cannot be automatically released.

Focused JUnit test source covers these policy boundaries.

## Deliberate non-claims

This is **policy only**, not a world allocator or instance implementation. It does not persist leases, copy templates, create/load/unload worlds, teleport players, isolate claims/interactions, reconcile after restart or delete folders. No current dungeon activity is routed through this policy. P3 remains incomplete until a durable registry and verified Paper world provider/executor exist.

## Verification

Tests authored but not run. No compile/build, CI success or Paper runtime verification is claimed.
