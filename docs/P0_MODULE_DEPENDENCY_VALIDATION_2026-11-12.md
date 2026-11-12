# P0 Module Dependency Validation — 2026-11-12

## Finding

The module registry already handled missing/disabled dependencies, dependency cycles, failed constructors and module rollback. However, the startup graph copied module dependency lists without validating their contents. A module that declared a null dependency entry could reach the later dependency check, where a null dereference could escape the per-module startup handling and interrupt the remaining registry startup.

## Source correction

Added a canonical dependency declaration validator to `ModuleRegistry`.

- Trims dependency IDs and normalises them using locale-independent lowercase.
- Accepts only the same safe identifier shape used for module IDs.
- Rejects null entries, malformed IDs and duplicate declarations with clear validation errors.
- The registry catches declaration errors while building the graph, marks only the declaring module failed, and continues evaluating independent modules.
- Other modules that require the failed module are then blocked by the existing dependency availability check.

## Regression coverage

Added tests for normalisation, null dependency entries, malformed IDs and duplicate declarations. Existing cycle, missing dependency, disabled dependency and case-normalisation tests remain.

## Verification boundary

Source and tests are committed but not executed. No build or runtime claim is made. This change is limited to startup validation and does not change valid dependency declarations or module enable order.
