# V2-01H — Marketplace player-mutation audit coverage

**Date:** 2026-11-14  
**Repository:** platinumsoundz/PlatinumBridge  
**Branch:** feature/standalone-core  
**Status:** source implemented; verification pending.

## Scope

Continue the V2-01 action-to-service audit by moving player marketplace mutation evidence into the authoritative MarketplaceService, rather than relying on command/menu entry points.

## Changes

MarketplaceService now records post-commit audit events for:
- listing creation, after the durable listing is activated and the seller inventory removal has been saved;
- offer creation, after the offer is durably added;
- offer decline, after the offer state is durably changed;
- listing cancellation, after the listing is returned to the durable mailbox;
- purchase settlement, after the economy provider confirms the durable payment receipt, including the listing, buyer, gross amount, fee, transaction ID and optional offer ID.

These writes use the shared PostCommitAudit helper. A full/rejected audit queue or an audit-writer exception is logged separately and does not turn a committed marketplace/economy mutation into a reported failure.

The command-side staff reconciliation route also uses PostCommitAudit so a successful reconciliation is not presented as failed solely because its separate audit record could not be queued.

## Architecture and safety

- Audit calls are placed in the service that owns the authoritative mutation, so alternate menu/API callers do not bypass the record.
- The Marketplace module already depends on Economy, and Economy depends on Audit; no new module dependency or external plugin was introduced.
- Existing transaction IDs, durable receipts, settlement recovery and item mailbox behaviour are unchanged.
- No player inventory, marketplace ledger, economy balance or live-server state was modified by this source-only change.

## Files changed

- src/main/java/com/platinum/core/marketplace/MarketplaceService.java
- src/main/java/com/platinum/command/PlatinumCommand.java
- Shared PostCommitAudit helper and tests from V2-01G.

## Verification boundary

No Gradle build, test execution, compilation, CI, JAR, Paper runtime, Java/Bedrock acceptance, MineKeep action, deployment, merge or release was performed. The V2-01G PostCommitAudit tests remain authored but unrun. Marketplace service-level audit integration still requires dedicated tests and runtime crash/restart acceptance.

## Remaining

This does not complete the marketplace or V2-01 action matrix. Remaining review includes every Marketplace menu/API entry point, full economy/shop/property/trade/companion/quest mutation audit coverage, command/menu/NPC/sign route parity, module/feature/world ownership checks and storage failure/concurrency acceptance.
