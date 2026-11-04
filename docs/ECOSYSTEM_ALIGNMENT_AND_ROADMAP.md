# Ecosystem alignment — Platinum Bridge

Updated: 4 November 2026. Documentation only; no application code, infrastructure or deployment changed.

## Identity and ownership
This repository is an existing Java/Gradle project using the Paper server API. Treat it as an independently owned project. Its precise current product scope and active status require a separate code-level audit; do not assume it is the same product as Platinum Studio, The Guild or any 5 Sleeves game.

## SmartHub relationship
Platinum Bridge is eligible for an independent SmartHub project-registry entry. Connection is optional and must not merge its codebase, runtime, users, permissions or data with other projects. Do not add authentication or remote-control behavior until its actual use case and approved scopes are documented.

## Roadmap alignment
1. Identify the live plugin/application purpose and entry points.
2. Audit build, dependencies, deployment/runtime assumptions and existing documentation.
3. Establish a project-specific roadmap and maintenance status.
4. Design a least-privilege SmartHub connector only if it adds real value.
5. Test any connector independently before enabling it.

## Operating rules
Use feature branches and pull requests. Preserve existing runtime behavior. No production deployment, server configuration, external account changes, secrets changes or destructive operations without explicit approval. Never commit secrets or private user data. Distinguish code present, tested, deployed and production-verified.

## Open documentation task
Confirm the product name, purpose, active status, operator model and intended SmartHub integration scope before implementation.
