package com.platinum.core.explorer;

/** Fail-closed protection boundary. Unknown protection state must return false. */
@FunctionalInterface
public interface DiscoveryProtection<T> {
    boolean mayInspect(T chunk);

    /** Safe default until a real protection provider has been verified. */
    static <T> DiscoveryProtection<T> denyAll() {
        return chunk -> false;
    }
}
