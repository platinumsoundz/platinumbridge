# PlatinumBridge Public API v1

**Status:** Source implementation complete; automated verification pending  
**API version:** 1.0  
**Plugin identity:** `Platinum`  
**Compatibility policy:** API major version changes may break compatibility; minor versions add compatible methods/types.

## Discovery

The public facade is registered through Bukkit's `ServicesManager` after PlatinumBridge has completed module startup. Consumers should discover it at runtime rather than reaching into PlatinumBridge implementation classes.

For a required integration, declare `depend: [Platinum]`; for an optional integration, use `softdepend: [Platinum]` and handle the API being unavailable.

Example:

```java
import com.platinum.api.PlatinumApi;
import org.bukkit.Bukkit;
import org.bukkit.plugin.RegisteredServiceProvider;

RegisteredServiceProvider<PlatinumApi> registration =
        Bukkit.getServicesManager().getRegistration(PlatinumApi.class);
PlatinumApi api = registration == null ? null : registration.getProvider();
if (api != null && api.version().major() == 1) {
    api.module("profiles").ifPresent(status ->
            getLogger().info("Profiles module: " + status.state()));
}
```

The public contract lives in `com.platinum.api.PlatinumApi`. The implementation lives in an internal package and is not a supported integration target.

## Supported read-only surface

- API and plugin implementation versions.
- Immutable module status snapshots.
- Immutable feature status snapshots, including owner, state, reason and dependencies.
- Feature-enabled checks.
- Capability checks using the actor's current Bukkit permissions.
- A read-only progression snapshot for the requesting player, or for another player only with `admin.progression.inspect`.

Progression data is returned only when the profile is already loaded. The API never loads, saves or mutates a profile. Call progression lookups on the server thread. Unavailable or inaccessible data returns an empty optional.

## Compatibility and safety

- API version is independent from the JAR/plugin version.
- API v1 is read-only: it exposes no profile setters, economy mutation, teleport, inventory, persistence or admin-action methods.
- Returned lists and records are immutable snapshots, not references to live internal collections.
- Unknown capability IDs fail closed.
- A player's own progression is visible to that player; cross-player progression requires the explicit admin inspection capability.
- The service is unregistered during plugin shutdown. Cached API references return empty/false status data once the plugin is disabled.
- Existing `RewardProvider`, `LevelAPI` and `SkillsAPI` compatibility surfaces remain in place; API v1 does not silently replace or remove them.

## Threading

Use the Bukkit server thread for integration calls that inspect player state, permissions or progression. In particular, `progression(...)` enforces this and throws `IllegalStateException` when called asynchronously.

## Future additions

New read-only snapshots may be added in compatible minor releases. Mutating APIs, economy transactions, event contracts and extension registration require separate design, permission, lifecycle and compatibility review; they are not implied by v1.
