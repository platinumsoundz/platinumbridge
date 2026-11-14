package com.platinum.core.community;

import java.util.Locale;

/** Least-privilege policy for durable party roles. */
public final class PartyRoleRules {
    private PartyRoleRules() { }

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

    public static boolean canManageRanks(String role) {
        return normalize(role).equals("owner");
    }

    public static String roleAfterLeadershipTransfer(String memberId, String currentLeader,
                                                     String newLeader, String existingRole) {
        if (memberId == null || currentLeader == null || newLeader == null) return "member";
        if (memberId.equals(newLeader)) return "owner";
        if (memberId.equals(currentLeader)) return "officer";
        return normalize(existingRole);
    }
}
