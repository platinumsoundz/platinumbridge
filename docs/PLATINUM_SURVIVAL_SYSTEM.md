# Platinum Survival system

Platinum Survival is a first-party module inside the standalone PlatinumBridge plugin. It uses the existing Platinum player-profile store and has no SmartSurvivalRPG or other gameplay-plugin dependency.

## Implemented foundation
- Persistent thirst value (0–100), initialized once so a genuinely dehydrated player is not reset on reconnect.
- Configurable thirst drain, sprint multiplier, heat-biome multiplier and dehydration damage.
- Persistent body-temperature tracking influenced by hot and cold biome categories.
- Bleeding condition with configurable injury threshold/chance, periodic damage and severity reduction.
- Fall-fracture condition with configurable threshold/chance and a movement penalty.
- Wound infection state and player warnings.
- Blood Moon windows with announcements and temporary Strength/Speed effects on newly spawned hostile mobs.
- Acid Rain windows during normal rain, with shelter-sensitive exposure damage.
- Independent module toggle and configurable event/condition values.

## Planned expansion
The architecture and profile keys are reserved for stamina, food poisoning, hypothermia, heatstroke, sprains, concussion and other conditions. The next implementation pass should add native bandages, splints, antiseptic, antibiotics, medical kits, clean/contaminated water, treatment interactions, natural recovery, a survival HUD/status menu, and event-specific visuals and balancing.

Additional world events planned: blizzards, heatwaves, toxic fog/plague, drought, meteor showers and mob migration.

## Important status
This is an initial integrated implementation, not full SmartSurvivalRPG parity and not yet release-ready. Medical item treatment, safe-water drinking, advanced illness progression, stamina gameplay, complete temperature effects, event visuals, automated tests and successful Java 25/Paper CI verification remain outstanding. Do not deploy to the live server until the build and clean-server test pass.
