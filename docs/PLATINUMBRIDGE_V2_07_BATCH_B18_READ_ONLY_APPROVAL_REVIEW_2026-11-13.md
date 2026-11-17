# PlatinumBridge V2-07 B18 — Read-only approval review

Date: 2026-11-13  
Branch: `work/batch-14-and-source-backlog-2026-11-12`

## Delivered

Added two configured-owner-only, in-game review commands:

- `/platinum setup approvals` reads the local approval store and lists up to 20 saved records, including the setting path, approval timestamp, 15-minute age state, and short plan/snapshot fingerprint prefixes.
- `/platinum setup review <profile> <spawn-mode> <respawn-mode>` reconstructs the exact explicit proposal, loads saved approvals, and runs the existing `ServerSetupPlanReadiness` preflight against a freshly captured configuration snapshot. It reports the matching approval count and any blockers.

Both commands require a Bukkit-authenticated player whose UUID matches `core.setup.owner-uuid`. Console users, other players, permission-only staff and display-name matches cannot access these owner-only views.

The approval listing does not create, renew, prune, or delete records. The readiness review does not approve, save, apply, reload, or modify configuration. Store read/validation errors fail closed and are logged.

## Fingerprint consistency correction

The setup preview, individual approval, and readiness review now use the same explicit proposal reason text for the spawn and respawn settings. This is important because the plan fingerprint includes each proposal reason; without this alignment, an approval created from the approval command could never match the apparently identical preview.

## Boundaries retained

- No automatic profile-to-module or profile-to-setting mapping.
- No configuration apply, backup restore, rollback, reload, or audit lifecycle.
- No live-world spawn safety guarantee; the existing runtime safe-spawn service remains responsible for loaded-world and physical-location checks.
- Approval storage remains local to the plugin data folder and is loaded on demand by the review commands; no startup migration or automatic cleanup was added.
- No tests or builds were run, and no CI workflow was started.

## Next

B19 should establish the apply transaction design only after the remaining safeguards are reviewed: exact fresh snapshot recheck, backup capture and verification, write/reload boundary, post-write validation, rollback behaviour, and durable audit record. Keep the apply operation disabled until those pieces can be demonstrated together.
