# PlatinumBridge V2-08 B38 — defensive category-menu routing (2026-11-13)

## Change

Updated `src/main/java/com/platinum/menu/PlatinumMenu.java` so category entries are rechecked against current module, configuration and permission state when clicked.

The check runs immediately before category navigation. If an entry has become unavailable since the menu was opened, the player receives a short explanation and remains on the same category page. This avoids routing the player into an unavailable destination or unexpectedly sending them back to the main menu.

## Coverage

The click-time check covers the greyable category entries in:

- Player & Profile: Character Build, Sleeve Collection, Survival & Health.
- Skills & Progression: Skills, Platinum Progress, Leaderboards.
- World & Adventure: Adventure, Quest Board, World Atlas, Property, Return to Spawn and Movement.
- Community: Community Hub and both trading entries.
- Economy & Trading: Server Shop, Player Marketplace and Platinum Forge.
- Settings & Help: HUD settings and VIP Ender Chest, including its permission and configuration gate.
- Developer & Admin: developer/admin capability checks for the restricted destinations.

Back navigation and always-available handbook navigation are unaffected. Existing destination-level validation remains in place as defence in depth. The check uses the current registry/configuration/permission values at click time rather than trusting the inventory's appearance when it was created.

## Important limits

- This is a targeted menu-routing correction, not a general rewrite of every inventory in PlatinumBridge.
- It does not replace checks inside destination handlers or service methods.
- The main-menu and category-menu icons are still a visual snapshot; a state change after opening is handled when clicked.
- No claim is made that the source compiles or that runtime behavior has passed testing. The owner has reserved builds and tests for the consolidated verification window.

## Verification status

- Source edit committed to the working branch.
- File fetched again after the write to confirm the resulting content.
- No Gradle/build/test/CI/Paper runtime/Java or Bedrock client tests were run.
- No permissions, configuration, plugin descriptor, player data or live server were changed.
- No merge, release or deployment was performed.

## Next

Add focused tests for the category availability decision where the existing test architecture permits, then keep the B29 transaction lifecycle as the major safety blocker. Run all builds and tests only during the owner's consolidated verification window.
