package com.platinum.menu;

import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.Objects;

/** Read-only town and nation overview presentation. */
public final class TownNationMenuRenderer {

    private TownNationMenuRenderer() { }

    public static void render(Inventory inventory, Snapshot snapshot, Context context) {
        Objects.requireNonNull(inventory, "inventory");
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(context, "context");

        inventory.setItem(4, context.button(Material.MAP,
                context.legacy(NamedTextColor.GOLD, "") + "Settlement Overview",
                snapshot.townLine(), snapshot.nationLine()));
        if (snapshot.showTreasuryHistory()) inventory.setItem(17, context.button(Material.WRITABLE_BOOK,
                context.legacy(NamedTextColor.AQUA, "") + "Treasury History",
                "View recent town and nation deposits/withdrawals.",
                "Includes exact payment receipt evidence where supported."));
        if (snapshot.townJoined()) {
            inventory.setItem(3, context.button(Material.CHEST,
                    context.legacy(NamedTextColor.GOLD, "") + snapshot.townTreasuryTitle(),
                    "Click to deposit funds into your town treasury.",
                    snapshot.townCanWithdraw() ? "Use the withdrawal control to take funds out."
                            : "Only the mayor can withdraw funds."));
            if (snapshot.townCanWithdraw()) inventory.setItem(11, context.button(Material.GOLD_INGOT,
                    context.legacy(NamedTextColor.YELLOW, "") + "Withdraw from Town Treasury",
                    "Enter an amount in chat.", "Maximum per transfer: 100,000.00."));
            if (snapshot.townCanManagePolicy()) {
                inventory.setItem(6, context.button(Material.GOLD_INGOT,
                        context.legacy(NamedTextColor.YELLOW, "") + snapshot.townTaxTitle(),
                        "Cycle the monthly tax rate on member wallet balances.",
                        "A zero rate disables town tax."));
                inventory.setItem(8, context.button(Material.CLOCK,
                        context.legacy(NamedTextColor.YELLOW, "") + snapshot.townUpkeepTitle(),
                        "Cycle the monthly amount paid from the town treasury.",
                        "A zero amount disables town upkeep.",
                        snapshot.townUpkeepDelinquent() ? "Status: upkeep overdue" : "Status: up to date"));
            }
        }
        if (snapshot.nationJoined()) {
            inventory.setItem(5, context.button(Material.CHEST,
                    context.legacy(NamedTextColor.LIGHT_PURPLE, "") + snapshot.nationTreasuryTitle(),
                    "Click to deposit funds into your nation treasury.",
                    snapshot.nationCanWithdraw() ? "Use the withdrawal control to take funds out."
                            : "Only the nation leader can withdraw funds."));
            if (snapshot.nationCanWithdraw()) inventory.setItem(13, context.button(Material.GOLD_INGOT,
                    context.legacy(NamedTextColor.LIGHT_PURPLE, "") + "Withdraw from Nation Treasury",
                    "Enter an amount in chat.", "Maximum per transfer: 100,000.00."));
            if (snapshot.nationCanManagePolicy()) {
                inventory.setItem(0, context.button(Material.GOLD_INGOT,
                        context.legacy(NamedTextColor.LIGHT_PURPLE, "") + snapshot.nationTaxTitle(),
                        "Cycle the monthly tax rate on member wallet balances.",
                        "A zero rate disables nation tax."));
                inventory.setItem(2, context.button(Material.CLOCK,
                        context.legacy(NamedTextColor.LIGHT_PURPLE, "") + snapshot.nationUpkeepTitle(),
                        "Cycle the monthly amount paid from the nation treasury.",
                        "A zero amount disables nation upkeep.",
                        snapshot.nationUpkeepDelinquent() ? "Status: upkeep overdue" : "Status: up to date"));
            }
        }
        if (snapshot.townCanClaim()) inventory.setItem(7, context.button(Material.MAP,
                context.legacy(NamedTextColor.GREEN, "") + "Claim Town Territory",
                "Claim the current unclaimed chunk for your town.",
                "Uses the existing protected property claim system."));
        if (snapshot.nationCanClaim()) inventory.setItem(1, context.button(Material.FILLED_MAP,
                context.legacy(NamedTextColor.LIGHT_PURPLE, "") + "Claim Nation Territory",
                "Claim the current unclaimed chunk for your nation.",
                "Uses the existing protected property claim system."));
        if (snapshot.canSiege()) inventory.setItem(15, context.button(Material.IRON_SWORD,
                context.legacy(NamedTextColor.RED, "") + "Siege Enemy Territory",
                "Start a five-minute siege or complete it when the timer ends.",
                "Online defenders in the chunk contest the capture."));
        inventory.setItem(10, context.button(snapshot.townJoined() ? Material.BARRIER : Material.OAK_SIGN,
                context.legacy(NamedTextColor.AQUA, "") + snapshot.townMembershipTitle(),
                snapshot.townMembershipDetail(),
                snapshot.townJoined() ? "Leadership passes to an officer or another member."
                        : "Create a settlement or accept a pending invitation."));
        if (snapshot.canInviteTownMembers()) inventory.setItem(12, context.button(Material.PLAYER_HEAD,
                context.legacy(NamedTextColor.YELLOW, "") + "Invite Town Members",
                "Invite an online player who is not already in a town."));
        if (snapshot.townCanManagePolicy()) inventory.setItem(19, context.button(Material.GOLDEN_HELMET,
                context.legacy(NamedTextColor.GOLD, "") + "Town Member Ranks",
                "Promote or demote an online town member as an Officer.",
                "Only the current mayor can change town ranks."));
        inventory.setItem(14, context.button(Material.WRITABLE_BOOK,
                context.legacy(NamedTextColor.GOLD, "") + snapshot.townElectionTitle(),
                snapshot.townJoined() ? "Mayor elections last five minutes." : "Join a town first.",
                snapshot.townElectionDetail()));
        if (snapshot.showTownVote()) inventory.setItem(16, context.button(Material.BOOK,
                context.legacy(NamedTextColor.AQUA, "") + "Vote for Town Mayor",
                "Choose an online town member."));
        if (snapshot.showNationMembershipAction()) inventory.setItem(18, context.button(
                snapshot.nationJoined() ? Material.BARRIER : Material.BEACON,
                context.legacy(NamedTextColor.LIGHT_PURPLE, "") + snapshot.nationMembershipTitle(),
                snapshot.nationJoined() ? "Your town will leave its current nation."
                        : "A town mayor can found a nation."));
        if (snapshot.showNationInviteAction()) inventory.setItem(20, context.button(
                snapshot.acceptNationInvite() ? Material.LIME_DYE : Material.WHITE_BANNER,
                context.legacy(snapshot.acceptNationInvite() ? NamedTextColor.GREEN : NamedTextColor.YELLOW, "")
                        + snapshot.nationInviteTitle(),
                snapshot.nationInviteDetail()));
        if (snapshot.nationJoined()) {
            inventory.setItem(23, context.button(Material.WRITABLE_BOOK,
                    context.legacy(NamedTextColor.GOLD, "") + snapshot.nationElectionTitle(),
                    "Nation leadership is elected by member-town mayors."));
            if (snapshot.showNationVote()) inventory.setItem(24, context.button(Material.BOOK,
                    context.legacy(NamedTextColor.AQUA, "") + "Vote for Nation Leader",
                    "Choose an online mayor of a member town."));
        }
        inventory.setItem(snapshot.backSlot(), context.button(Material.ARROW,
                context.legacy(NamedTextColor.YELLOW, "") + "Back"));
    }

