package com.platinum.core.community;

import java.util.Locale;

/** Central least-privilege policy for guild roles. */
public final class GuildRoleRules {
    private GuildRoleRules() { }

    public static String normalize(String role) {
        if (role == null) return "member";
        return switch (role.trim().toLowerCase(Locale.ROOT)) {
            case "owner", "officer", "member" -> role.trim().toLowerCase(Locale.ROOT);
            default -> "member";
        };
    }

    public static boolean canInvite(String role) {
        String normalized = normalize(role);
        return normalized.equals("owner") || normalized.equals("officer");
    }

    public static boolean canWithdraw(String role) {
        return canInvite(role);
    }

    public static boolean canManageRanks(String role) {
        return normalize(role).equals("owner");
    }

    public static boolean canDisband(String role) {
        return normalize(role).equals("owner");
    }
}
