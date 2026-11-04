# PlatinumBridge

**PlatinumBridge is a Minecraft Paper server plugin whose original purpose is to connect, coordinate and enhance other plugins.**

The rebuild preserves that integration-first identity: existing specialist plugins remain supported through optional adapters, while PlatinumBridge adds custom enhancements and gradually gains optional native modules. It is designed to become capable of standalone operation over time without forcing server owners to replace every plugin immediately.

## Ecosystem role
- **Minecraft/Paper:** authoritative for gameplay, characters, inventories and world state.
- **PlatinumBridge:** server-side plugin integrations, custom mechanics, player-profile projection and secure Guild connector.
- **The Guild:** optional player-facing identity and connected-game profiles.
- **SmartHub:** development coordination, builds, compatibility reporting, releases and approved server monitoring.

Player account linking is optional. Approved profile data is sent through a secure server-side HTTPS API, never to GitHub. Gameplay continues if Guild or the API is unavailable. Do not put database/service-role credentials in the plugin JAR.

See [Ecosystem Direction & Personal-Test Delivery Plan](docs/ECOSYSTEM_ROADMAP.md) for the rebuild phases, integration boundaries, profile flow and release gates.

## Installation model
The first delivery is a normal Paper plugin JAR. The owner installs the tested `PlatinumBridge.jar` in the server's `plugins` directory and restarts the server. A built-in optional Guild connector avoids requiring a second connector plugin. Host-specific automated deployment is a later, separately approved capability.

All changes use feature branches and pull requests. No merge, production player-data sync, server credential installation, deployment, provider configuration, account federation or production data migration without explicit owner approval.
