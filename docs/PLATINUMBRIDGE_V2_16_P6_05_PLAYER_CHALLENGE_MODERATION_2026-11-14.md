# PlatinumBridge V2-16 P6-05 — Player-Created Challenge Moderation — 2026-11-14

**Branch:** `feature/standalone-core`  
**Status:** Source implemented; verification pending.

## Player submission

Players can submit a data-only activity definition:

`/platinum challenge submit <title | description | objective | daily/weekly | target | rewardXP>`

The definition is queued as PENDING. Submission limits are three pending definitions per player and 128 total stored definitions. Text is bounded and rejects control characters and formatting/markup delimiters.

## Staff moderation

All review actions require the existing `admin.panel` capability and an in-game staff player identity. The pending queue is paginated in groups of 25:

- `/platinum challenge pending [page]` — show the pending queue in pages of 25.
- `/platinum challenge approve <id>` — approve a pending definition.
- `/platinum challenge reject <id>` — reject a pending definition.
- `/platinum challenge disable <id>` — disable an already-approved definition.

Review decisions record reviewer UUID and timestamp and emit a staff audit event. Storage failures roll back in-memory mutations and fail closed.

## Safety and integration

- Approved definitions are data only. They can reference only the curated objective subset that is already backed by existing server-side events.
- No custom scripts, commands, arbitrary event listeners, world edits, item grants or custom currency rewards can be submitted.
- Target is limited to 1–500 and reward is limited to 1–200 Platinum XP.
- Period is limited to daily or weekly.
- At most five community challenges can be approved at once. This keeps the total built-in plus community challenge count within the expanded 25-slot Activity Board.
- Approved definitions appear dynamically in the existing QuestService challenge list. Progress and completion rewards use the existing profile-backed challenge path and reward transaction.
- Unique-receipt objectives whose progress is handled by a special one-time transaction (boss participation, event participation and landmark/structure discovery) are excluded from community submissions to avoid bypassing their uniqueness/atomicity rules.
- Definitions are stored in bounded, atomic YAML with backup validation under the plugin's `dungeons/player-challenges.yml` data path. Corrupt storage disables submission/moderation rather than accepting unpersisted definitions.

## Verification

Source only. No build, automated tests, CI confirmation, Paper runtime or user testing was performed. No merge, release, deployment or live MineKeep change was made.
