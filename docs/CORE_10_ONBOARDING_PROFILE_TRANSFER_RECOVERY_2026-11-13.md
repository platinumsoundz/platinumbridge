# CORE-10 — Optional Onboarding, Profile Transfer and Reversible Setup Recovery

**Date:** 2026-11-13  
**Branch:** `feature/standalone-core`  
**Status:** Source implementation complete for optional onboarding and same-UUID profile transfer; setup recovery foundation reviewed; runtime acceptance pending.

## Optional player onboarding

- Added `PlayerOnboardingService` with six short, player-led steps: profile/privacy, controls, world, community, progression and safety/recovery.
- Progress is stored in the existing versioned profile onboarding map; no new profile schema or migration was introduced.
- `/platinum onboarding` displays the current checklist.
- `/platinum onboarding complete <step-id>` records one step and saves the profile.
- `/platinum onboarding skip` records an explicit skip without falsely marking steps complete.
- `/platinum onboarding review` resumes a previously skipped guide without removing completed steps.
- New-profile welcome text points players to the optional quick start. No screen is forced open and no gameplay permission or reward is granted by completing onboarding.
- Titles and descriptions use the locale catalogue introduced in CORE-08.

## Profile import/export

- Added `PlayerProfileStore.exportProfile(UUID)` and `importProfile(UUID, Path)`, surfaced through the main-thread `PlayerProfileService`.
- Export selects only a validated primary or known-good backup, writes a bounded 16 MiB snapshot under `plugins/platinum-core/profile-exports/`, forces the temporary file and atomically replaces the export.
- `/platinum profile export` exports the player's own profile. The export is stored on the server; an administrator must retrieve/share the file. It is not a direct client download.
- Import is staff-only through `/platinum profile import <player-uuid>`, uses only the fixed export filename for that UUID and requires the target player to be offline with the profile unloaded.
- Import requires the embedded UUID to exactly match the target UUID, validates YAML/schema/size, verifies the resulting file through the normal profile deserialization path and refuses unsafe paths. Cross-account UUID remapping is intentionally unsupported.
- The current primary is preserved as the recovery backup before import. If the primary is damaged, import is refused unless a validated backup exists; the damaged primary is archived before replacement.
- Profile exports contain Platinum-owned profile/progression/preferences/content data only. Balances, permissions and third-party skill levels are not part of the PlayerProfile authority and are not exported.

## Reversible first-run setup recovery

CORE-09's durable setup transaction journal, backup fingerprints, exact allowlist, post-save verification, startup interruption assessment and manual-review blocking remain the authoritative setup recovery mechanism. CORE-10 does not introduce a second setup journal or silently replay a partial apply.

## Source tests added

- Optional onboarding progress, idempotent completion, skip/resume and invalid-step tests.
- Same-UUID profile export/import, backup preservation and wrong-UUID rejection tests.
- Existing profile store tests continue to cover schema compatibility, backup recovery, lifecycle, privacy and onboarding persistence.

## CORE-10 exit status

**Optional onboarding and same-UUID profile transfer are implemented in source; reversible setup recovery remains integrated with the CORE-09 transaction workflow.** Tests were authored but not run. Cross-account migration, direct player file download and runtime/restart acceptance remain outside this source slice. No tests/builds/server changes were performed.
