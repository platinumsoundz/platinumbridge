# Batch 1B — Build Baseline Validation

**Status:** CI runner blocker identified; Gradle build outcome not yet established  
**Source baseline:** `feature/cross-platform-bedrock-foundation` at `64af462025e6d446d8c90e5f42d781e29ac43eff`  
**Working branch:** `work/batch-1b-build-validation-2026-11-12`  
**Target:** `feature/cross-platform-bedrock-foundation`  
**Production:** no MineKeep changes, plugin installation, merge to the default branch or deployment are included.

## Purpose

Establish a trustworthy, repeatable build result for the current PlatinumBridge foundation before attempting source repairs. The earlier PR review showed that the build-foundation branch is the cleanest current baseline; the older compilation-fix and dual-world branches have diverged substantially and contain unrelated work. Their changes must be reviewed and selectively ported only after the baseline is understood.

## Current build configuration observed at the source commit

| Setting | Observed value |
|---|---|
| Build system | Gradle wrapper |
| Gradle distribution | 9.6.1 |
| Java toolchain | 25 |
| Java compiler release | 25 |
| Paper API | `26.1.2.build.+` |
| Test framework | JUnit Jupiter 5.11.4 |
| Local compile classpath | All JARs under `libs/` via `compileOnly fileTree` |
| Repositories | Maven Central and Paper public Maven repository |

These are observed repository settings, **not proof that the selected versions are currently resolvable or compatible with the intended MineKeep runtime**.

## Static cleanup completed before the first local test build

- Removed 91 tracked generated files from `.gradle/` and `build/`. The existing `.gitignore` already excludes these paths; the tracked copies were stale local caches and compiled outputs, not source inputs.
- Removed the unused Forge `META-INF/mods.toml` resource and Forge-only properties from `gradle.properties`. The current deliverable is a Paper plugin, and the Gradle build does not use the old Forge metadata.
- Clarified the `plugin.yml` description so it identifies PlatinumBridge as a Paper plugin rather than a Forge-style mod.
- Kept all Java source, JUnit tests, local integration JARs, Maven descriptor and server data unchanged.

## Risks to resolve

1. **Dynamic Paper dependency.** The `26.1.2.build.+` selector can resolve to different builds over time. Record the exact resolved version in CI; do not pin a guessed version.
2. **Java/Paper compatibility.** Confirm the actual supported MineKeep runtime matrix before treating Java 25 and Paper 26.1.2 as a release target.
3. **Broad local JAR classpath.** The `libs/*.jar` file tree may hide missing or accidental compile dependencies. Keep it unchanged until the source/API and licence audit supports a minimal explicit list.
4. **Workflow evidence.** Previous GitHub Actions runs were reported failed, but their jobs had no readable steps/logs through the available connector. This does not establish a Java compilation failure.
5. **Test coverage.** JUnit is configured, but the presence and quality of tests must be checked from the actual source tree. A successful compile alone is not release acceptance.

## Validation sequence

The existing Gradle workflow should be run against this branch through the draft pull request. Capture:

- workflow run ID, conclusion and commit SHA;
- runner Java and Gradle versions;
- exact Paper API version selected during dependency resolution;
- dependency-resolution result;
- main-source compilation result;
- test count and test outcomes;
- packaging result and plugin descriptor validation;
- artifact name and SHA-256, if an artifact is produced.

If GitHub Actions again fails before exposing usable steps or artifacts, reproduce the same wrapper command in a disposable environment. Do not infer a source compilation failure from an empty job or missing log.

## CI attempts recorded (12 November 2026)

| Workflow | Run | Result | Runner evidence |
|---|---:|---|---|
| Gradle Paper plugin build | [43187951650](https://github.com/platinumsoundz/platinumbridge/actions/runs/43187951650) | Failed on attempts 1 and 2 | `runner_id: 0`, blank runner name, no steps/logs |
| Automated roadmap build | [43187951739](https://github.com/platinumsoundz/platinumbridge/actions/runs/43187951739) | Failed | No steps/logs |
| Gradle Paper plugin build (after cleanup) | [43188944084](https://github.com/platinumsoundz/platinumbridge/actions/runs/43188944084) | Failed | `runner_id: 0`, blank runner name, zero steps |
| Automated roadmap build (after cleanup) | [43188944207](https://github.com/platinumsoundz/platinumbridge/actions/runs/43188944207) | Failed | `runner_id: 0`, blank runner name, zero steps |

The Gradle job was retried once and the workflow was triggered again after repository cleanup. Both attempts failed in approximately three seconds with no runner assigned. The roadmap workflow showed the same runnerless failure. The roadmap workflow has now been limited to its hourly schedule and manual dispatch so it no longer launches duplicate runs on every push and pull request. GitHub's job-log download returned `404 BlobNotFound`. This points to a GitHub Actions execution/runner availability problem before the build steps start; it is **not evidence of a Gradle or Java source error**.

**Next diagnostic:** verify that Actions are enabled for this private repository and GitHub-hosted runners are permitted under Repository Settings → Actions → General. Once a runner can start, rerun this workflow. If repository Actions settings are already correct, investigate GitHub Actions service/runner availability before changing source.

## Acceptance criteria

- [ ] CI starts on the proposed pull request and exposes a readable job/step result.
- [ ] Gradle wrapper starts successfully with Java 25.
- [ ] Paper API dependency resolution succeeds and the exact selected version is recorded.
- [ ] Main source compilation result is known.
- [ ] Tests run and their count/result is recorded (including an explicit zero-test result if applicable).
- [ ] Plugin JAR packaging result is known.
- [ ] If a JAR exists, verify it contains `plugin.yml` and the declared main class.
- [ ] Record any first actionable source/build errors with file and line references.
- [ ] Only then propose a narrowly scoped source repair and its tests.

## Scope boundary

This batch includes build/repository hygiene and metadata cleanup only. It does not alter Java source, dependency declarations, local integration JARs, server files, player data, the Maven descriptor, or existing plugin JARs. It does not merge, deploy, or install anything. Any later Java source repair should be a separate, reviewable change with its own acceptance criteria.
