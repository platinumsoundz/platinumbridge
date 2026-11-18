package com.platinum.core.community;

/**
 * Pure, fail-closed eligibility rules for consent-based party travel.
 *
 * This policy intentionally evaluates each recipient independently: one
 * unavailable or ineligible member must not block eligible party members.
 */
public final class PartyTravelRules {
    private PartyTravelRules() { }

    public static boolean mayOffer(boolean featureEnabled, boolean requesterIsLeader,
                                   boolean recipientIsPartyMember, boolean recipientOnline,
                                   boolean alreadyPending) {
        return mayOffer(featureEnabled, requesterIsLeader, recipientIsPartyMember,
                recipientOnline, alreadyPending, true);
    }

    public static boolean mayOffer(boolean featureEnabled, boolean requesterIsLeader,
                                   boolean recipientIsPartyMember, boolean recipientOnline,
                                   boolean alreadyPending, boolean interactionAllowed) {
        return featureEnabled && requesterIsLeader && recipientIsPartyMember
                && recipientOnline && !alreadyPending && interactionAllowed;
    }

    public static boolean mayAccept(boolean featureEnabled, boolean stillPartyMember,
                                    boolean recipientOnline, boolean consented,
                                    boolean combatTagged, boolean destinationSafe) {
        return mayAccept(featureEnabled, stillPartyMember, recipientOnline, consented,
                combatTagged, destinationSafe, true, true);
    }

    public static boolean mayAccept(boolean featureEnabled, boolean stillPartyMember,
                                    boolean recipientOnline, boolean consented,
                                    boolean combatTagged, boolean destinationSafe,
                                    boolean requesterStillLeader, boolean interactionAllowed) {
        return featureEnabled && stillPartyMember && recipientOnline && consented
                && !combatTagged && destinationSafe && requesterStillLeader && interactionAllowed;
    }

    public static boolean mayComplete(boolean featureEnabled, boolean stillPartyMember,
                                      boolean recipientOnline, boolean consented,
                                      boolean combatTagged, boolean destinationSafe) {
        return mayComplete(featureEnabled, stillPartyMember, recipientOnline, consented,
                combatTagged, destinationSafe, true, true);
    }

    public static boolean mayComplete(boolean featureEnabled, boolean stillPartyMember,
                                      boolean recipientOnline, boolean consented,
                                      boolean combatTagged, boolean destinationSafe,
                                      boolean requesterStillLeader, boolean interactionAllowed) {
        return mayAccept(featureEnabled, stillPartyMember, recipientOnline, consented,
                combatTagged, destinationSafe, requesterStillLeader, interactionAllowed);
    }
}
