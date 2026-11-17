# FND-04BF — Keep setup-draft storage failures out of shared logs — 2026-11-16

The owner setup wizard is intentionally available in the future Test Mode control plane, and its session store is already routed into the TEST namespace. Its `IOException` handler still wrote the raw filesystem failure message to the shared Bukkit logger, which could expose session-specific paths or storage details outside the test report.

`PlatinumCommand.handleSetupWizard()` now records a generic setup-draft failure with the captured `DiagnosticService` when running in TEST scope. The session-scoped diagnostic report retains the failure evidence; the shared server log receives no draft-specific detail. LIVE mode retains its historical logging behavior. The owner-facing message remains generic.

No Test Mode command was executed. Test/build/runtime verification was not performed.