package com.platinum.menu;

import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.Objects;

/** Read-only presentation for the Guild Bank balance, confirmation and receipt screens. */
public final class GuildBankMenuRenderer {

    private GuildBankMenuRenderer() { }

    public static void renderOverview(Inventory inventory, OverviewSnapshot snapshot, Context context) {
        Objects.requireNonNull(inventory, "inventory");
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(context, "context");
        inventory.setItem(4, context.button(Material.GOLD_BLOCK,
                context.legacy(NamedTextColor.GOLD, "") + snapshot.guildName() + " Treasury",
                "Available balance: " + snapshot.balance(),
                "Your guild rank: " + snapshot.role(),
                "Deposits are available to all guild members.",
                "Withdrawals are restricted to owner and officers.",
                "Each transfer has a saved confirmation receipt."));
        String[] amounts = {"10.00", "100.00", "500.00"};
        int[] depositSlots = {20, 22, 24};
        int[] withdrawSlots = {29, 31, 33};
        for (int i = 0; i < amounts.length; i++) {
            inventory.setItem(depositSlots[i], context.button(Material.LIME_DYE,
                    context.legacy(NamedTextColor.GREEN, "") + "Deposit " + amounts[i],
                    "Prepare a transfer from your wallet to the guild treasury."));
            if (snapshot.canWithdraw()) {
                inventory.setItem(withdrawSlots[i], context.button(Material.GOLD_NUGGET,
                        context.legacy(NamedTextColor.YELLOW, "") + "Withdraw " + amounts[i],
                        "Prepare a transfer from the guild treasury to your wallet."));
            }
        }
        inventory.setItem(49, context.button(Material.ARROW,
                context.legacy(NamedTextColor.YELLOW, "") + "Back"));
    }

    public static void renderConfirmation(Inventory inventory, ConfirmationSnapshot snapshot, Context context) {
        Objects.requireNonNull(inventory, "inventory");
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(context, "context");
        boolean deposit = "deposit".equals(snapshot.action());
        inventory.setItem(4, context.button(Material.GOLD_BLOCK,
                context.legacy(NamedTextColor.GOLD, "") + "Transfer details",
                (deposit ? "Deposit " : "Withdraw ") + snapshot.amount() + " Platinum",
                "Request: " + snapshot.requestId(),
                "State: " + snapshot.status(),
                snapshot.retry() ? "The server is checking the same saved request ID."
                        : "No money moves until you confirm."));
        inventory.setItem(20, context.button(Material.LIME_DYE,
                context.legacy(NamedTextColor.GREEN, "")
                        + (snapshot.retry() ? "Check / Retry Same Request" : "Confirm Transfer"),
                "Uses the saved request ID; reconnects cannot create a second transfer."));
        if (!snapshot.retry()) inventory.setItem(22, context.button(Material.BARRIER,
                context.legacy(NamedTextColor.RED, "") + "Cancel Request",
                "Cancel before any transfer is attempted."));
        inventory.setItem(26, context.button(Material.ARROW,
                context.legacy(NamedTextColor.YELLOW, "") + "Back"));
    }

    public static void renderReceipt(Inventory inventory, ReceiptSnapshot snapshot, Context context) {
        Objects.requireNonNull(inventory, "inventory");
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(context, "context");
        inventory.setItem(4, context.button(snapshot.committed() ? Material.LIME_DYE : Material.YELLOW_DYE,
                context.legacy(NamedTextColor.GOLD, "") + "Saved transfer receipt",
                snapshot.action() + " • " + snapshot.amount() + " Platinum",
                "Request: " + snapshot.requestId(),
                "State: " + snapshot.status(),
                snapshot.manualReview()
                        ? "Staff reconciliation is required. No retry or new transfer is allowed."
                        : "This receipt remains until you explicitly prepare another transfer."));
        if (!snapshot.manualReview()) inventory.setItem(22, context.button(Material.WRITABLE_BOOK,
                context.legacy(NamedTextColor.GREEN, "") + "New Transfer",
                "Close this receipt and prepare a separate new transfer."));
        inventory.setItem(26, context.button(Material.ARROW,
                context.legacy(NamedTextColor.YELLOW, "") + "Back"));
    }

    public record OverviewSnapshot(String guildName, String balance, String role, boolean canWithdraw) {
        public OverviewSnapshot {
            requireText(guildName, "guildName");
            requireText(balance, "balance");
            requireText(role, "role");
        }
    }

    public record ConfirmationSnapshot(String action, String amount, String requestId,
                                       String status, boolean retry) {
        public ConfirmationSnapshot {
            requireText(action, "action");
            requireText(amount, "amount");
            requireText(requestId, "requestId");
            requireText(status, "status");
            if (!action.equals("deposit") && !action.equals("withdraw")) {
                throw new IllegalArgumentException("action must be deposit or withdraw");
            }
        }
    }

    public record ReceiptSnapshot(String action, String amount, String requestId,
                                  String status, boolean committed, boolean manualReview) {
        public ReceiptSnapshot {
            requireText(action, "action");
            requireText(amount, "amount");
            requireText(requestId, "requestId");
            requireText(status, "status");
            if (!action.equals("deposit") && !action.equals("withdraw")) {
                throw new IllegalArgumentException("action must be deposit or withdraw");
            }
            if (committed && manualReview) throw new IllegalArgumentException("receipt states conflict");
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
