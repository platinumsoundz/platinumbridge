package com.platinum.core.identity;

import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.UUID;

/**
 * Versioned, idempotent message envelope for future durable cross-server state replication.
 * Payloads are opaque to the transport and must be validated by the owning domain service.
 */
public record NetworkStateEnvelope(
        String messageId,
        IdentityKey originServer,
        String aggregateType,
        String aggregateId,
        long revision,
        int schemaVersion,
        String payload,
        long createdAtEpochMillis) {

    public static final int MAXIMUM_PAYLOAD_BYTES = 1_048_576;

    public NetworkStateEnvelope {
        messageId=required(messageId,"messageId",128);
        originServer=Objects.requireNonNull(originServer,"originServer");
        if(originServer.kind()!=IdentityKey.Kind.SERVER)
            throw new IllegalArgumentException("Origin must be a canonical SERVER identity.");
        aggregateType=required(aggregateType,"aggregateType",64).toLowerCase(java.util.Locale.ROOT);
        aggregateId=required(aggregateId,"aggregateId",128);
        if(revision<1L)throw new IllegalArgumentException("Revision must be positive.");
        if(schemaVersion<1)throw new IllegalArgumentException("Schema version must be positive.");
        payload=Objects.requireNonNull(payload,"payload");
        if(payload.getBytes(StandardCharsets.UTF_8).length>MAXIMUM_PAYLOAD_BYTES)
            throw new IllegalArgumentException("Network payload exceeds the 1 MiB limit.");
        if(createdAtEpochMillis<1L)throw new IllegalArgumentException("Creation time must be positive.");
    }

    public static NetworkStateEnvelope create(IdentityKey originServer,String aggregateType,
                                               String aggregateId,long revision,int schemaVersion,
                                               String payload,long now) {
        return new NetworkStateEnvelope(UUID.randomUUID().toString(),originServer,aggregateType,
                aggregateId,revision,schemaVersion,payload,now);
    }

    private static String required(String value,String label,int maximum) {
        if(value==null)throw new IllegalArgumentException(label+" is required.");
        String clean=value.trim();
        if(clean.isBlank()||clean.length()>maximum)
            throw new IllegalArgumentException(label+" must contain 1-"+maximum+" characters.");
        return clean;
    }
}
