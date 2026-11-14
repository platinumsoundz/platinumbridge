# V2-16 P8-01 — Deterministic Tournament Bracket Rules

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Scope:** source-only bracket policy foundation

## Delivered

- Added a pure, Bukkit-independent single-elimination bracket rules class.
- Bounds fields to 2–64 entrants and rejects null identities, duplicate players and duplicate seeds.
- Orders entrants by seed, awards byes to the highest seeds, and pairs remaining entrants from highest remaining seed against lowest remaining seed.
- Represents byes as already-resolved matches.
- Accepts a winner only when they are one of the two entrants in an undecided match.
- Exposes round winners in stable match order only when every match is resolved.
- Builds subsequent rounds only from fully resolved rounds, pairing opposing bracket halves from the outside inward so the highest opening seeds remain separated until later rounds.
- Returns immutable round snapshots; it does not mutate a caller's bracket.

## Deliberately not included

This is the first small tournament slice, not a player-ready tournament system. It does not create or persist tournaments, register players, schedule events, handle disconnects, award prizes, expose commands/menus, or synchronize multiple servers. Those require separate slices and explicit integration with existing permission, audit, profile and event authorities. Automatic prize settlement and synchronized cross-server brackets are deliberately excluded.

## Source verification boundary

Focused JUnit test source covers byes, seeding, winner validation, round completion, later-round pairing, final winner and field bounds. Tests were authored but **not run**. No compile/build, CI, Paper runtime, multiplayer, Java/Bedrock, deployment, merge, release or live-server action was performed.
