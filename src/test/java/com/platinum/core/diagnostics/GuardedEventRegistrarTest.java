package com.platinum.core.diagnostics;

import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GuardedEventRegistrarTest {

    private static class ParentEvent extends Event {
        private static final HandlerList HANDLERS = new HandlerList();

        @Override
        public HandlerList getHandlers() {
            return HANDLERS;
        }
    }

    private static final class ChildEvent extends ParentEvent { }

    @Test
    void acceptsParentHandlersForChildEvents() {
        assertTrue(GuardedEventRegistrar.isCompatibleEvent(ParentEvent.class, new ChildEvent()));
    }

    @Test
    void doesNotSendParentEventsToMoreSpecificChildHandlers() {
        assertFalse(GuardedEventRegistrar.isCompatibleEvent(ChildEvent.class, new ParentEvent()));
    }

    @Test
    void rejectsNullEventInputsSafely() {
        assertFalse(GuardedEventRegistrar.isCompatibleEvent(ParentEvent.class, null));
    }
}
