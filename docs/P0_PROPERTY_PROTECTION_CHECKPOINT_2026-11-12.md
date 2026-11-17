# P0 Property Protection Fail-Closed Checkpoint — 2026-11-12

## Finding

Property claim lookup previously treated an invalid owner UUID as if the chunk had no claim. Invalid member UUIDs were silently ignored. This could turn a syntactically valid but structurally damaged claim record into unclaimed land. In addition, event protection paths did not consistently cancel actions when the property data store itself was unavailable.

## Source correction

- Claim records are now validated against the requested world and chunk coordinates.
- Missing/invalid owners, invalid member IDs, malformed guild IDs, and mismatched stored world/chunk metadata produce an explicit unavailable-claim result rather than `null`.
- Unavailable claims never grant build permission, even if the actor would otherwise match the sentinel owner/member fields.
- Non-player world changes, explosions, fire, fluid, spread and piston movement treat unavailable property data as protected. Piston checks now include the piston base/head locations as well as each moved block and its destination, preventing a piston head from entering a claimed chunk when no movable block is present.
- Player block/entity interaction, hanging placement/removal, bucket use, armor-stand manipulation and entity damage cancel when claim lookup is unavailable.
- Owned-entity spawn checks fail closed when claim storage cannot be read.
- The property menu no longer presents a malformed claim as an ordinary property; it tells the player that the area remains protected and directs them to staff. Property and furniture menu actions catch storage failures and provide safe feedback instead of leaking an exception to the click handler.
- Added pure-rule regression coverage that malformed/unavailable claim data cannot grant build permission.

## Important boundary

This does not mean every possible third-party protection plugin has been tested for event priority coexistence. The property module's own source paths have been hardened; the full interaction matrix still needs static review and later disposable Paper acceptance.

Tests are committed but not executed. No build, JAR, runtime or live-server verification is claimed.
