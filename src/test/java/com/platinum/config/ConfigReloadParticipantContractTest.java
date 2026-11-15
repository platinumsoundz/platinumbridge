package com.platinum.config;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class ConfigReloadParticipantContractTest {
    @Test
    void prepareIsSideEffectFreeAndPreparedChangeCanApplyVerifyAndRollback() throws Exception {
        AtomicInteger activeInterval = new AtomicInteger(20);
        ConfigReloadParticipant participant = new ConfigReloadParticipant() {
            @Override public String participantId() { return "hud-refresh"; }
            @Override public boolean owns(String path) {
                return "core.hud.update-interval-ticks".equals(path);
            }
            @Override public PreparedChange prepare(org.bukkit.configuration.ConfigurationSection current,
                                                    org.bukkit.configuration.ConfigurationSection candidate,
                                                    Set<String> changedPaths) {
                int previous = current.getInt("core.hud.update-interval-ticks", 20);
                int next = candidate.getInt("core.hud.update-interval-ticks", 20);
                return new PreparedChange() {
                    @Override public void apply() { activeInterval.set(next); }
                    @Override public void rollback() { activeInterval.set(previous); }
                    @Override public boolean verify() { return activeInterval.get() == next; }
                };
            }
        };
        YamlConfiguration current = new YamlConfiguration();
        current.set("core.hud.update-interval-ticks", 20);
        YamlConfiguration candidate = new YamlConfiguration();
        candidate.set("core.hud.update-interval-ticks", 40);

        var prepared = participant.prepare(current, candidate,
                Set.of("core.hud.update-interval-ticks"));

        assertEquals(20, activeInterval.get(), "prepare must not mutate live service state");
        prepared.apply();
        assertEquals(40, activeInterval.get());
        assertTrue(prepared.verify());
        prepared.rollback();
        assertEquals(20, activeInterval.get());
    }

    @Test
    void serviceParticipantMustDeclareItsOwnedPath() {
        ConfigReloadParticipant participant = new ConfigReloadParticipant() {
            @Override public String participantId() { return "hud-refresh"; }
            @Override public boolean owns(String path) {
                return "core.hud.update-interval-ticks".equals(path);
            }
            @Override public PreparedChange prepare(org.bukkit.configuration.ConfigurationSection current,
                                                    org.bukkit.configuration.ConfigurationSection candidate,
                                                    Set<String> changedPaths) {
                return new PreparedChange() {
                    @Override public void apply() { }
                    @Override public void rollback() { }
                    @Override public boolean verify() { return true; }
                };
            }
        };
        assertTrue(participant.owns("core.hud.update-interval-ticks"));
        assertFalse(participant.owns("core.hud.enabled"));
    }
}
