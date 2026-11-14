package com.platinum.core.security;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class CapabilityPermissionCoverageTest {

    @Test
    void everyDeclaredPermissionIsMappedToAFirstPartyCapabilityOrCompositeModeratorRole() {
        CapabilityService service = CapabilityService.standard();
        Set<String> mapped = service.capabilities().values().stream()
                .map(CapabilityService.Capability::permission)
                .collect(Collectors.toUnmodifiableSet());

        try (InputStream input = getClass().getClassLoader().getResourceAsStream("plugin.yml")) {
            assertNotNull(input, "plugin.yml must be available as a test resource");
            YamlConfiguration descriptor = new YamlConfiguration();
            descriptor.options().pathSeparator('/');
            descriptor.load(new InputStreamReader(input, StandardCharsets.UTF_8));
            ConfigurationSection permissions = descriptor.getConfigurationSection("permissions");
            assertNotNull(permissions, "plugin.yml must declare its permission catalogue");

            for (String permission : permissions.getKeys(false)) {
                if ("platinum.moderator".equals(permission)) continue;
                assertTrue(mapped.contains(permission),
                        "Declared permission has no named capability mapping: " + permission);
            }

            ConfigurationSection moderatorRole = permissions.getConfigurationSection("platinum.moderator");
            assertNotNull(moderatorRole, "Moderator role must remain an explicit composite permission");
            ConfigurationSection moderatorChildren = moderatorRole.getConfigurationSection("children");
            assertNotNull(moderatorChildren, "Moderator role must declare child permissions");
            for (String child : moderatorChildren.getKeys(false)) {
                assertTrue(mapped.contains(child),
                        "Moderator child permission has no named capability mapping: " + child);
            }
        } catch (java.io.IOException | InvalidConfigurationException failure) {
            fail("Could not read plugin.yml permission catalogue", failure);
        }
    }

    @Test
    void everyBuiltInPopulationActionPermissionHasAnExplicitCapability() {
        CapabilityService service = CapabilityService.standard();
        for (String action : java.util.List.of(
                "guide.welcome", "guide.quests", "guide.exploration", "guide.dungeons",
                "companion.recruit.wolf", "companion.recruit.horse", "quest.board",
                "banker.balance", "quest.accept.gather_wood", "quest.accept.monster_hunter",
                "quest.accept.angler", "quest.accept.mine_ore", "quest.accept.craft_item",
                "quest.accept.explore_biome", "quest.accept.complete_dungeon",
                "quest.accept.event_participant", "quest.accept.interact_npc",
                "quest.accept.survive_night", "quest.accept.archaeology",
                "quest.accept.treasure_hunter", "quest.accept.deliver_item",
                "companion.rescue.begin.wolf", "companion.rescue.claim.wolf",
                "companion.rescue.begin.cat", "companion.rescue.claim.cat",
                "companion.rescue.begin.horse", "companion.rescue.claim.horse",
                "companion.rescue.begin.parrot", "companion.rescue.claim.parrot")) {
            assertNotNull(service.find("population.action." + action), action);
        }
    }
}
