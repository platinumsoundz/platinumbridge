# V2-15 P1 — Party Travel Eligibility Policy

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Scope:** Small source-only policy slice; no UI or teleport execution is added in this sub-batch.

## Added

- `PartyTravelRules` provides pure, fail-closed policy checks for offering a party travel request.
- Only an enabled feature's party leader may offer travel to a current, online party member.
- Duplicate pending offers are rejected.
- Acceptance and completion each require current party membership, online status, explicit consent, no combat tag, and a safe destination.
- Each recipient is evaluated independently so one ineligible member need not block other party members.

## Tests authored

`PartyTravelRulesTest` covers leader authority, membership, online status, duplicate offers, consent, combat state, destination safety, and completion-time revalidation.

## Explicit limitations

This is the eligibility-policy foundation only. It does **not** yet add pending-offer storage, player-facing Community Hub screens, party leader commands, countdown execution, cancellation handling, or integration with the existing teleport pipeline. Those are separate follow-up slices. Existing individual TPA behaviour is unchanged.

## Verification

Tests were authored but not run, in accordance with the current verification boundary. No build, CI, Paper runtime, Java/Bedrock acceptance, JAR, deployment, merge, or live-server operation was performed.

## Next slice

Implement bounded pending party-travel offers and explicit recipient accept/decline handling, with membership and consent revalidation. Keep the actual teleport execution as a later integration slice.
