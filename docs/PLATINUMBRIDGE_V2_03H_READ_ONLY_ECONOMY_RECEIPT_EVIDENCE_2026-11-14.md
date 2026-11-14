# V2-03H — Read-only exact economy receipt evidence for recovery queues

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** source implementation and command integration complete; verification pending.

## Delivered

- Forge recovery inspection now checks the exact original debit transaction ID and the exact deterministic refund transaction ID against the active durable economy provider.
- Guild Bank recovery inspection now checks the exact sender, recipient, amount, zero-fee policy and saved request ID against the active durable transfer provider.
- The `/platinum recovery` queue displays receipt evidence as FOUND, NOT FOUND, UNSUPPORTED or LOOKUP FAILED.
- A receipt lookup failure is isolated to that record and logged; it is not represented as a missing receipt.
- The evidence APIs are read-only. They do not retry transfers, issue refunds, clear journals, mark transactions complete or change account balances.
- Existing admin-panel gating and successful-view audit records remain in place.

## Safety boundary

A FOUND debit or transfer receipt proves only that the economy provider committed that exact transaction. It does not prove whether Bukkit inventory/profile changes were saved. Staff must still compare the player's actual item/profile state before any future compensation action. No automatic refund or replay is introduced.

## Verification boundary

Source and documentation only. No build, compilation, tests, CI, JAR, Paper runtime, client acceptance, MineKeep/live-server, deployment, merge or release operation was performed.
