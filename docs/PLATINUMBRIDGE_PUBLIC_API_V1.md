# PlatinumBridge Public API v1.1

**Status:** Source implementation complete; automated verification pending  
**API version:** 1.1  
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

New read-only snapshots and additive Bukkit domain events may be added in compatible minor releases. Mutating APIs, economy transactions, event contracts and extension registration require separate design, permission, lifecycle and compatibility review; they are not implied by v1.


## Bukkit domain events (V2-04D)

Public event classes are in `com.platinum.api.event` and use Bukkit's standard `PluginManager.registerEvents(...)` listener registration.

| Event | Timing | Cancellable |
|---|---|---|
| `PlatinumAbilityPreActivateEvent` | After built-in checks, immediately before ability execution | Yes |
| `PlatinumAbilityActivatedEvent` | After ability action succeeds and its cooldown is applied | No |
| `PlatinumQuestCompletedEvent` | After the quest reward transaction commits | No |
| `PlatinumChallengeCompletedEvent` | After the challenge reward transaction commits | No |
| `PlatinumBossDefeatedEvent` | After the shared encounter ledger commits a boss defeat; includes immutable entity/world/contribution snapshot | No |

All five are synchronous server-thread events. A cancelled pre-activation prevents the ability action and returns `AbilityResult.CANCELLED`. Ability permissions, progression unlocks, player availability and use requirements are rechecked after listeners run. Post-commit completion events are notifications only: they cannot cancel, reverse or repeat rewards. Event listeners should remain fast and must not perform blocking network or file work.


For a complete third-party extension walkthrough and sample plugin, see [Extension Developer Guide](EXTENSION_DEVELOPER_GUIDE.md) and [the standalone example](../examples/platinumbridge-extension/README.md).
