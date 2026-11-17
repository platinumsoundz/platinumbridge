# FND-04AR — Expanded Test Mode isolation inventory — 2026-11-16

The source work in FND-04AM through FND-04AQ added session-scoped diagnostic reports and setup drafts, a shared-scope constructor invariant, a restricted setup command grammar and a separate safe tab-completion surface. The central isolation register did not yet enumerate these cross-cutting control/observability boundaries.

Added five required `TestModeIsolationRegistry.Subsystem` entries:

- `DIAGNOSTIC_REPORTS_AND_RUNTIME_HEALTH` — session report path, health observations and report refresh lifecycle.
- `SETUP_WIZARD_DRAFTS` — durable owner questionnaire/draft persistence across LIVE and independent TEST sessions.
- `COMMAND_AND_TAB_COMPLETION_SURFACE` — execution routes, aliases, suggestions, inventory/menu listeners and owner-only command checks.
- `EXTERNAL_API_AND_DIRECT_PLUGIN_CALLERS` — Bukkit service-provider API and direct plugin-instance/getter access from other plugins.
- `SERVER_LOGS_AND_EXTERNAL_DIAGNOSTICS` — shared server console/log files and diagnostics emitted by Bukkit or third-party providers.

All five entries start `UNVERIFIED`, like every other boundary. No status was promoted on the strength of code changes alone. In particular, public API registration is disabled under TEST scope, but direct plugin-instance references and public service getters remain a separate unverified boundary; disabling Bukkit service registration is not proof that third-party callers cannot access the plugin object.

Expanded `TestModeIsolationRegistryTest` to assert that all five new boundaries block activation by default. Tests are authored but not run.

The unconditional `ModuleRegistry` TEST barrier remains in place. No activation, runtime, build, CI, deployment, merge or release was performed.