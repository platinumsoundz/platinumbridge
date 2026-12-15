package com.platinum.core.ui;

import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockbukkit.mockbukkit.MockBukkit;
import com.platinum.test.MockBukkitExtension;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockBukkitExtension.class)
class UIServiceTest {

    private JavaPlugin plugin;
    private UIService service;

    @BeforeEach
    void setUp() {
        plugin = MockBukkit.createMockPlugin();
        service = new UIService(plugin);
    }

    @AfterEach
    void tearDown() {
        if (service != null) service.close();
    }

    @Test
    void clearingOneOwnerForOneViewerLeavesOtherOwnersActive() {
        Player player = MockBukkit.getMock().addPlayer();
        assertTrue(service.actionBarOwned(player, "movement", "Dashing", 10, 100));
        assertTrue(service.actionBarOwned(player, "survival", "Thirst", 20, 100));

        service.clearOwned(player, UIChannel.ACTION_BAR, "movement");

        assertEquals(1, service.activeChannels(player.getUniqueId()));
        service.clearOwned(player, UIChannel.ACTION_BAR, "survival");
        assertEquals(0, service.activeChannels(player.getUniqueId()));
    }

    @Test
    void clearingOwnerAcrossViewersRemovesOnlyThatOwner() {
        Player first = MockBukkit.getMock().addPlayer();
        Player second = MockBukkit.getMock().addPlayer();
        assertTrue(service.actionBarOwned(first, "shared-owner", "First", 10, 100));
        assertTrue(service.actionBarOwned(second, "shared-owner", "Second", 10, 100));
        assertTrue(service.actionBarOwned(second, "other-owner", "Keep", 20, 100));

        service.clearOwned(UIChannel.ACTION_BAR, "shared-owner");

        assertEquals(0, service.activeChannels(first.getUniqueId()));
        assertEquals(1, service.activeChannels(second.getUniqueId()));
    }

    @Test
    void featureToggleClearsActiveRequestsOnCoordinatorPass() {
        Player player = MockBukkit.getMock().addPlayer();
        assertTrue(service.actionBarOwned(player, "survival", "Thirst", 10, 100));
        plugin.getConfig().set("core.hud.action-bars.enabled", false);

        MockBukkit.getMock().getScheduler().performTicks(5);

        assertEquals(0, service.activeChannels(player.getUniqueId()));
        assertFalse(service.actionBarOwned(player, "survival", "Thirst", 10, 100));
    }

    @Test
    void bossBarOwnerCanBeRemovedWithoutLeavingAnActiveChannel() {
        Player player = MockBukkit.getMock().addPlayer();
        assertTrue(service.bossBarOwned(player, "boss-phase", "Phase two", 0.5,
                BarColor.PURPLE, BarStyle.SOLID, 20, 100));
        assertEquals(1, service.activeChannels(player.getUniqueId()));

        service.clearOwned(player, UIChannel.BOSS_BAR, "boss-phase");

        assertEquals(0, service.activeChannels(player.getUniqueId()));
    }

    @Test
    void legacyCompatibilityEntryPointUsesReservedOwnerAndCanBeCleared() {
        Player player = MockBukkit.getMock().addPlayer();
        assertTrue(service.actionBar(player, "Legacy display", 5, 100));
        assertEquals(1, service.activeChannels(player.getUniqueId()));

        service.clearOwned(player, UIChannel.ACTION_BAR, "legacy");

        assertEquals(0, service.activeChannels(player.getUniqueId()));
    }

    @Test
    void titleOwnerCanBeClearedWithoutAffectingOtherTitleOwners() {
        Player player = MockBukkit.getMock().addPlayer();
        assertTrue(service.titleOwned(player, "event", "Event", "Begins", 10, 100));
        assertTrue(service.titleOwned(player, "boss", "Boss", "Phase one", 20, 100));

        service.clearOwned(player, UIChannel.TITLE, "boss");

        assertEquals(1, service.activeChannels(player.getUniqueId()));
        service.clearOwned(player, UIChannel.TITLE, "event");
        assertEquals(0, service.activeChannels(player.getUniqueId()));
    }

    @Test
    void expiredServiceRequestIsRemovedOnTheNextCoordinatorPass() throws InterruptedException {
        Player player = MockBukkit.getMock().addPlayer();
        assertTrue(service.actionBarOwned(player, "short-lived", "Brief", 10, 1));

        Thread.sleep(100);
        MockBukkit.getMock().getScheduler().performTicks(5);

        assertEquals(0, service.activeChannels(player.getUniqueId()));
    }

    @Test
    void disabledBossBarArbitrationReplacesThePreviousOwnerEvenAtCapacity() {
        Player player = MockBukkit.getMock().addPlayer();
        for (int i = 0; i < 32; i++) {
            assertTrue(service.bossBarOwned(player, "owner-" + i, "Boss " + i, 1.0,
                    BarColor.BLUE, BarStyle.SOLID, 10, 100));
        }
        plugin.getConfig().set("core.hud.boss-bars.arbitration", false);

        assertTrue(service.bossBarOwned(player, "replacement", "Replacement", 1.0,
                BarColor.PURPLE, BarStyle.SOLID, 10, 100));
        assertEquals(1, service.activeChannels(player.getUniqueId()));
    }

    @Test
    void closeCancelsAllOwnedTransientChannelsAndRejectsFurtherRequests() {
        Player player = MockBukkit.getMock().addPlayer();
        assertTrue(service.actionBarOwned(player, "a", "Action", 10, 100));
        assertTrue(service.titleOwned(player, "t", "Title", "Subtitle", 10, 100));
        assertTrue(service.bossBarOwned(player, "b", "Boss", 1.0,
                BarColor.BLUE, BarStyle.SOLID, 10, 100));

        service.close();

        assertEquals(0, service.activeChannels(player.getUniqueId()));
        assertFalse(service.actionBarOwned(player, "after-close", "No", 10, 100));
    }
}
