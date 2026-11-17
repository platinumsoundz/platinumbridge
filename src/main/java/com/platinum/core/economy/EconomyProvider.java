package com.platinum.core.economy;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Adapter contract for an authoritative balance provider.
 * Implementations must reject invalid amounts and must not silently round.
 */
public interface EconomyProvider {
    String id();
    BigDecimal balance(UUID accountId);
    boolean deposit(UUID accountId, BigDecimal amount, String reason);
    boolean withdraw(UUID accountId, BigDecimal amount, String reason);
}
