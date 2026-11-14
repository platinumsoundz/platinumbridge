package com.platinum.core.identity;

/**
 * Optional globally serialized transaction authority.
 * It is deliberately separate from message transport: a queue alone cannot make
 * economy transfers or other multi-record operations atomic across servers.
 */
public interface NetworkTransactionAuthority {
    enum Status { RESERVED, ALREADY_COMMITTED, CONFLICT, UNAVAILABLE }

    record Reservation(Status status,String authorityId) {
        public Reservation {
            if(status==null)throw new IllegalArgumentException("Reservation status is required.");
            authorityId=authorityId==null?"":authorityId.trim();
        }
    }

    boolean isAvailable();

    /** Reserve a globally unique operation ID before any local balance mutation. */
    Reservation reserve(String transactionId,String operationType,String canonicalPayload);

    /** Commit a previously reserved operation after every required durable write succeeds. */
    boolean commit(String transactionId);

    /** Release a reservation only when no side effect has been committed. */
    boolean abort(String transactionId);
}
