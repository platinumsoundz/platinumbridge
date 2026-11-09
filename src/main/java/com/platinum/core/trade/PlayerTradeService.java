package com.platinum.core.trade;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Server-authoritative item escrow trading. Offers are held in a shared,
 * non-persistent GUI inventory until both participants confirm.
 *
 * Currency is intentionally excluded from this first release: the economy
 * currently has single-account transactions, not an atomic two-account transfer.
 */
public final class PlayerTradeService implements Listener, AutoCloseable {

    private static final int CANCEL_SLOT = 4;
    private static final int FIRST_CONFIRM_SLOT = 0;
    private static final int SECOND_CONFIRM_SLOT = 8;
    private static final int[] FIRST_OFFER_SLOTS = {10, 11, 12, 13, 14, 15, 16};
    private static final int[] SECOND_OFFER_SLOTS = {19, 20, 21, 22, 23, 24, 25};
    private static final long INVITATION_LIFETIME_MILLIS = 60_000L;

    private final Map<UUID, Invitation> invitations = new HashMap<>();
    private final Map<UUID, TradeSession> activeTrades = new HashMap<>();
    private boolean closed;

    public boolean request(Player requester, Player target) {
        requireOpen();
        Objects.requireNonNull(requester, "requester");
        Objects.requireNonNull(target, "target");
        if (!requester.isOnline() || !target.isOnline() || requester.equals(target)) return false;
        if (isBusy(requester.getUniqueId()) || isBusy(target.getUniqueId())) return false;
        invitations.put(target.getUniqueId(),
                new Invitation(requester.getUniqueId(), System.currentTimeMillis() + INVITATION_LIFETIME_MILLIS));
        requester.sendMessage(ChatColor.GREEN + "Trade request sent to " + target.getName() + ".");
        target.sendMessage(ChatColor.GOLD + requester.getName() + " wants to trade with you.");
        target.sendMessage(ChatColor.YELLOW + "Open your Nether Star menu → Trade Requests to respond.");
        return true;
    }

    /** Snapshot of live incoming invitations for the Nether Star request inbox. */
    public List<IncomingRequest> incomingRequests(UUID targetId) {
        long now = System.currentTimeMillis();
        List<IncomingRequest> result = new ArrayList<>();
        invitations.entrySet().removeIf(entry -> entry.getValue().expiresAt() <= now);
        for (Map.Entry<UUID, Invitation> entry : invitations.entrySet()) {
            if (!entry.getKey().equals(targetId)) continue;
            Player requester = Bukkit.getPlayer(entry.getValue().requester());
            if (requester != null && requester.isOnline()) {
                result.add(new IncomingRequest(requester.getUniqueId(), requester.getName(),
                        entry.getValue().expiresAt()));
            }
        }
        result.sort(java.util.Comparator.comparing(IncomingRequest::requesterName,
                String.CASE_INSENSITIVE_ORDER));
        return List.copyOf(result);
    }

    public boolean accept(Player target) {
        List<IncomingRequest> requests = incomingRequests(target.getUniqueId());
        return !requests.isEmpty() && accept(target, requests.get(0).requesterId());
    }

    public boolean accept(Player target, UUID requesterId) {
        requireOpen();
        Invitation invitation = invitations.get(target.getUniqueId());
        if (invitation == null || !invitation.requester().equals(requesterId)
                || invitation.expiresAt() <= System.currentTimeMillis()) return false;
        Player requester = Bukkit.getPlayer(invitation.requester());
        if (requester == null || !requester.isOnline()
                || isBusyExceptInvitation(requester.getUniqueId(), target.getUniqueId())
                || isBusyExceptInvitation(target.getUniqueId(), target.getUniqueId())) return false;
        invitations.remove(target.getUniqueId(), invitation);

        TradeSession session = new TradeSession(requester.getUniqueId(), target.getUniqueId(),
                requester.getName(), target.getName());
        session.inventory = Bukkit.createInventory(new TradeHolder(session), 36,
                ChatColor.DARK_PURPLE + "Trade • " + requester.getName() + " / " + target.getName());
        render(session);
        activeTrades.put(requester.getUniqueId(), session);
        activeTrades.put(target.getUniqueId(), session);
        requester.openInventory(session.inventory);
        target.openInventory(session.inventory);
        requester.sendMessage(ChatColor.GREEN + "Trade started. Shift-click items from your inventory to offer them.");
        target.sendMessage(ChatColor.GREEN + "Trade started. Shift-click items from your inventory to offer them.");
        return true;
    }

