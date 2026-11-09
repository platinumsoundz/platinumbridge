# PlatinumBridge — Tracked Server Directory Audit

**Status:** Read-only inventory  
**Source baseline:** repository default-branch commit `38f0c8e6363a05d4059cf54e0a64cc94f362e72c`  
**No files changed or removed.**

## 1. Size and composition

The tracked `server/` tree contains:

- **182 files**
- **208,819,316 bytes** (approximately 199.2 MiB)
- **117 JAR files** under the server runtime/libraries
- **25 Minecraft region/entity/POI `.mca` files**
- 10 `.dat` files and 3 `.dat_old` files
- Three world directories: `world/`, `world_nether/` and `world_the_end/`

The 117 JAR count includes the server's Paper JAR, its cached Mojang JAR and runtime library dependencies. It does not represent 117 installed plugins.

## 2. Tracked top-level server areas

| Area | Observed contents | Notes |
|---|---|---|
| Server configuration | `bukkit.yml`, `spigot.yml`, `server.properties`, `commands.yml`, `permissions.yml`, `help.yml`, `config/` | Server-specific configuration. Not required to compile the Paper plugin. |
| Runtime JARs | `paper.jar`, `cache/mojang_1.20.1.jar`, `libraries/` | Runtime/server binaries and dependencies. |
| Plugin data | `plugins/bStats/config.yml` | This is the only tracked file under `server/plugins/` in the inspected tree. No plugin JARs are tracked in that directory. |
| Logs | `logs/` | Runtime logs; review for personal data/secrets before sharing or retaining. |
| Player/server metadata | `ops.json`, `whitelist.json`, `usercache.json`, banned lists, `version_history.json` | May contain identifiers or operational state; treat as private server data. |
| World data | `world/`, `world_nether/`, `world_the_end/` | Contains region, entity, POI, level and UID data. These are persistent world saves, not disposable build outputs. |
| Console history | `.console_history` | May contain administrative commands or sensitive operational details. |



## 3. Checked-in server log evidence

The tracked `server/logs/latest.log` records a short Paper startup for **Paper git-Paper-196, Minecraft 1.20.1**. It reaches `Done` and then shuts down cleanly. It does not show any third-party plugin enable/startup lines. This is evidence about the checked-in local server snapshot only; it is **not** proof of the current MineKeep production runtime or its plugin inventory.

This differs from the historical MineKeep log context previously discussed (Paper 26.1.2 / Java 25). Keep the two environments separate in the compatibility record. Do not choose the release target from the checked-in server snapshot alone.

## 4. What this proves — and does not prove

- The repository includes a sizeable Paper 1.20.1-era server runtime and world saves.
- The tracked `server/plugins/` folder does **not** provide an installed-plugin inventory; only a bStats configuration file appears there.
- The `libs/` folder contains many plugin JARs, but their presence does not prove they were installed or enabled on MineKeep.
- The current live MineKeep plugin list and server runtime must be established from fresh server evidence, not inferred from repository contents.
- This tree may contain personal/player identifiers and admin operational information. Its contents should not be copied into public reports or a staging server without review.

## 5. Recommendation

Keep the current directory untouched until the Owner approves a repository-hygiene plan. The likely long-term separation is:

1. Source code, build wrapper and project documentation in the plugin repository.
2. A reproducible, disposable Paper test server created separately when the candidate build is ready.
3. Production MineKeep worlds, player data, credentials, logs and operational configuration kept outside the plugin source repository and backed up independently.

Any removal/archival should be a separate, reversible change with a verified backup and an explicit approval. Do not delete the worlds or runtime material as part of routine build cleanup.
