# Survival Core Batch 4 — Progression Unlocks and Ability Catalogue

## Implemented

### Configurable level-based ability unlocks
- Added \`ProgressionUnlockService\` to read optional ability unlock rules from \`core.progression.ability-unlocks\`.
- A configured ability becomes available when the player's Platinum level reaches its configured requirement.
- Reconciliation runs when a player joins and after a gameplay XP award.
- Newly unlocked abilities are persisted with the same profile save as the XP award.
- Ability activation checks configured unlocks and returns an explicit \`LOCKED\` result when the profile has not earned the ability.
- Existing abilities remain ungated unless an operator explicitly adds a rule. No new ability IDs or gameplay powers are invented by this batch.

### Persistent staff revocation
- Player profiles now store explicit ability locks separately from unlocked abilities.
- Staff revocation remains effective even if the player still meets the configured level requirement.
- Staff can restore an ability with the existing \`/platinum ability <player> unlock <ability-id>\` command.
- Failed profile saves restore the previous lock/unlock state.
- Profile schema version advanced to 3; older profile versions remain readable because the new list is optional.

### Player-facing ability catalogue
- Added \`/platinum abilities\` to list registered abilities and show their available/locked state.
- Staff can inspect another online player's catalogue with \`/platinum abilities <online-player>\`.
- Locked movement abilities now produce a clear message and do not fall through to vanilla flight behaviour in the opt-in movement migration.

## Configuration

Optional example (commented in the default config):

\`\`\`yaml
core:
  progression:
    ability-unlocks:
      air_dash: 5
      combat_roll: 10
\`\`\`

Use the exact registered ability ID. Remove a key or set no rule to leave an ability ungated. The example is documentation only; no default ability is gated.

## Boundaries and verification
- This system gates only abilities registered through Platinum's AbilityService.
- The legacy movement system remains the default; the ability-engine movement migration is still opt-in.
- No new abilities, canon content or Sleeve powers are introduced.
- JUnit coverage was added for explicit lock/unlock state and rollback semantics.
- GitHub Actions still has no assigned runner, so compilation and tests remain unverified.
- No merge, deployment, live server change or player-data migration has been performed.