    public boolean deny(Player target) {
        List<IncomingRequest> requests = incomingRequests(target.getUniqueId());
        return !requests.isEmpty() && deny(target, requests.get(0).requesterId());
    }

    public boolean deny(Player target, UUID requesterId) {
        Invitation invitation = invitations.get(target.getUniqueId());
        if (invitation == null || !invitation.requester().equals(requesterId)) return false;
        invitations.remove(target.getUniqueId(), invitation);
        Player requester = Bukkit.getPlayer(invitation.requester());
        if (requester != null) requester.sendMessage(ChatColor.RED + target.getName() + " declined your trade request.");
        target.sendMessage(ChatColor.GRAY + "Trade request declined.");
        return true;
    }

    public record IncomingRequest(UUID requesterId, String requesterName, long expiresAt) { }

    /** Snapshot of live invitations sent by a player. */
    public List<OutgoingRequest> outgoingRequests(UUID requesterId) {
        long now = System.currentTimeMillis();
        List<OutgoingRequest> result = new ArrayList<>();
        invitations.entrySet().removeIf(entry -> entry.getValue().expiresAt() <= now);
        for (Map.Entry<UUID, Invitation> entry : invitations.entrySet()) {
            if (!entry.getValue().requester().equals(requesterId)) continue;
            Player target = Bukkit.getPlayer(entry.getKey());
            if (target != null && target.isOnline()) {
                result.add(new OutgoingRequest(target.getUniqueId(), target.getName(),
                        entry.getValue().expiresAt()));
            }
        }
        result.sort(java.util.Comparator.comparing(OutgoingRequest::targetName,
                String.CASE_INSENSITIVE_ORDER));
        return List.copyOf(result);
    }

    public boolean cancelRequest(Player requester, UUID targetId) {
        Invitation invitation = invitations.get(targetId);
        if (invitation == null || !invitation.requester().equals(requester.getUniqueId())) return false;
        invitations.remove(targetId, invitation);
        Player target = Bukkit.getPlayer(targetId);
        if (target != null) target.sendMessage(ChatColor.GRAY + requester.getName() + " cancelled the trade request.");
        requester.sendMessage(ChatColor.GRAY + "Trade request to " + (target == null ? "player" : target.getName()) + " cancelled.");
        return true;
    }

    public record OutgoingRequest(UUID targetId, String targetName, long expiresAt) { }

    public boolean cancel(Player player) {
        TradeSession session = activeTrades.get(player.getUniqueId());
        if (session != null) {
            cancelSession(session, player.getName() + " cancelled the trade.");
            return true;
        }
        Invitation removed = invitations.remove(player.getUniqueId());
        if (removed != null) {
            Player requester = Bukkit.getPlayer(removed.requester());
            if (requester != null) requester.sendMessage(ChatColor.RED + "Your trade request was cancelled.");
            return true;
        }
        UUID requesterId = player.getUniqueId();
        List<UUID> targets = invitations.entrySet().stream()
                .filter(entry -> entry.getValue().requester().equals(requesterId))
                .map(Map.Entry::getKey).toList();
        targets.forEach(invitations::remove);
        for (UUID targetId : targets) {
            Player target = Bukkit.getPlayer(targetId);
            if (target != null) target.sendMessage(ChatColor.GRAY + player.getName() + " cancelled the trade request.");
        }
        return !targets.isEmpty();
    }

