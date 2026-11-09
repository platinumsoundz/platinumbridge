# Native Player Trading

## Current implementation

Player trading is implemented as a first-party PlatinumBridge module. It does not require Vault, an external trade plugin, or a separate economy provider.

### Request flow
- `/platinum trade <player>` sends an invitation to an online player.
- Invitations expire after 60 seconds.
- The Platinum Nether Star menu includes a Player Trading entry with an online-player browser.
- Incoming invitations appear in the Nether Star's Trade Requests inbox; players can inspect, accept or decline each request through GUI screens.
- The player browser includes My Sent Requests, where outgoing invitations can be reviewed and cancelled.
- The trade window itself contains its own cancel and confirmation controls.
- Chat commands remain optional shortcuts: `/platinum trade <player>`, `accept`, `deny` and `cancel`; ordinary players do not need them to respond to invitations.

### Escrow and confirmation
- Both players see the same server-owned trade inventory.
- Shift-clicking an item from a player's inventory moves the full stack into that player's offer slots.
- Each player can remove items only from their own offer.
- Each player has a separate confirmation button.
- Any offer change resets both confirmations.
- The trade completes only after both participants confirm the current offers.
- Before completion, the service simulates inventory capacity for both incoming offers.
- If a player cancels, closes the trade window, disconnects, or the module shuts down normally, the service returns escrowed items to their owners (dropping overflow at the owner's location).

## Deliberate first-release limits

- This version trades items only. Currency is not included because the current economy gateway exposes single-account transactions, not an atomic two-account transfer. Adding a debit/credit pair without a proper transaction journal could create money or lose money if one side fails.
- Active offers are held in memory, not persisted as crash-recovery escrow. A hard process crash during a trade is not yet guaranteed to recover the escrow. Do not treat this as release-ready until durable escrow journaling and restart recovery are implemented and tested.
- No remote/offline trading, cross-server trading, auction listings, or player shop blocks are included yet.

## Required hardening before public release

1. Persist escrow state before removing items from player inventories.
2. Add a durable transaction journal and recovery procedure for interrupted trades.
3. Add two-account economy transfers with atomicity/idempotency before introducing currency offers.
4. Add automated tests for invitation expiry, busy-player checks, confirmation resets, disconnects, capacity checks, duplicate clicks and rollback.
5. Test with custom Platinum items, including the Sleeve and Platinum Sword, and verify all persistent item metadata survives round trips.
6. Add staff audit and dispute tooling without exposing private player inventories unnecessarily.

## Safety rules

- Both participants must be online.
- A player can have only one pending or active trade at a time.
- No item is delivered until both parties confirm.
- A changed offer invalidates both confirmations.
- Items are never silently discarded when a normal cancellation path runs; inventory overflow is dropped at the owner's location.
- Trading is a module and can be disabled with `core.modules.trade.enabled: false`.

## Next player-economy work

1. Durable trade escrow and crash recovery.
2. Atomic player-to-player currency transfers.
3. Player-owned chest shops and a searchable shop directory.
4. Fixed-price auction house with escrow, expiry and delivery recovery.

