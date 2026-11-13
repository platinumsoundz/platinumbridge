# CORE-08 — UI Ownership, Inventory Safety, Accessibility and Localization

**Date:** 2026-11-13  
**Branch:** `feature/standalone-core`  
**Status:** Source foundations complete; translation coverage and runtime acceptance pending.

## UI ownership and lifecycle

- `UIService` is the canonical owner of Platinum transient action bars, titles and boss bars.
- Requests are keyed by owner, priority-arbitrated, bounded to 32 owners per player/channel and expire after a bounded lease.
- A feature can clear only its own request; player quit and module shutdown clear Platinum-owned displays.
- The service only touches display objects created by Platinum. It does not replace unrelated scoreboard or plugin UI.
- `HudModule` attaches a sidebar only when the player is still using the server main scoreboard; an external scoreboard is respected.
- HUD channels and features are independently gated. Player-specific preferences are stored separately from server feature gates.

## Inventory and menu safety

- The main menu access item is bound to its player identity and protected against dropping, hand swapping, clicks and storage.
- Menu click handlers cancel protected inventory changes and recheck the player, page, module availability and capability at click time.
- Tombstone view clicks/drags are blocked; the durable YAML record remains the only item authority.
- Category availability is re-evaluated at click time. A visible icon is never treated as proof that an action remains available.

## Accessibility foundation

- Player interface profiles include Classic, Compact, RPG, Minimal and Accessibility.
- Accessibility profile defaults reduce nameplate and mob-tracker clutter and enable reduced-motion title timing.
- `UIService` reads the profile's reduced-motion setting and removes title fade-in/fade-out animation while retaining readable display time.
- Per-channel player preferences and server feature gates take precedence over the profile defaults.
- Existing profile storage persists the selected interface profile.

## Localization foundation added

- Added `MessageCatalog` with client-locale resolution, English fallback, safe placeholder interpolation and local YAML translation files.
- Bundled default catalogue: `messages/en_us.yml`.
- Additional locale files may be placed under `plugins/platinum-core/messages/` using a safe locale filename such as `fr_fr.yml`. The loader considers at most 32 YAML locale files per startup; invalid individual files are skipped without disabling other locales or the built-in English fallback.
- Catalogue files are limited to 1 MiB and 1,024 messages; individual message values are capped at 512 characters. Symlinked, invalid or oversized files are ignored and the built-in English fallback remains available.
- UI module exposes the catalogue; the category tabs and close-menu action now use localized keys.
- Text is rendered as plain Adventure components, so translation values and placeholders are not interpreted as formatting markup.

## Remaining limits

- The current bundled translation is English only. Other languages require reviewed translation files.
- Most legacy menu labels, command responses, lore and help text have not yet been migrated to catalogue keys.
- Full screen-reader support and alternative interaction modes are constrained by Minecraft's inventory UI and require player acceptance feedback.
- Accessibility settings are source foundations, not proof of usability across Java and Bedrock clients.

## CORE-08 exit status

**UI ownership, inventory safety, accessibility defaults and a reusable localization foundation are present in source.** Existing and new source tests were authored but not run. Full translation coverage and client/runtime acceptance remain pending. No tests/builds were run.
