package com.platinum.core.platform;

import java.util.Optional;
import java.util.UUID;

/**
 * Optional integration point for a proxy or server platform detector.
 *
 * <p>The core plugin deliberately has no compile-time Geyser/Floodgate
 * dependency. An integration can implement this interface when the host
 * exposes a supported API. Empty means that the provider cannot identify
 * this player; it must not guess.</p>
 */
public interface PlatformIdentityProvider {

    /** Stable diagnostic identifier, such as "geyser" or "floodgate". */
    String providerId();

    /** Returns the detected platform, or empty when this provider has no answer. */
    Optional<ClientPlatform> resolve(UUID playerId);
}
