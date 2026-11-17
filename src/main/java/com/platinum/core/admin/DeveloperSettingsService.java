package com.platinum.core.admin;

import com.platinum.core.audit.AuditLogService;
import com.platinum.core.diagnostics.DiagnosticPhase;
import com.platinum.core.diagnostics.DiagnosticService;
import com.platinum.core.diagnostics.DiagnosticSeverity;
import com.platinum.core.security.CapabilityService;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Typed allowlist for Developer Mode settings. Settings must be registered
 * by code; callers cannot write arbitrary config paths or unvalidated values.
 */
public final class DeveloperSettingsService {

    private static final long CONFIRMATION_WINDOW_NANOS = Duration.ofSeconds(30).toNanos();

    private final Map<String, RegisteredSetting<?>> settings = new HashMap<>();
    private final Map<UUID, PendingChange> confirmations = new HashMap<>();
    private final AuditLogService audit;
    private final DiagnosticService diagnostics;
    private final CapabilityService capabilities;

    public DeveloperSettingsService(AuditLogService audit) { this(audit, null, null); }

    public DeveloperSettingsService(AuditLogService audit, DiagnosticService diagnostics) {
        this(audit, diagnostics, null);
    }

    public DeveloperSettingsService(AuditLogService audit, DiagnosticService diagnostics,
                                    CapabilityService capabilities) {
        this.audit = Objects.requireNonNull(audit, "audit");
        this.diagnostics = diagnostics;
        this.capabilities = capabilities;
    }

    public <T> void register(SettingDefinition<T> definition, Consumer<T> applier) {
        requirePrimaryThread();
        Objects.requireNonNull(definition, "definition");
        Objects.requireNonNull(applier, "applier");
        if (settings.putIfAbsent(definition.id(), new RegisteredSetting<>(definition, applier)) != null) {
            throw new IllegalArgumentException("Duplicate developer setting: " + definition.id());
        }
    }

    public Map<String, String> descriptions() {
        requirePrimaryThread();
        Map<String, String> result = new java.util.TreeMap<>();
        settings.forEach((id, setting) -> result.put(id, setting.definition.description()));
        return java.util.Collections.unmodifiableMap(result);
    }

    public <T> ChangeResult request(CommandSender actor, String settingId, T value) {
        requirePrimaryThread();
        if (actor == null || !(capabilities == null
                ? actor.hasPermission("platinum.developer")
                : capabilities.allows(actor, "developer.settings"))) {
            return ChangeResult.DENIED;
        }
        RegisteredSetting<T> setting = find(settingId);
        if (setting == null || value == null || !setting.definition.type().isInstance(value)
                || !setting.definition.validator().test(value)) {
            return ChangeResult.INVALID;
        }
        if (setting.definition.confirmationRequired()) {
            if (!(actor instanceof Player player)) {
                return ChangeResult.CONFIRMATION_REQUIRED;
            }
            confirmations.put(player.getUniqueId(), new PendingChange(settingId.toLowerCase(Locale.ROOT),
                    value, System.nanoTime() + CONFIRMATION_WINDOW_NANOS));
            return ChangeResult.CONFIRMATION_REQUIRED;
        }
        return apply(actor, setting, value);
    }

    public ChangeResult confirm(Player actor) {
        requirePrimaryThread();
        if (actor == null || !(capabilities == null
                ? actor.hasPermission("platinum.developer")
                : capabilities.allows(actor, "developer.settings"))) {
            return ChangeResult.DENIED;
        }
        PendingChange pending = confirmations.remove(actor.getUniqueId());
        if (pending == null || pending.expiresAtNanos < System.nanoTime()) {
            return ChangeResult.NO_PENDING_CHANGE;
        }
        RegisteredSetting<?> setting = settings.get(pending.settingId);
        if (setting == null) {
            return ChangeResult.INVALID;
        }
        return applyUnchecked(actor, setting, pending.value);
    }

    public void cancel(Player actor) {
        requirePrimaryThread();
        if (actor != null) {
            confirmations.remove(actor.getUniqueId());
        }
    }

    private <T> ChangeResult apply(CommandSender actor, RegisteredSetting<T> setting, T value) {
        try {
            setting.applier.accept(value);
        } catch (RuntimeException exception) {
            recordAudit(actor, setting.definition.id(), "FAILED", exception.getClass().getSimpleName());
            if (diagnostics != null) diagnostics.record(DiagnosticSeverity.ERROR, "developer-settings",
                    DiagnosticPhase.RUNTIME, "Registered setting change failed: " + setting.definition.id(), exception);
            return ChangeResult.FAILED;
        }
        recordAudit(actor, setting.definition.id(), "SUCCESS", "value=" + value);
        return ChangeResult.APPLIED;
    }

    private void recordAudit(CommandSender actor, String settingId, String outcome, String details) {
        try {
            boolean accepted = audit.record(actor.getName(),
                    actor instanceof Player player ? player.getUniqueId() : null,
                    "developer.setting.change", settingId, outcome, details);
            if (!accepted && diagnostics != null) diagnostics.record(DiagnosticSeverity.CRITICAL,
                    "audit", DiagnosticPhase.RUNTIME,
                    "Developer setting change could not be added to the audit queue: " + settingId, null);
        } catch (RuntimeException auditFailure) {
            if (diagnostics != null) diagnostics.record(DiagnosticSeverity.CRITICAL, "audit",
                    DiagnosticPhase.RUNTIME, "Developer setting audit integration failed: " + settingId,
                    auditFailure);
        }
    }

    @SuppressWarnings("unchecked")
    private ChangeResult applyUnchecked(CommandSender actor, RegisteredSetting<?> setting, Object value) {
        return apply(actor, (RegisteredSetting<Object>) setting, value);
    }

    @SuppressWarnings("unchecked")
    private <T> RegisteredSetting<T> find(String id) {
        if (id == null) {
            return null;
        }
        return (RegisteredSetting<T>) settings.get(id.trim().toLowerCase(Locale.ROOT));
    }

    private static void requirePrimaryThread() {
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("Developer settings must be changed on the server thread.");
        }
    }

    public enum ChangeResult {
        APPLIED,
        CONFIRMATION_REQUIRED,
        NO_PENDING_CHANGE,
        DENIED,
        INVALID,
        FAILED
    }

    private record PendingChange(String settingId, Object value, long expiresAtNanos) {
    }

    private record RegisteredSetting<T>(SettingDefinition<T> definition, Consumer<T> applier) {
    }
}
