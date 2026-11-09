package com.platinum.core.platform;

import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Provider-neutral client platform resolver.
 *
 * <p>Without an installed and reachable integration, players resolve to
 * UNKNOWN. This is intentional: a Java server behind a managed proxy cannot
 * safely infer Bedrock identity from usernames or naming prefixes.</p>
 */
public final class ClientPlatformService {

    private final List<PlatformIdentityProvider> providers = new CopyOnWriteArrayList<>();

    public void registerProvider(PlatformIdentityProvider provider) {
        Objects.requireNonNull(provider, "provider");
        String id = requireProviderId(provider.providerId());
        boolean duplicate = providers.stream()
                .anyMatch(existing -> existing.providerId().equalsIgnoreCase(id));
        if (duplicate) {
            throw new IllegalArgumentException("Duplicate platform provider: " + id);
        }
        providers.add(provider);
    }

    public ClientPlatform resolve(UUID playerId) {
        Objects.requireNonNull(playerId, "playerId");
        for (PlatformIdentityProvider provider : providers) {
            try {
                var result = provider.resolve(playerId);
                if (result != null && result.isPresent()
                        && result.get() != ClientPlatform.UNKNOWN) {
                    return result.get();
                }
            } catch (RuntimeException ignored) {
                // One optional integration must not break ordinary gameplay.
            }
        }
        return ClientPlatform.UNKNOWN;
    }

    public List<String> providerIds() {
        return providers.stream().map(PlatformIdentityProvider::providerId).toList();
    }

    private static String requireProviderId(String id) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Platform provider ID cannot be blank");
        }
        return id.trim();
    }
}