    public record Snapshot(String townLine, String nationLine,
                           boolean showTreasuryHistory, boolean townJoined, String townTreasuryTitle,
                           boolean townCanWithdraw, boolean townCanManagePolicy, String townTaxTitle,
                           String townUpkeepTitle, boolean townUpkeepDelinquent,
                           boolean nationJoined, String nationTreasuryTitle, boolean nationCanWithdraw,
                           boolean nationCanManagePolicy, String nationTaxTitle, String nationUpkeepTitle, String nationElectionTitle,
                           boolean nationUpkeepDelinquent, boolean townCanClaim, boolean nationCanClaim,
                           boolean canSiege, String townMembershipTitle, String townMembershipDetail,
                           boolean canInviteTownMembers, String townElectionTitle, String townElectionDetail,
                           boolean showTownVote, boolean showNationMembershipAction,
                           String nationMembershipTitle, boolean showNationInviteAction,
                           boolean acceptNationInvite, String nationInviteTitle, String nationInviteDetail,
                           boolean showNationVote, int backSlot) {
        public Snapshot {
            requireText(townLine, "townLine");
            requireText(nationLine, "nationLine");
            requireText(townMembershipTitle, "townMembershipTitle");
            requireText(townMembershipDetail, "townMembershipDetail");
            requireText(townElectionTitle, "townElectionTitle");
            requireText(townElectionDetail, "townElectionDetail");
            if (townJoined) {
                requireText(townTreasuryTitle, "townTreasuryTitle");
                if (townCanManagePolicy) {
                    requireText(townTaxTitle, "townTaxTitle");
                    requireText(townUpkeepTitle, "townUpkeepTitle");
                }
            }
            if (nationJoined) {
                requireText(nationTreasuryTitle, "nationTreasuryTitle");
                if (nationCanManagePolicy) {
                    requireText(nationTaxTitle, "nationTaxTitle");
                    requireText(nationUpkeepTitle, "nationUpkeepTitle");
                }
                requireText(nationElectionTitle, "nationElectionTitle");
            }
            if (showNationMembershipAction) requireText(nationMembershipTitle, "nationMembershipTitle");
            if (showNationInviteAction) {
                requireText(nationInviteTitle, "nationInviteTitle");
                requireText(nationInviteDetail, "nationInviteDetail");
            }
            if (backSlot < 0 || backSlot >= 27) throw new IllegalArgumentException("backSlot must fit the 27-slot menu");
        }
    }

    private static void requireText(String value, String name) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(name + " is required");
    }

    public interface Context {
        ItemStack button(Material material, String title, String... lore);
        String legacy(NamedTextColor color, String text);
    }
}
