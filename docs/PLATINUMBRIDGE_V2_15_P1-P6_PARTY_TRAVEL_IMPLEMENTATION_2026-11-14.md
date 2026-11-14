# V2-15 P1–P6 — Party Travel Implementation Checkpoint

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** Source implementation authored; automated tests not run.

## Completed source slices

- **P1 — Eligibility policy:** leader-only invitations, current party membership, online recipient, duplicate-offer rejection, explicit consent, combat and safe-destination gates.
- **P2 — Pending invitations:** in-memory, per-recipient pending offers with a 60-second lifetime; accept and decline APIs; stale offers are removed when expired, the leader disconnects, or party membership changes.
- **P3 — Community Hub UI:** Party Travel page linked from Community Groups. Leaders can invite eligible online members; recipients can accept or decline the oldest valid invitation and refresh the list.
- **P4 — Teleport integration:** accepted invitations use the existing shared five-second TeleportCountdownService. The destination is the leader's safe location at invitation time. Completion rechecks feature state, membership, online leader, combat status and destination safety.
- **P5 — Cancellation and failure handling:** the shared countdown already cancels on movement, damage, inventory opening, disconnect and competing teleports. A cancelled/failed arrival does not consume the party invitation; the member can retry while it remains valid. Leader disconnect clears invitations and completion revalidation blocks stale membership.
- **P6 — Focused tests and acceptance notes:** pure policy tests cover offer eligibility, consent, membership, online status, combat state, destination safety and completion revalidation. Tests are authored, not executed.

## Behaviour and safety boundaries

- Each member independently consents; one member's rejection does not affect another.
- No party member is moved automatically.
- Pending invitations are intentionally session-scoped and are not persisted across server restarts.
- The destination is captured when the leader sends the invitation; it is not silently changed later.
- No economy transfer, refund, cross-server teleport, forced teleport or offline queue is involved.
- The `community.party-travel` feature is separately registered and depends on `community.core`.

## Verification still required

- Run `PartyTravelRulesTest` and the full Gradle test suite.
- Clean Java 25 build and inspect compiler/test output.
- Paper runtime acceptance: invite multiple members; accept/decline independently; expiry; leader/member disconnect; party leave/leadership change; combat tag; unsafe/unloaded destination; movement/damage/inventory cancellation; teleport failure; retry before expiry.
- Confirm UI routing and feature-toggle behaviour in a disposable Paper server.
- Java/Bedrock client acceptance where supported.

No build, CI, runtime, deployment, merge, release or live-server action is claimed by this checkpoint.
