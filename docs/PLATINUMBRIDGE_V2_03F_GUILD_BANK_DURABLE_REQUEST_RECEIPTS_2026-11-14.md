# V2-03F — Guild Bank durable request identity and reconnect-safe receipts

**Date:** 2026-11-14  
**Repository:** `platinumsoundz/PlatinumBridge`  
**Branch:** `feature/standalone-core`  
**Scope:** durable user-intent identity for Guild Bank transfers  
**Status:** source implementation and tests authored; tests not run.

## Delivered

Added a store-specific `GuildBankRequestJournal` at `plugins/platinum-core/guild-bank/requests.yml`. It stores one active/latest request per member and guild, including:
- random typed `guild-bank` request ID;
- member and guild UUIDs;
- deposit/withdraw action and normalized amount;
- PREPARED, PROCESSING, COMMITTED, FAILED, CANCELLED or MANUAL_REVIEW state;
- timestamps and bounded diagnostic note.

The player menu and `/platinum guildbank` command now use the same two-step transfer flow:
1. Select a deposit or withdrawal amount.
2. Confirm the saved request.
3. See a durable receipt and explicitly choose **New Transfer** before another transfer can be prepared.

Reopening the bank after reconnect returns to the same confirmation or receipt state. A repeated confirmation uses the same transaction ID. The old five-second transaction-ID helper remains deprecated for compatibility; neither the player menu nor the command path uses it. Direct deposit/withdraw bypass methods were removed. Menu and command paths share the single MarketplaceModule GuildBankService instance so they cannot keep stale in-memory copies of the receipt journal.

## Recovery behaviour

- The economy service exposes whether its active provider supports durable transfer receipts.
- If a request is PROCESSING after restart, the service checks the exact sender, recipient, amount and transaction ID against the authoritative economy transfer journal.
- If the exact receipt exists, the request is marked COMMITTED without transferring again.
- If no receipt exists and the provider supports durable receipts, a retry uses the same request ID.
- If the provider cannot prove the outcome, the request enters MANUAL_REVIEW; it cannot be retried or cleared by the player.
- A changed guild membership or role blocks a new attempt. Ambiguous in-flight transfers become MANUAL_REVIEW.
- Corrupt, oversized or unsafe request storage fails closed and disables Guild Bank transfers.
- Completed/failed/cancelled receipts remain visible until the player explicitly clears them to begin another transfer.

## Tests authored

Added `GuildBankRequestJournalTest` for:
- committed request persistence across restart and explicit receipt clearing;
- PROCESSING/MANUAL_REVIEW states refusing replacement;
- cancellation before transfer;
- invalid actions and amounts;
- corrupt journal fail-closed behaviour.

The existing deterministic short-window identity tests remain for the deprecated helper. Tests are authored only and have **not** been executed.

## Remaining

- Add staff recovery inspection for MANUAL_REVIEW requests.
- Add provider fault-injection tests around transfer commit, receipt query and journal update.
- Run the pinned Java 25 / Paper 26.1.2 verification and controlled staging acceptance when verification is authorised.

No global transaction coordinator is introduced. The native economy journal remains authoritative for money movement; the Guild Bank request journal owns only caller intent and its receipt state.
