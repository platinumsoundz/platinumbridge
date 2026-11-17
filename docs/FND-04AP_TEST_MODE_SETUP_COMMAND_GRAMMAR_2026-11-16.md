# FND-04AP — Test Mode setup command grammar correction — 2026-11-16

A source-to-handler review found that the first command-policy test used an invented flat grammar (`/setup start`) while the actual command handler requires the nested forms `/setup wizard start` and `/setup catalogue`. The earlier allow-list also omitted `profile`, `spawn` and `respawn`, which are required steps in the owner questionnaire.

`TestModeCommandPolicy` now follows the real dispatcher grammar:

- `/setup catalogue [category] [page]` and `/platinum setup catalogue [category] [page]` are permitted within the handler's maximum argument count.
- `/setup wizard start|resume|status|preview|cancel` and the equivalent `/platinum setup wizard ...` forms are permitted with exact argument counts.
- `profile <profile>`, `spawn <mode>`, `respawn <mode>` and `answer <question-id> <option-id>` are permitted only through the nested `wizard` route and with the exact required argument count.
- Wizard help, unknown actions, extra arguments, setup apply/reconcile/journal, and all separate diagnostic roots remain blocked.

Existing owner identity checks inside the wizard remain authoritative. The policy only permits the command route; it does not grant owner status or change configuration.

`TestModeCommandPolicyTest` was rewritten to cover both direct `/setup` and `/platinum setup` forms, every real questionnaire action, the safe catalogue, malformed counts, blocked help/apply and denied diagnostic roots. Tests are authored but not run.

The unconditional `ModuleRegistry` TEST barrier remains in place. No Test Mode activation, build, CI, runtime, deployment, merge or release was performed.