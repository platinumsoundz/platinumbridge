package com.platinum.core.identity;

import java.util.List;

/**
 * Adapter-neutral durable at-least-once transport contract.
 * Implementations must retain unacknowledged messages across restart and preserve message IDs.
 * Consumers must deduplicate by messageId and enforce aggregate revision ordering.
 */
public interface NetworkStateTransport {
    boolean isReady();

    /** Persist a message for delivery. False means it was not accepted durably. */
    boolean publish(NetworkStateEnvelope envelope);

    /** Return at most maximumMessages oldest unacknowledged messages. */
    List<NetworkStateEnvelope> receive(int maximumMessages);

    /** Acknowledge only after the owning domain store has durably committed the message. */
    boolean acknowledge(String messageId);
}