    public void expireInvitations() {
        if (closed) return;
        long now = System.currentTimeMillis();
        invitations.entrySet().removeIf(entry -> {
            if (entry.getValue().expiresAt() > now) return false;
            Player requester = Bukkit.getPlayer(entry.getValue().requester());
            Player target = Bukkit.getPlayer(entry.getKey());
            if (requester != null) requester.sendMessage(ChatColor.GRAY + "Your trade request expired.");
            if (target != null) target.sendMessage(ChatColor.GRAY + "The trade request expired.");
            return true;
        });
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof TradeHolder holder)
                || !(event.getWhoClicked() instanceof Player player)) return;
        TradeSession session = holder.session;
        if (!session.active) {
            event.setCancelled(true);
            return;
        }
        int topSize = event.getView().getTopInventory().getSize();
        if (event.getRawSlot() < topSize) {
            event.setCancelled(true);
            if (event.getClickedInventory() != event.getView().getTopInventory()) return;
            int slot = event.getRawSlot();
            if (slot == CANCEL_SLOT) {
                cancelSession(session, player.getName() + " cancelled the trade.");
            } else if (slot == FIRST_CONFIRM_SLOT && session.first.equals(player.getUniqueId())) {
                toggleConfirmation(session, player, true);
            } else if (slot == SECOND_CONFIRM_SLOT && session.second.equals(player.getUniqueId())) {
                toggleConfirmation(session, player, false);
            } else {
                removeOffer(session, player, slot);
            }
            return;
        }
        if (!event.isShiftClick() || event.getClickedInventory() != event.getView().getBottomInventory()) return;
        event.setCancelled(true);
        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getType().isAir()) return;
        addOffer(session, player, clicked, event.getSlot());
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof TradeHolder)) return;
        int topSize = event.getView().getTopInventory().getSize();
        if (event.getRawSlots().stream().anyMatch(slot -> slot < topSize)) event.setCancelled(true);
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getInventory().getHolder() instanceof TradeHolder holder)) return;
        if (holder.session.active) {
            cancelSession(holder.session, event.getPlayer().getName() + " left the trade window.");
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        invitations.remove(id);
        invitations.entrySet().removeIf(entry -> entry.getValue().requester().equals(id));
        TradeSession session = activeTrades.get(id);
        if (session != null) cancelSession(session, event.getPlayer().getName() + " disconnected.", event.getPlayer());
    }

    private void addOffer(TradeSession session, Player player, ItemStack clicked, int sourceSlot) {
        boolean firstSide = session.first.equals(player.getUniqueId());
        if (!firstSide && !session.second.equals(player.getUniqueId())) return;
        int[] slots = firstSide ? FIRST_OFFER_SLOTS : SECOND_OFFER_SLOTS;
        int empty = -1;
        for (int slot : slots) {
            ItemStack existing = session.inventory.getItem(slot);
            if (existing == null || existing.getType().isAir()) {
                empty = slot;
                break;
            }
        }
        if (empty < 0) {
            player.sendMessage(ChatColor.RED + "Your trade offer is full. Remove an item slot first.");
            return;
        }
        session.inventory.setItem(empty, clicked.clone());
        player.getInventory().setItem(sourceSlot, null);
        resetConfirmations(session);
        render(session);
    }

    private void removeOffer(TradeSession session, Player player, int slot) {
        boolean firstSide = session.first.equals(player.getUniqueId());
        int[] ownSlots = firstSide ? FIRST_OFFER_SLOTS
                : session.second.equals(player.getUniqueId()) ? SECOND_OFFER_SLOTS : new int[0];
        for (int ownSlot : ownSlots) {
            if (ownSlot != slot) continue;
            ItemStack offered = session.inventory.getItem(slot);
            if (offered == null || offered.getType().isAir()) return;
            session.inventory.setItem(slot, null);
            giveOrDrop(player, offered);
            resetConfirmations(session);
            render(session);
            return;
        }
    }

    private void toggleConfirmation(TradeSession session, Player player, boolean firstSide) {
        UUID id = player.getUniqueId();
        if (firstSide && !session.first.equals(id) || !firstSide && !session.second.equals(id)) return;
        if (firstSide) {
            if (!session.firstConfirmed) session.firstConfirmed = true;
            else session.firstConfirmed = false;
        } else {
            if (!session.secondConfirmed) session.secondConfirmed = true;
            else session.secondConfirmed = false;
        }
        render(session);
        if (session.firstConfirmed && session.secondConfirmed) complete(session);
    }

    private void resetConfirmations(TradeSession session) {
        session.firstConfirmed = false;
        session.secondConfirmed = false;
    }

    private void complete(TradeSession session) {
        if (!session.active) return;
        Player first = Bukkit.getPlayer(session.first);
        Player second = Bukkit.getPlayer(session.second);
        if (first == null || second == null || !first.isOnline() || !second.isOnline()) {
            cancelSession(session, "A player went offline. The trade was cancelled.");
            return;
        }
        List<ItemStack> firstOffer = collect(session.inventory, FIRST_OFFER_SLOTS);
        List<ItemStack> secondOffer = collect(session.inventory, SECOND_OFFER_SLOTS);
        if (!canFit(first.getInventory(), secondOffer) || !canFit(second.getInventory(), firstOffer)) {
            resetConfirmations(session);
            render(session);
            first.sendMessage(ChatColor.RED + "Trade not completed: both players need inventory space for the incoming items.");
            second.sendMessage(ChatColor.RED + "Trade not completed: both players need inventory space for the incoming items.");
            return;
        }

        session.active = false;
        clearSession(session);
        clearSlots(session.inventory, FIRST_OFFER_SLOTS);
        clearSlots(session.inventory, SECOND_OFFER_SLOTS);
        for (ItemStack item : secondOffer) first.getInventory().addItem(item);
        for (ItemStack item : firstOffer) second.getInventory().addItem(item);
        first.closeInventory();
        second.closeInventory();
        first.sendMessage(ChatColor.GREEN + "Trade completed with " + second.getName() + ".");
        second.sendMessage(ChatColor.GREEN + "Trade completed with " + first.getName() + ".");
    }

    private void cancelSession(TradeSession session, String reason) {
        cancelSession(session, reason, null);
    }

    private void cancelSession(TradeSession session, String reason, Player departingPlayer) {
        if (!session.active) return;
        session.active = false;
        Player first = departingPlayer != null && departingPlayer.getUniqueId().equals(session.first) ? departingPlayer : Bukkit.getPlayer(session.first);
        Player second = departingPlayer != null && departingPlayer.getUniqueId().equals(session.second) ? departingPlayer : Bukkit.getPlayer(session.second);
        List<ItemStack> firstOffer = collect(session.inventory, FIRST_OFFER_SLOTS);
        List<ItemStack> secondOffer = collect(session.inventory, SECOND_OFFER_SLOTS);
        clearSlots(session.inventory, FIRST_OFFER_SLOTS);
        clearSlots(session.inventory, SECOND_OFFER_SLOTS);
        clearSession(session);
        if (first != null) {
            first.closeInventory();
            firstOffer.forEach(item -> giveOrDrop(first, item));
            first.sendMessage(ChatColor.RED + reason + " Your offered items were returned.");
        }
        if (second != null) {
            second.closeInventory();
            secondOffer.forEach(item -> giveOrDrop(second, item));
            second.sendMessage(ChatColor.RED + reason + " Your offered items were returned.");
        }
    }

    private void clearSession(TradeSession session) {
        activeTrades.remove(session.first, session);
        activeTrades.remove(session.second, session);
    }

    private void render(TradeSession session) {
        session.inventory.setItem(FIRST_CONFIRM_SLOT, button(
                session.firstConfirmed ? Material.LIME_CONCRETE : Material.GREEN_CONCRETE,
                session.firstName + (session.firstConfirmed ? " • Confirmed" : " • Confirm trade")));
        session.inventory.setItem(SECOND_CONFIRM_SLOT, button(
                session.secondConfirmed ? Material.LIME_CONCRETE : Material.GREEN_CONCRETE,
                session.secondName + (session.secondConfirmed ? " • Confirmed" : " • Confirm trade")));
        session.inventory.setItem(CANCEL_SLOT, button(Material.BARRIER, ChatColor.RED + "Cancel Trade"));
        session.inventory.setItem(17, button(Material.GRAY_STAINED_GLASS_PANE, ChatColor.DARK_GRAY + "Their offer"));
        session.inventory.setItem(18, button(Material.GRAY_STAINED_GLASS_PANE, ChatColor.DARK_GRAY + "Offer divider"));
        session.inventory.setItem(26, button(Material.PAPER, ChatColor.YELLOW + "Trading",
                "Shift-click items from your inventory to offer.",
                "Click an item in your offer to take it back.",
                "Any offer change resets both confirmations.",
                "Currency is not part of item-only trading yet."));
        session.inventory.setItem(27, button(Material.GRAY_STAINED_GLASS_PANE, ChatColor.DARK_GRAY + "Your inventory"));
    }

    private List<ItemStack> collect(Inventory inventory, int[] slots) {
        List<ItemStack> items = new ArrayList<>();
        for (int slot : slots) {
            ItemStack item = inventory.getItem(slot);
            if (item != null && !item.getType().isAir()) items.add(item.clone());
        }
        return items;
    }

    private void clearSlots(Inventory inventory, int[] slots) {
        for (int slot : slots) inventory.setItem(slot, null);
    }

    private boolean canFit(org.bukkit.inventory.PlayerInventory inventory, List<ItemStack> items) {
        Inventory simulation = Bukkit.createInventory(null, inventory.getStorageContents().length);
        ItemStack[] current = inventory.getStorageContents();
        for (int i = 0; i < current.length; i++) simulation.setItem(i, current[i] == null ? null : current[i].clone());
        for (ItemStack item : items) if (!simulation.addItem(item.clone()).isEmpty()) return false;
        return true;
    }

    private void giveOrDrop(Player player, ItemStack item) {
        Map<Integer, ItemStack> leftovers = player.getInventory().addItem(item);
        leftovers.values().forEach(leftover -> player.getWorld().dropItemNaturally(player.getLocation(), leftover));
    }

    private boolean isBusy(UUID id) {
        return activeTrades.containsKey(id) || invitations.containsKey(id)
                || invitations.values().stream().anyMatch(invitation -> invitation.requester().equals(id));
    }

    private boolean isBusyExceptInvitation(UUID id, UUID invitationTargetId) {
        if (activeTrades.containsKey(id)) return true;
        return invitations.entrySet().stream().anyMatch(entry ->
                !entry.getKey().equals(invitationTargetId)
                        && (entry.getKey().equals(id) || entry.getValue().requester().equals(id)));
    }

    private void requireOpen() {
        if (closed) throw new IllegalStateException("Player trading is disabled.");
    }

    private static ItemStack button(Material material, String name, String... lore) {
        ItemStack item = new ItemStack(material);
        var meta = item.getItemMeta();
        meta.setDisplayName(name);
        if (lore.length > 0) meta.setLore(List.of(lore));
        item.setItemMeta(meta);
        return item;
    }

    @Override
    public void close() {
        if (closed) return;
        closed = true;
        Set<TradeSession> sessions = new HashSet<>(activeTrades.values());
        sessions.forEach(session -> cancelSession(session, "The server is closing."));
        invitations.clear();
    }

    private record Invitation(UUID requester, long expiresAt) { }

    private static final class TradeSession {
        private final UUID first;
        private final UUID second;
        private final String firstName;
        private final String secondName;
        private Inventory inventory;
        private boolean firstConfirmed;
        private boolean secondConfirmed;
        private boolean active = true;

        private TradeSession(UUID first, UUID second, String firstName, String secondName) {
            this.first = first;
            this.second = second;
            this.firstName = firstName;
            this.secondName = secondName;
        }
    }

    private static final class TradeHolder implements InventoryHolder {
        private final TradeSession session;
        private TradeHolder(TradeSession session) { this.session = session; }
        @Override public Inventory getInventory() { return session.inventory; }
    }
}
