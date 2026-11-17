# V2-05E — First-join and recovery welcome flow

**Date:** 2026-11-12  
**Status:** Source implemented; automated verification pending.

- Reused the same profile session path for players already online during module enable and players joining afterward.
- A first-join welcome is shown only when `ProfileLoadResult.Origin.NEW` confirms no primary or valid backup existed.
- Welcome directs the player to `/platinum` or the existing menu item; no inventory slot is overwritten and no GUI is forcibly opened.
- The welcome is tracked as the idempotent onboarding step `welcome.message-shown`.
- Backup recovery is not treated as first join. It has a separate `recovery.backup-notice-shown` message/step.
- Profile load failure tells the player that no new profile or starter rewards were created and asks them to contact staff.
- Profile join/notice state is saved after the attempt; save failures are logged and do not pretend the profile failed to load.

No starter items, XP, currency, kits, teleport, tutorial movement or automatic quest acceptance are granted. Returning primary profiles receive no repeated first-join welcome.

No build/tests/Paper/Java/Bedrock/MineKeep verification has been run.
