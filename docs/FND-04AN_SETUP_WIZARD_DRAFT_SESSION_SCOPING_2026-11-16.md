# FND-04AN — Setup wizard draft session scoping — 2026-11-16

The setup wizard is the only owner-facing command surface intentionally retained by the future Test Mode command allow-list. Its persisted draft previously used the plugin-root `setup-wizard.session` file for every scope. That could allow a Test Mode questionnaire to overwrite or clear a LIVE setup draft.

`ServerSetupWizardSessionStore` now accepts the captured immutable storage scope. The historical one-argument constructor remains LIVE-compatible. The new scope-aware constructor resolves `setup-wizard.session` beneath the selected namespace; console and in-game commands still share the same store instance for a given plugin scope.

`PlatinumCommand` now requires the already-created `ModuleRegistry` and passes its exact `storageScope()` into the wizard store. LIVE therefore retains the existing file location, while a future TEST scope gets `test-<session-uuid>/setup-wizard.session`.

Added `ServerSetupWizardSessionStoreTest.testModeWizardDraftIsSeparatedFromLiveAndOtherSessions`, which verifies a test draft cannot be read from LIVE or a second TEST session. The test is authored but not run.

The command allow-list remains limited to `start`, `resume`, `status`, `answer`, `preview`, `cancel` and `catalogue`; apply, approve, review, config mutation and all gameplay commands remain blocked in TEST. The wizard draft is now scoped independently; no live configuration or player data is changed.

Test Mode remains unavailable behind the unconditional `ModuleRegistry` barrier. No build, CI, runtime, deployment, merge or release was performed.