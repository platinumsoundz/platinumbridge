# PlatinumBridge — Platinum Survival

Platinum Survival is a first-party module inside the standalone PlatinumBridge plugin. It uses the existing Platinum player-profile store and stable Platinum item identities. It has no SmartSurvivalRPG or other gameplay-plugin dependency.

## Implemented foundation

- Persistent thirst (0–100), initialized once and retained across sessions.
- Configurable hydration drain, sprint multiplier, hot-biome multiplier and dehydration damage.
- Clean water potion bottles restore configurable hydration.
- Persistent stamina with a one-second sprint drain, passive recovery and sprint interruption at exhaustion.
- Body-temperature tracking influenced by hot and cold biome categories.
- Armour-based temperature insulation: leather slows cooling in cold biomes; leather, chainmail, iron and gold provide configurable heat insulation, with Netherite offering the strongest heat protection.
- Insulation slows the rate of body-temperature change rather than granting immunity, so players still need to seek suitable shelter and manage exposure.
- Hypothermia and heatstroke threshold effects.
- Bleeding condition from severe damage, periodic damage and severity reduction.
- Fall fractures, broken-arm conditions, sprains and concussion, with movement, weakness or nausea penalties.
- Wound infection with persistent exposure time, escalating severity and configurable periodic damage.
- Food poisoning chance from selected unsafe foods, with nausea and gradual recovery.
- Blood Moon event windows with warnings and temporary Strength/Speed effects on newly spawned hostile mobs.
- Acid Rain event windows during normal rain, with announcements, duration, shelter checks and periodic exposure damage. Damage is applied on the event heartbeat, so stationary exposed players are affected too.
- Leather armour now provides configurable Acid Rain protection per equipped piece (15% by default, capped at 25% per piece). Full leather armour reduces exposure damage by 60% at the default setting; shelter remains the strongest protection.
- Native medical items with stable IDs: bandage, splint, antiseptic, antibiotics and medical kit.
- Configurable native crafting recipes for all five medical supplies (`core.survival.medical-recipes.enabled`).
- Slow natural recovery of sprains, fractures, broken arms and concussions while resting, with configurable per-minute rates.
- Survival menu displays live Blood Moon and Acid Rain status for the player's current world.
- Right-click treatment interactions; supplies are consumed only after successful treatment.
- /platinum survival status displays player survival condition.
- Admin-only /platinum survival give <player> <bandage|splint|antiseptic|antibiotics|kit> [amount] issues test supplies.
- Placeholders include thirst, stamina, temperature, injury/illness indicators and overall survival status.

## Treatment rules

- Bandage clears bleeding.
- Splint clears fracture severity.
- Antiseptic reduces infection severity by one stage.
- Antibiotics clear infection.
- Medical kit clears bleeding and reduces fracture severity by one stage; it also treats sprains and concussion.
- Medical supplies do not consume on an inapplicable treatment.

## Equipment roles and weapon progression

The equipment design is being expanded so lower-tier gear remains useful in specialist situations. Temperature insulation is the first implementation. Planned weapon progression includes a wooden training sword that starts deliberately weak but can develop into a specialist weapon through earned mastery and crafted upgrades. Upgrade paths should provide distinct utility rather than simply letting every low-tier weapon out-damage endgame equipment. No weapon upgrade tree is considered implemented yet.

## Planned expansion

- Food/water contamination, disease outbreaks and fever, plus more detailed infection recovery and immunity.
- Proper shelter quality, exposure calculations and environmental protection equipment.
- Additional event visuals, stronger event phases and dedicated event bossbar/HUD.
- Configurable treatment times, medical station blocks and deeper medical progression.
- More world events: blizzard, heatwave, toxic fog/plague, drought, meteor shower and mob migration.

## Important status

This is an integrated development foundation, not full SmartSurvivalRPG parity and not release-ready. The new Java changes still require successful Java 25/Paper compilation, automated tests and clean-server gameplay testing. Do not deploy to the live server until those checks pass.
