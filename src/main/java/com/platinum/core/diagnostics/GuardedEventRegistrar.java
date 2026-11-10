package com.platinum.core.diagnostics;

import org.bukkit.event.Event;
import org.bukkit.event.EventException;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.EventExecutor;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.HashSet;
import java.util.Set;

/**
 * Registers listener methods individually. A broken handler is isolated from
 * unrelated handlers, and a handler that fails repeatedly is circuit-broken.
 */
public final class GuardedEventRegistrar {
    public static final int DEFAULT_FAILURE_THRESHOLD = 3;

    private GuardedEventRegistrar() { }

    public static int register(PluginManager manager, Listener listener, Plugin plugin,
                               DiagnosticService diagnostics, String system) {
        Objects.requireNonNull(manager, "manager");
        Objects.requireNonNull(listener, "listener");
        Objects.requireNonNull(plugin, "plugin");
        Objects.requireNonNull(diagnostics, "diagnostics");

        List<Method> handlers = new ArrayList<>();
        Set<String> signatures = new HashSet<>();
        for (Class<?> type = listener.getClass(); type != null && type != Object.class;
             type = type.getSuperclass()) {
            for (Method method : type.getDeclaredMethods()) {
                if (!method.isAnnotationPresent(EventHandler.class) || method.isBridge() || method.isSynthetic()) continue;
                String signature = method.getName() + java.util.Arrays.toString(method.getParameterTypes());
                if (signatures.add(signature)) handlers.add(method);
            }
        }
        handlers.sort(Comparator.comparing(Method::getName)
                .thenComparing(method -> method.getDeclaringClass().getName()));

        int registered = 0;
        for (Method method : handlers) {
            EventHandler annotation = method.getAnnotation(EventHandler.class);
            if (!Modifier.isPublic(method.getModifiers()) || method.getParameterCount() != 1
                    || !Event.class.isAssignableFrom(method.getParameterTypes()[0])
                    || method.getReturnType() != void.class) {
                diagnostics.record(DiagnosticSeverity.ERROR, system, DiagnosticPhase.BOOTSTRAP,
                        "Skipped invalid event handler signature: " + method.getName(), null);
                continue;
            }

            try {
                if (!method.trySetAccessible()) {
                    diagnostics.record(DiagnosticSeverity.ERROR, system, DiagnosticPhase.BOOTSTRAP,
                            "Event handler is not accessible and was skipped: " + method.getName(), null);
                    continue;
                }
            } catch (RuntimeException accessFailure) {
                diagnostics.record(DiagnosticSeverity.ERROR, system, DiagnosticPhase.BOOTSTRAP,
                        "Could not make event handler accessible: " + method.getName(), accessFailure);
                continue;
            }

            @SuppressWarnings("unchecked")
            Class<? extends Event> eventType =
                    (Class<? extends Event>) method.getParameterTypes()[0];
            HandlerFailureTracker tracker = new HandlerFailureTracker(DEFAULT_FAILURE_THRESHOLD);
            EventExecutor executor = (ignored, event) -> {
                // Bukkit/Paper event subclasses can share a HandlerList with a parent event.
                // Match Bukkit's normal listener behaviour: a handler must only receive
                // instances of the exact event class (or one of its subclasses).
                if (!isCompatibleEvent(eventType, event)) return;
                invokeSafely(listener, method, event, tracker, diagnostics, system);
            };

            try {
                manager.registerEvent(eventType, listener, annotation.priority(), executor,
                        plugin, annotation.ignoreCancelled());
                registered++;
            } catch (RuntimeException | LinkageError failure) {
                diagnostics.record(DiagnosticSeverity.ERROR, system, DiagnosticPhase.BOOTSTRAP,
                        "Could not register event handler " + method.getName() + ".", failure);
            }
        }

        diagnostics.record(registered == handlers.size() ? DiagnosticSeverity.INFO
                        : DiagnosticSeverity.WARNING,
                system, DiagnosticPhase.BOOTSTRAP,
                "Guarded event registration completed: " + registered + " of "
                        + handlers.size() + " handler(s) registered.", null);
        return registered;
    }

    static boolean isCompatibleEvent(Class<? extends Event> eventType, Event event) {
        return eventType != null && event != null && eventType.isInstance(event);
    }

    private static void invokeSafely(Listener listener, Method method, Event event,
                                     HandlerFailureTracker tracker, DiagnosticService diagnostics,
                                     String system) throws EventException {
        if (tracker.disabled()) return;
        try {
            method.invoke(listener, event);
            tracker.recordSuccess();
        } catch (InvocationTargetException invocationFailure) {
            Throwable failure = invocationFailure.getCause() == null
                    ? invocationFailure : invocationFailure.getCause();
            boolean disabled = tracker.recordFailure();
            diagnostics.record(DiagnosticSeverity.ERROR, system, DiagnosticPhase.RUNTIME,
                    "Event handler " + method.getName() + " failed (consecutive failures: "
                            + tracker.consecutiveFailures() + ").", failure);
            if (disabled) {
                diagnostics.record(DiagnosticSeverity.CRITICAL, system, DiagnosticPhase.RECOVERY,
                        "Event handler " + method.getName()
                                + " was isolated after repeated consecutive failures.", failure);
            }
        } catch (IllegalAccessException | RuntimeException | LinkageError failure) {
            boolean disabled = tracker.recordFailure();
            diagnostics.record(DiagnosticSeverity.ERROR, system, DiagnosticPhase.RUNTIME,
                    "Could not invoke event handler " + method.getName() + ".", failure);
            if (disabled) {
                diagnostics.record(DiagnosticSeverity.CRITICAL, system, DiagnosticPhase.RECOVERY,
                        "Event handler " + method.getName()
                                + " was isolated after repeated invocation failures.", failure);
            }
        }
    }
}
