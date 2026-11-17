# V2-05D — Profile privacy preference storage

**Date:** 2026-11-12  
**Status:** Source implemented; automated verification pending.

- Increased profile schema to 9.
- Added `ProfileVisibility.PRIVATE` and `ProfileVisibility.PUBLIC`.
- Added `showOnlineStatus` and `showProgression` preferences.
- New profiles default to PRIVATE with online status and progression hidden.
- Legacy profiles (schemas 0–8) without these fields receive the same conservative defaults.
- Invalid persisted visibility values fall back to PRIVATE and emit a warning.
- Existing `leaderboards.hidden` counter remains independent and unchanged. This preserves current leaderboard behaviour rather than silently coupling public rankings to profile visibility.
- Added round-trip, legacy-default, fail-closed and leaderboard privacy regression tests.

**Important boundary:** this sub-batch stores preferences only. It does not create a public profile viewer or publish any profile data. Any future read/display endpoint must check visibility and individual field preferences before returning data. PRIVATE means no public profile exposure; PUBLIC is an explicit player choice. Online status and progression remain separately opt-in.

No build/tests/runtime/client/server verification has been run.


## Player-facing controls

The My Platinum Profile page links to Profile & Privacy Settings. Players can select PRIVATE or PUBLIC visibility and independently opt in/out of online-status and progression details. Settings are saved immediately; if persistence fails, the previous in-memory values are restored and the player is told no change was made.

These values are currently stored policy preferences. There is not yet a public profile viewer or remote profile API, so no public data surface is enabled by this setting alone. Any future display/query implementation must enforce PRIVATE visibility and the per-field flags before returning data.
