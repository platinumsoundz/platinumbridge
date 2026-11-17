# PlatinumBridge example extension

This is a separate example plugin, not part of the PlatinumBridge runtime JAR.

## Requirements

- Java 25
- Gradle
- Paper API 26.1.2
- A copy of the PlatinumBridge JAR for compile-time API types

## Build

1. Copy the built PlatinumBridge JAR to `libs/PlatinumBridge.jar`.
2. From this directory, run `gradle build`.
3. The example plugin JAR is created under `build/libs/`.

The PlatinumBridge JAR is compile-only; do not shade or bundle it inside the example plugin. On a server, install both plugins in the normal `plugins` directory. The example uses `softdepend: [Platinum]` and safely disables itself if the public service is unavailable.

## What it demonstrates

- Runtime discovery through Bukkit `ServicesManager`.
- API major-version compatibility checking.
- Read-only module status access.
- Cancelling an ability through `PlatinumAbilityPreActivateEvent`.
- Observing successful ability and committed quest events.

The example does not access PlatinumBridge internal classes or mutate player profiles/economy data.
