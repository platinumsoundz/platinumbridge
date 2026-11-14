package com.platinum.core.identity;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class NetworkStateEnvelopeTest {
    @Test
    void createsVersionedEnvelopeWithCanonicalServerOrigin() {
        var envelope=NetworkStateEnvelope.create(
                IdentityKey.server("guild-east"),"guild","group-123",4L,1,"{}",1_800_000_000_000L);

        assertEquals("server:guild-east",envelope.originServer().toString());
        assertEquals("guild",envelope.aggregateType());
        assertEquals(4L,envelope.revision());
        assertEquals(1,envelope.schemaVersion());
        assertFalse(envelope.messageId().isBlank());
    }

    @Test
    void rejectsWrongOriginKindAndInvalidRevision() {
        assertThrows(IllegalArgumentException.class,()->new NetworkStateEnvelope(
                "message-1",IdentityKey.player(java.util.UUID.randomUUID()),"guild","g1",1L,1,"{}",1L));
        assertThrows(IllegalArgumentException.class,()->new NetworkStateEnvelope(
                "message-1",IdentityKey.server("guild-east"),"guild","g1",0L,1,"{}",1L));
    }

    @Test
    void rejectsOversizedPayload() {
        String payload="x".repeat(NetworkStateEnvelope.MAXIMUM_PAYLOAD_BYTES+1);
        assertThrows(IllegalArgumentException.class,()->new NetworkStateEnvelope(
                "message-1",IdentityKey.server("guild-east"),"guild","g1",1L,1,payload,1L));
    }
}
