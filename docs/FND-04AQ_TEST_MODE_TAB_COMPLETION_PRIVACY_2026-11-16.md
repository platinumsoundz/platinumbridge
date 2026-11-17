# FND-04AQ — Test Mode tab-completion privacy boundary — 2026-11-16

`PlatinumCommand.onCommand` enforced the Test Mode command allow-list, but `onTabComplete` still ran the full LIVE suggestion engine. That could reveal administrative command roots, online player names, tombstone IDs, moderation targets, recovery records or other private/live state even though executing those commands was denied.

`PlatinumCommand.onTabComplete` now returns early under TEST scope and delegates to `TestModeCommandPolicy.suggestions`. The policy only suggests:

- The `/platinum setup` root.
- The safe setup catalogue and its non-sensitive category/page choices.
- The nested owner wizard actions.
- Static profile/spawn/respawn choices and questionnaire question/option IDs.

All other command roots return no suggestions. The suggestion policy does not query online players, live records, moderation data, tombstones, diagnostics, plugin inventory or module error details.

Added tests for both `/platinum` and `/setup` suggestion paths, safe wizard choices, question option suggestions and denial of unrelated command roots. Tests are authored but not run.

Test Mode remains unavailable behind the unconditional `ModuleRegistry` barrier. This closes a future information-disclosure path but does not enable any TEST runtime.