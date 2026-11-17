package com.platinum.core.population;

import org.junit.jupiter.api.Test;

import com.platinum.core.security.CapabilityService;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class PopulationActionRegistryTest {
    private static PopulationNpcIdentity npc(PopulationNpcIdentity.Role role) {
        return new PopulationNpcIdentity(UUID.randomUUID(), role, "town", "Resident",
                new PopulationNpcIdentity.Home("minecraft:overworld", 0, 64, 0));
    }

    private static PopulationActionDefinition definition(PopulationActionHandler handler,
                                                         boolean ownerOnly,
                                                         boolean mutatesWorld) {
        return new PopulationActionDefinition("guide.info",
                "platinum.population.action.guide.info",
                Set.of(PopulationNpcIdentity.Role.FRIENDLY),
                ownerOnly, mutatesWorld, handler);
    }

    @Test
    void actionsCannotRunUntilFrozenAndDuplicateIdsAreRejected() {
        PopulationActionRegistry registry = new PopulationActionRegistry();
        registry.register(definition(context -> new PopulationActionResult(
                PopulationActionResult.Status.SUCCESS, "Hello"), false, false));
        var context = new PopulationActionContext(UUID.randomUUID(), npc(
                PopulationNpcIdentity.Role.FRIENDLY), null, false, false);

        assertEquals(PopulationActionResult.Status.DENIED,
                registry.execute("guide.info", context, (id, permission) -> true).status());
        assertThrows(IllegalStateException.class,
                () -> registry.register(definition(ctx -> new PopulationActionResult(
                        PopulationActionResult.Status.SUCCESS, "Duplicate"), false, false)));
        registry.freeze();
        assertTrue(registry.isFrozen());
    }

    @Test
    void enforcesPermissionRoleOwnerAndProtectionBeforeHandler() {
        PopulationActionRegistry registry = new PopulationActionRegistry();
        AtomicInteger calls = new AtomicInteger();
        registry.register(definition(context -> {
            calls.incrementAndGet();
            return new PopulationActionResult(PopulationActionResult.Status.SUCCESS, "Done");
        }, true, true));
        registry.freeze();

        UUID owner = UUID.randomUUID();
        PopulationActionContext wrongRole = new PopulationActionContext(owner,
                npc(PopulationNpcIdentity.Role.HOSTILE), owner, false, false);
        PopulationActionContext notOwner = new PopulationActionContext(UUID.randomUUID(),
                npc(PopulationNpcIdentity.Role.FRIENDLY), owner, false, false);
        PopulationActionContext safeZone = new PopulationActionContext(owner,
                npc(PopulationNpcIdentity.Role.FRIENDLY), owner, true, false);

        assertEquals(PopulationActionResult.Status.DENIED,
                registry.execute("guide.info", wrongRole, (id, permission) -> true).status());
        assertEquals(PopulationActionResult.Status.DENIED,
                registry.execute("guide.info", notOwner, (id, permission) -> true).status());
        assertEquals(PopulationActionResult.Status.DENIED,
                registry.execute("guide.info", safeZone, (id, permission) -> true).status());
        assertEquals(0, calls.get());
    }

    @Test
    void permissionFailureAndHandlerExceptionFailClosed() {
        PopulationActionRegistry registry = new PopulationActionRegistry();
        registry.register(definition(context -> {
            throw new IllegalStateException("private details");
        }, false, false));
        registry.freeze();
        PopulationActionContext context = new PopulationActionContext(UUID.randomUUID(),
                npc(PopulationNpcIdentity.Role.FRIENDLY), null, false, false);

        assertEquals(PopulationActionResult.Status.DENIED,
                registry.execute("guide.info", context, (id, permission) -> false).status());
        PopulationActionResult failed = registry.execute("guide.info", context, (id, permission) -> true);
        assertEquals(PopulationActionResult.Status.FAILED, failed.status());
        assertFalse(failed.message().contains("private details"));
    }

    @Test
    void rejectsMismatchedPermissionAndNullActionResults() {
        assertThrows(IllegalArgumentException.class, () -> new PopulationActionDefinition(
                "guide.info", "platinum.population.action.admin.reload",
                Set.of(PopulationNpcIdentity.Role.FRIENDLY), false, false,
                context -> new PopulationActionResult(PopulationActionResult.Status.SUCCESS, "Done")));

        PopulationActionRegistry registry = new PopulationActionRegistry();
        registry.register(definition(context -> null, false, false));
        registry.freeze();
        PopulationActionContext context = new PopulationActionContext(UUID.randomUUID(),
                npc(PopulationNpcIdentity.Role.FRIENDLY), null, false, false);
        assertEquals(PopulationActionResult.Status.FAILED,
                registry.execute("guide.info", context, (id, permission) -> true).status());
    }

    @Test
    void everyBuiltInNpcActionMapsToARegisteredCapability() {
        PopulationActionRegistry registry = new PopulationActionRegistry();
        PopulationBuiltInActions.registerGuideActions(registry);
        PopulationBuiltInActions.registerQuestActions(registry, null);
        PopulationBuiltInActions.registerEconomyActions(registry, null);
        PopulationBuiltInActions.registerRecruitmentActions(registry, null);
        PopulationBuiltInActions.registerRescueActions(registry, null);
        registry.freeze();

        CapabilityService capabilities = CapabilityService.standard();
        assertEquals(29, registry.snapshot().size(), "Update this baseline when built-in actions change.");
        for (PopulationActionDefinition action : registry.snapshot().values()) {
            String capabilityId = "population.action." + action.actionId();
            CapabilityService.Capability capability = capabilities.find(capabilityId);
            assertNotNull(capability, action.actionId() + " has no registered capability.");
            assertEquals(action.permission(), capability.permission(),
                    action.actionId() + " permission differs from its capability mapping.");
        }
    }
}
