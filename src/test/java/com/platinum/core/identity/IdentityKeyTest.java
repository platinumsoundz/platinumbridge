package com.platinum.core.identity;

import com.platinum.core.content.ContentId;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class IdentityKeyTest {
    private static final UUID PLAYER = UUID.fromString("d9f6f25d-2f52-4fd1-a89d-cb23a9b7c0e1");

    @Test
    void createsAndParsesTypedDomainIdentities() {
        assertEquals(IdentityKey.player(PLAYER),
                IdentityKey.parse("player:" + PLAYER.toString().toUpperCase(java.util.Locale.ROOT)));
        assertEquals(IdentityKey.content(new ContentId("platinum", "sword")),
                IdentityKey.parse("content:platinum:sword"));
        assertEquals(IdentityKey.item("weapon.platinum_sword"),
                IdentityKey.parse("item:WEAPON.PLATINUM_SWORD"));
        assertEquals(IdentityKey.world("minecraft:overworld"),
                IdentityKey.parse("world:MINECRAFT:OVERWORLD"));
    }

    @Test
    void distinguishesContentDefinitionsFromInstances() {
        IdentityKey definition = IdentityKey.content(new ContentId("platinum", "wolf"));
        IdentityKey instance = IdentityKey.contentInstance(PLAYER);
        assertNotEquals(definition, instance);
        assertEquals("content-instance:" + PLAYER, instance.toString());
    }

    @Test
    void supportsFutureServerScopedPlayerIdentityWithoutPretendingClientPlatformIsServerIdentity() {
        IdentityKey server = IdentityKey.server("survival-eu");
        IdentityKey networkPlayer = IdentityKey.networkPlayer("survival-eu", PLAYER);
        assertEquals("server:survival-eu", server.toString());
        assertEquals("network-player:survival-eu/" + PLAYER, networkPlayer.toString());
        assertEquals(networkPlayer, IdentityKey.parse(networkPlayer.toString()));
    }

    @Test
    void rejectsMalformedOrAmbiguousIdentities() {
        assertThrows(IllegalArgumentException.class, () -> IdentityKey.parse("unknown:value"));
        assertThrows(IllegalArgumentException.class, () -> IdentityKey.parse("player:not-a-uuid"));
        assertThrows(IllegalArgumentException.class, () -> IdentityKey.item("../item"));
        assertThrows(IllegalArgumentException.class, () -> IdentityKey.parse("network-player:server/not-a-uuid"));
        assertThrows(IllegalArgumentException.class, () -> IdentityKey.world(" "));
    }
}
