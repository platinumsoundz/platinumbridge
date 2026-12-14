# Tombstone recovery mailbox — receipt model (2026-12-14, local only)

Standalone PlatinumBridge (Platinum Survival, Paper). **Not a 5 Sleeves
product**; no Sleeves code, IDs or coupling. No merge/publish/deploy.

This is the documented next source step from
`V1_TOMBSTONE_BATCH_PROGRESS_2026-11-13.md` open item 3: *"define an
idempotent, player-owned recovery mailbox/receipt model for item delivery
and then integrate the journal with controlled inventory transfer.
Death-event and UI integration must wait until that safety boundary is
complete."* This slice builds the model + rules only; it deliberately does
**not** wire death capture, inventory transfer, menus or persistence.

## Added (pure Java, no Bukkit/Paper types)

- `src/main/java/com/platinum/core/tombstone/recovery/RecoveryDeliveryState.java`
  — `PENDING → DELIVERED → ACKNOWLEDGED`, plus terminal `REVIEW_REQUIRED`.
- `.../RecoveryMailboxReceipt.java` — immutable receipt: operation UUID
  (stable across retries), tombstone UUID, owner UUID, payload SHA-256 +
  byte length (payload itself not stored; 2 MiB bound mirrors the tombstone
  record), timestamps, state. Validation fails closed.
- `.../RecoveryDeliveryRules.java` — pure decisions:
  - deposit: `ACCEPT_NEW` / `IDEMPOTENT_RETRY` (same delivery) /
    `CONFLICT_REJECT` (operation id reused for a different delivery, or a
    new operation born non-PENDING);
  - transitions: never skip `DELIVERED`, never leave a terminal state;
  - only the receipt owner may act on it (receipts are not transferable;
    public access after the owner-protection window creates its own
    receipt for that actor under `TombstoneAccessRules`);
  - startup reconciliation: retry only a PENDING receipt whose hand-off
    provably never started; ambiguous hand-off → `REVIEW_REQUIRED`, never
    automatic replay (replay could duplicate items); DELIVERED →
    re-present acknowledgement only.
- `src/test/java/com/platinum/core/tombstone/recovery/RecoveryDeliveryRulesTest.java`
  — JUnit tests: idempotency/conflict, transition table, owner-only,
  reconciliation ambiguity, validation bounds.
- `tools/static_check.py` — JDK-free static checks (JAR-name/branch
  agreement, package/path, no Bukkit or Sleeves coupling in the model) that
  also reports local-tree completeness honestly.

## Evidence level

**Implemented (unverified).** This local copy is a partial download (111
main Java files; packages after `core/explorer`, `src/main/resources`, the
pre-existing test tree and the `gradlew` script are absent) and no JDK is
installed here, so neither compilation nor the JUnit tests have run.
Static check passes (`python3 tools/static_check.py`, 0 failures). Build
proof still needs the full repo + Java 25 + Paper 26.1.2:
`./gradlew --no-daemon clean test build` in CI or on the owner's machine.

## Next steps (in order)

1. Full-tree build/test proof (above); settle canonical branch
   (`master` vs `feature/standalone-core`) and Gradle-vs-Maven with owner.
2. Persistence adapter for receipts (schema-versioned, atomic replace,
   backup — same pattern as the tombstone repository/journal), integrated
   with `TombstoneTransactionJournal` so DELIVERY_REVIEW_REQUIRED and
   mailbox REVIEW_REQUIRED are one story, not two.
3. Controlled inventory-transfer adapter obeying these rules
   (persist PENDING → hand off → record DELIVERED → owner ack), then
   death capture, placement, protection-listener registration and UI.
4. Disposable Paper runtime acceptance (enable/disable/restart,
   crash-mid-delivery drill) before any live server.
