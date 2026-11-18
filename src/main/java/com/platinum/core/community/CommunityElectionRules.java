package com.platinum.core.community;

import java.util.Map;

/** Deterministic election result policy: an empty or tied vote preserves the current leader. */
public final class CommunityElectionRules {
    private CommunityElectionRules() { }

    /** Only the current nation owner may start or finalize its leadership election. */
    public static boolean mayManageNationElection(java.util.UUID actor, String currentOwner) {
        return actor != null && currentOwner != null && actor.toString().equals(currentOwner);
    }

    /** Only the current mayor may finalize a town election. */
    public static boolean mayFinalizeTownElection(java.util.UUID actor, java.util.UUID currentMayor) {
        return actor != null && currentMayor != null && actor.equals(currentMayor);
    }

    public static String winner(Map<String, Integer> votes, String currentLeader) {
        if (votes == null || votes.isEmpty()) return currentLeader;
        int highest = 0;
        String winner = null;
        boolean tied = false;
        for (Map.Entry<String, Integer> entry : votes.entrySet()) {
            String candidate = entry.getKey();
            Integer count = entry.getValue();
            if (candidate == null || candidate.isBlank() || count == null || count <= 0) continue;
            if (count > highest) {
                highest = count;
                winner = candidate;
                tied = false;
            } else if (count == highest) {
                tied = true;
            }
        }
        return highest == 0 || tied ? currentLeader : winner;
    }
}
