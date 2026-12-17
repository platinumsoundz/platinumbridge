# Depth content prep — static descriptors (2026-12-17)

Static/prep only. `applied=false`, `runtimeEligible=false`,
`wired=false`. Nothing here is registered in the content catalogue,
loaded at runtime, deployed or installed; no packaging change.
Test-checked is not playtested; a descriptor is not parity or live.

`depth-content-descriptors.json` (`depth-content-prep-v1`) records
the shared depth vocabulary so a future content pack can be built
without re-deciding shapes:

- **Chapter flow:** locked → briefing → gathering → repair →
  route-choice → turn-in → claim → complete. The next chapter
  unlocks only from the previous claim; claims are exactly-once and
  in-game currency only, never a paid balance. Out-of-order actions
  are refused with a hint and no state change; missing items are
  named with their source and nothing is consumed on failure.
- **Quest/NPC shape:** quest = id, giver, place, items, choices,
  reward claim id; NPC = id, role title, place. Role titles only
  until authored names are approved — no invented names, faces,
  text or logos.
- **Rig/animation:** 14 sockets (one item per socket, face
  approved-master only, full headwear hides hair, weapons holster
  at the waist) and 10 original procedural clip descriptors with
  durations; reduced-motion poses are part of the adopting pack.
- **CC0 asset slots:** 10 slots, all `empty-held`, nothing
  downloaded. A fill requires a CC0-1.0 entry with source, source
  URL, licence, sha256, credit, retrieval date and verifier.
  Restricted raw packs never ship; unknown provenance stays held;
  personal media first and masters never ship.

Adoption (owner approval first): register descriptors through the
existing content-definition loader, reconcile with the live
catalogue, then verify on a test server before any release claim.
Validate: `python3 tools/validate_depth_content_prep.py`.
