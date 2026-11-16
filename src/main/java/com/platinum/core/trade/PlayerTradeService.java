package com.platinum.core.trade;

import com.platinum.Platinum;
import com.platinum.core.audit.PostCommitAudit;
import com.platinum.core.module.ModuleContext;
import com.platinum.core.transaction.MarkedInventoryReceipt;
import com.platinum.core.persistence.SafeFileIO;
import com.platinum.core.setup.TestModeStoragePaths;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import org.bukkit.Bukkit;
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
import org.bukkit.NamespacedKey;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Server-authoritative item escrow trading. The GUI is only a view; item
 * offers and delivery receipts are persisted before inventory mutations.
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

    private static final String LEGACY_GREEN = "§a";
    private static final String LEGACY_RED = "§c";
    private static final String LEGACY_YELLOW = "§e";
    private static final String LEGACY_GOLD = "§6";
    private static final String LEGACY_GRAY = "§7";
    private static final String LEGACY_DARK_PURPLE = "§5";
    private static final String LEGACY_DARK_GRAY = "§8";

    private final JavaPlugin plugin;
    private final ModuleContext moduleContext;
    private final TradeEscrowLedger escrow;
    private final NamespacedKey escrowKey;
    private final NamespacedKey deliveryKey;
    private final Map<UUID, Invitation> invitations = new HashMap<>();
    private final Map<UUID, TradeSession> activeTrades = new HashMap<>();
    private boolean closed;

    public PlayerTradeService(ModuleContext moduleContext) {
        this.moduleContext = Objects.requireNonNull(moduleContext, "moduleContext");
        this.plugin = moduleContext.plugin();
        try {
            this.escrow = new TradeEscrowLedger(TestModeStoragePaths.resolve(plugin.getDataFolder().toPath(),
                    moduleContext.storageScope(), "trade/escrow.yml"));
        } catch (IOException failure) {
            throw new IllegalStateException("Could not open durable trade escrow ledger.", failure);
        }
        this.escrowKey = com.platinum.core.persistence.PersistentDataKeys.key("trade_escrow_offer");
        this.deliveryKey = com.platinum.core.persistence.PersistentDataKeys.key("trade_delivery_offer");
    }

    public boolean request(Player requester, Player target) {
        requireOpen();
        if (!enabled()) return false;
        Objects.requireNonNull(requester, "requester");
        Objects.requireNonNull(target, "target");
        if (!requester.isOnline() || !target.isOnline() || requester.equals(target)) return false;
        if (isBusy(requester.getUniqueId()) || isBusy(target.getUniqueId())) return false;
        invitations.put(target.getUniqueId(),
                new Invitation(requester.getUniqueId(), System.currentTimeMillis() + INVITATION_LIFETIME_MILLIS));
        requester.sendMessage(LEGACY_GREEN + "Trade request sent to " + target.getName() + ".");
        target.sendMessage(LEGACY_GOLD + requester.getName() + " wants to trade with you.");
        target.sendMessage(LEGACY_YELLOW + "Open your Nether Star menu → Trade Requests to respond.");
        return true;
    }

    /** Snapshot of live incoming invitations for the Nether Star request inbox. */
    public List<IncomingRequest> incomingRequests(UUID targetId) {
        if (!enabled()) return List.of();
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
        if (!enabled()) return false;
        Invitation invitation = invitations.get(target.getUniqueId());
        if (invitation == null || !invitation.requester().equals(requesterId)
                || invitation.expiresAt() <= System.currentTimeMillis()) return false;
        Player requester = Bukkit.getPlayer(invitation.requester());
        if (requester == null || !requester.isOnline()
                || isBusyExceptInvitation(requester.getUniqueId(), target.getUniqueId())
                || isBusyExceptInvitation(target.getUniqueId(), target.getUniqueId())) return false;
        invitations.remove(target.getUniqueId(), invitation);

        String sessionId;
        try {
            sessionId = escrow.createSession(requester.getUniqueId(), target.getUniqueId());
        } catch (IOException failure) {
            requester.sendMessage(LEGACY_RED + "Trading is temporarily unavailable; no items were moved.");
            target.sendMessage(LEGACY_RED + "Trading is temporarily unavailable.");
            return false;
        }
        TradeSession session = new TradeSession(sessionId, requester.getUniqueId(), target.getUniqueId(),
                requester.getName(), target.getName());
        session.inventory = Bukkit.createInventory(new TradeHolder(session), 36,
                legacyComponent(LEGACY_DARK_PURPLE + "Trade • " + requester.getName() + " / " + target.getName()));
        render(session);
        activeTrades.put(requester.getUniqueId(), session);
        activeTrades.put(target.getUniqueId(), session);
        requester.openInventory(session.inventory);
        target.openInventory(session.inventory);
        requester.sendMessage(LEGACY_GREEN + "Trade started. Shift-click items from your inventory to offer them.");
        target.sendMessage(LEGACY_GREEN + "Trade started. Shift-click items from your inventory to offer them.");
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
        if (requester != null) requester.sendMessage(LEGACY_RED + target.getName() + " declined your trade request.");
        target.sendMessage(LEGACY_GRAY + "Trade request declined.");
        return true;
    }

    public record IncomingRequest(UUID requesterId, String requesterName, long expiresAt) { }

    /** Snapshot of live invitations sent by a player. */
    public List<OutgoingRequest> outgoingRequests(UUID requesterId) {
        if (!enabled()) return List.of();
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
        if (target != null) target.sendMessage(LEGACY_GRAY + requester.getName() + " cancelled the trade request.");
        requester.sendMessage(LEGACY_GRAY + "Trade request to " + (target == null ? "player" : target.getName()) + " cancelled.");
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
            if (requester != null) requester.sendMessage(LEGACY_RED + "Your trade request was cancelled.");
            return true;
        }
        UUID requesterId = player.getUniqueId();
        List<UUID> targets = invitations.entrySet().stream()
                .filter(entry -> entry.getValue().requester().equals(requesterId))
                .map(Map.Entry::getKey).toList();
        targets.forEach(invitations::remove);
        for (UUID targetId : targets) {
            Player target = Bukkit.getPlayer(targetId);
            if (target != null) target.sendMessage(LEGACY_GRAY + player.getName() + " cancelled the trade request.");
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
            if (requester != null) requester.sendMessage(LEGACY_GRAY + "Your trade request expired.");
            if (target != null) target.sendMessage(LEGACY_GRAY + "The trade request expired.");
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
        if (!enabled()) {
            event.setCancelled(true);
            cancelSession(session, "Trading has been disabled. All offers are being returned.");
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
        if (!enabled()) return;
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
            player.sendMessage(LEGACY_RED + "Your trade offer is full. Remove an item slot first.");
            return;
        }
        if (sourceSlot < 0 || sourceSlot >= 36) return;
        ItemStack source = player.getInventory().getItem(sourceSlot);
        if (source == null || source.getType().isAir() || !source.isSimilar(clicked)
                || source.getAmount() != clicked.getAmount()) return;

        String offerId;
        try {
            offerId = escrow.addOffer(session.id, player.getUniqueId(), sourceSlot, source.clone());
        } catch (IOException failure) {
            player.sendMessage(LEGACY_RED + "Your item could not be secured in trade escrow; it was not moved.");
            return;
        }
        ItemStack marked = source.clone();
        var meta = marked.getItemMeta();
        meta.getPersistentDataContainer().set(escrowKey, PersistentDataType.STRING, offerId);
        marked.setItemMeta(meta);
        player.getInventory().setItem(sourceSlot, marked);
        player.getInventory().setItem(sourceSlot, null);
        session.offerIds.put(empty, offerId);
        session.inventory.setItem(empty, source.clone());
        resetConfirmations(session);
        render(session);
    }

    private void removeOffer(TradeSession session, Player player, int slot) {
        boolean firstSide = session.first.equals(player.getUniqueId());
        int[] ownSlots = firstSide ? FIRST_OFFER_SLOTS
                : session.second.equals(player.getUniqueId()) ? SECOND_OFFER_SLOTS : new int[0];
        for (int ownSlot : ownSlots) {
            if (ownSlot != slot) continue;
            String offerId = session.offerIds.get(slot);
            if (offerId == null) return;
            try {
                escrow.returnOffer(session.id, offerId);
            } catch (IOException failure) {
                player.sendMessage(LEGACY_RED + "The escrow return could not be saved; the offer was left unchanged.");
                return;
            }
            session.inventory.setItem(slot, null);
            session.offerIds.remove(slot);
            recoverPending(player);
            resetConfirmations(session);
            render(session);
            return;
        }
    }

    private void toggleConfirmation(TradeSession session, Player player, boolean firstSide) {
        if (!enabled()) {
            cancelSession(session, "Trading has been disabled. All offers are being returned.");
            return;
        }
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
        if (!enabled()) {
            cancelSession(session, "Trading has been disabled. All offers are being returned.");
            return;
        }
        Player first = Bukkit.getPlayer(session.first);
        Player second = Bukkit.getPlayer(session.second);
        if (first == null || second == null || !first.isOnline() || !second.isOnline()) {
            cancelSession(session, "A player went offline. The trade was cancelled.");
            return;
        }
        try {
            // The session commit and both recipients are written as one
            // durable ledger update before either player's inventory changes.
            escrow.commitSession(session.id);
        } catch (IOException failure) {
            resetConfirmations(session);
            render(session);
            first.sendMessage(LEGACY_RED + "Trade could not be committed safely. Your items remain in escrow.");
            second.sendMessage(LEGACY_RED + "Trade could not be committed safely. Your items remain in escrow.");
            return;
        }

        recordTradeAudit(session.first, session.firstName, "trade.session.commit",
                session.second.toString(), "SUCCESS",
                "session=" + session.id + ", offers=" + session.offerIds.size());
        recordTradeAudit(session.second, session.secondName, "trade.session.commit",
                session.first.toString(), "SUCCESS",
                "session=" + session.id + ", offers=" + session.offerIds.size());
        session.active = false;
        clearSession(session);
        clearSlots(session.inventory, FIRST_OFFER_SLOTS);
        clearSlots(session.inventory, SECOND_OFFER_SLOTS);
        session.offerIds.clear();
        first.closeInventory();
        second.closeInventory();
        recoverPending(first);
        recoverPending(second);
        first.sendMessage(LEGACY_GREEN + "Trade committed with " + second.getName()
                + ". Any item needing inventory space will be delivered when space is available.");
        second.sendMessage(LEGACY_GREEN + "Trade committed with " + first.getName()
                + ". Any item needing inventory space will be delivered when space is available.");
    }

    private void cancelSession(TradeSession session, String reason) {
        cancelSession(session, reason, null);
    }

    private void cancelSession(TradeSession session, String reason, Player departingPlayer) {
        cancelSession(session, reason, departingPlayer, 0);
    }

    private void cancelSession(TradeSession session, String reason, Player departingPlayer, int attempt) {
        if (!session.active) return;
        try {
            // Never discard the live session or clear its escrow UI until the
            // durable return state has been committed successfully.
            escrow.cancelSession(session.id);
        } catch (IOException failure) {
            plugin.getLogger().severe("[Trade] Could not persist cancellation for session "
                    + session.id + "; escrow remains locked for safe retry/restart recovery.");
            if (attempt < 5 && !closed && plugin.isEnabled()) {
                moduleContext.runTaskLater(
                        () -> cancelSession(session, reason, departingPlayer, attempt + 1), 100L);
            }
            return;
        }
        recordTradeAudit(session.first, session.firstName, "trade.session.cancel",
                session.second.toString(), "CANCELLED", "session=" + session.id + ", reason=" + safeAuditReason(reason));
        recordTradeAudit(session.second, session.secondName, "trade.session.cancel",
                session.first.toString(), "CANCELLED", "session=" + session.id + ", reason=" + safeAuditReason(reason));
        session.active = false;
        Player first = departingPlayer != null && departingPlayer.getUniqueId().equals(session.first)
                ? departingPlayer : Bukkit.getPlayer(session.first);
        Player second = departingPlayer != null && departingPlayer.getUniqueId().equals(session.second)
                ? departingPlayer : Bukkit.getPlayer(session.second);
        clearSlots(session.inventory, FIRST_OFFER_SLOTS);
        clearSlots(session.inventory, SECOND_OFFER_SLOTS);
        session.offerIds.clear();
        clearSession(session);
        if (first != null) {
            first.closeInventory();
            if (first.isOnline()) recoverPending(first);
            first.sendMessage(LEGACY_RED + reason + " Any escrowed items are being returned.");
        }
        if (second != null) {
            second.closeInventory();
            if (second.isOnline()) recoverPending(second);
            second.sendMessage(LEGACY_RED + reason + " Any escrowed items are being returned.");
        }
    }

    private void recordTradeAudit(UUID actorId, String actorName, String action,
                                   String target, String result, String details) {
        if (!(plugin instanceof Platinum platinum) || platinum.getAuditModule() == null) return;
        PostCommitAudit.record(
                () -> platinum.getAuditModule().audit().record(actorName, actorId, action, target, result, details),
                message -> plugin.getLogger().warning("[Trade] " + message));
    }

    private static String safeAuditReason(String reason) {
        if (reason == null) return "";
        String cleaned = reason.replaceAll("[\\p{Cntrl}]", " ").trim();
        return cleaned.length() <= 160 ? cleaned : cleaned.substring(0, 160);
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
        session.inventory.setItem(CANCEL_SLOT, button(Material.BARRIER, LEGACY_RED + "Cancel Trade"));
        session.inventory.setItem(17, button(Material.GRAY_STAINED_GLASS_PANE, LEGACY_DARK_GRAY + "Their offer"));
        session.inventory.setItem(18, button(Material.GRAY_STAINED_GLASS_PANE, LEGACY_DARK_GRAY + "Offer divider"));
        session.inventory.setItem(26, button(Material.PAPER, LEGACY_YELLOW + "Trading",
                "Shift-click items from your inventory to offer.",
                "Click an item in your offer to take it back.",
                "Any offer change resets both confirmations.",
                "Currency is not part of item-only trading yet."));
        session.inventory.setItem(27, button(Material.GRAY_STAINED_GLASS_PANE, LEGACY_DARK_GRAY + "Your inventory"));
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

    private boolean enabled() {
        return plugin.getConfig().getBoolean("core.trade.escrow-verified", false);
    }

    private void requireOpen() {
        if (closed) throw new IllegalStateException("Player trading is disabled.");
    }

    private static Component legacyComponent(String text) {
        return LegacyComponentSerializer.legacySection().deserialize(text == null ? "" : text);
    }

    private static ItemStack button(Material material, String name, String... lore) {
        ItemStack item = new ItemStack(material);
        var meta = item.getItemMeta();
        meta.customName(legacyComponent(name));
        if (lore.length > 0) meta.lore(java.util.Arrays.stream(lore).map(PlayerTradeService::legacyComponent).toList());
        item.setItemMeta(meta);
        return item;
    }


    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        recoverPending(event.getPlayer());
    }

    /** Called periodically and on login to finish pending trade item deliveries. */
    public void recoverOnlinePlayers() {
        if (closed) return;
        Set<String> activeIds = new HashSet<>();
        for (TradeSession session : new HashSet<>(activeTrades.values())) {
            if (session.active) activeIds.add(session.id);
        }
        try {
            escrow.cancelOrphanedSessions(activeIds);
        } catch (IOException failure) {
            plugin.getLogger().severe("[Trade] Could not cancel orphaned escrow sessions: " + failure.getMessage());
        }
        for (Player player : Bukkit.getOnlinePlayers()) recoverPending(player);
    }

    private void recoverPending(Player player) {
        if (player == null || !player.isOnline()) return;
        clearResolvedTradeDeliveryMarkers(player);
        clearResolvedTradeEscrowMarkers(player);
        cleanupCommittedSourceItems(player);
        for (TradeEscrowLedger.Offer offer : escrow.pendingFor(player.getUniqueId())) {
            MarkedInventoryReceipt.Status receipt = MarkedInventoryReceipt.inspect(
                    player.getInventory(), deliveryKey, offer.id(), offer.item());
            if (receipt == MarkedInventoryReceipt.Status.COMPLETE) {
                markTradeDelivered(offer.id(), player);
                continue;
            }
            if (receipt == MarkedInventoryReceipt.Status.CONFLICT) {
                plugin.getLogger().severe("[Trade] Delivery receipt " + offer.id()
                        + " conflicts with its stored item snapshot; manual review is required.");
                continue;
            }
            if (receipt == MarkedInventoryReceipt.Status.PARTIAL) {
                try {
                    removeItem(player, deliveryKey, offer.id());
                } catch (RuntimeException cleanupFailure) {
                    plugin.getLogger().severe("[Trade] Partial delivery " + offer.id()
                            + " could not be removed safely; recovery remains pending.");
                    continue;
                }
            }
            if (offer.state() == TradeEscrowLedger.OfferState.RETURN_PENDING
                    && offer.owner().equals(player.getUniqueId())) {
                ItemStack escrowed = findEscrowMarker(player, offer.id());
                if (escrowed != null) {
                    markTradeDelivered(offer.id(), player);
                    continue;
                }
                ItemStack source = player.getInventory().getItem(offer.sourceSlot());
                if (sameOriginal(source, offer.item())) {
                    markTradeDelivered(offer.id(), player);
                    continue;
                }
            }
            ItemStack delivery = offer.item().clone();
            var meta = delivery.getItemMeta();
            meta.getPersistentDataContainer().set(deliveryKey, PersistentDataType.STRING, offer.id());
            delivery.setItemMeta(meta);
            if (!canFit(player.getInventory(), List.of(delivery))) {
                player.sendMessage(LEGACY_YELLOW + "A trade item is waiting for enough inventory space.");
                continue;
            }
            Map<Integer, ItemStack> leftovers = player.getInventory().addItem(delivery);
            if (!leftovers.isEmpty()) {
                // Bukkit may partially insert a stack. Remove any marked fragment
                // before retrying so the durable offer remains all-or-nothing.
                try {
                    removeItem(player, deliveryKey, offer.id());
                } catch (RuntimeException cleanupFailure) {
                    plugin.getLogger().severe("[Trade] Partial delivery " + offer.id()
                            + " remains marked for safe retry: " + cleanupFailure.getMessage());
                }
                player.sendMessage(LEGACY_YELLOW + "A trade item is waiting for enough inventory space.");
                continue;
            }
            markTradeDelivered(offer.id(), player);
        }
    }

    private void cleanupCommittedSourceItems(Player owner) {
        for (TradeEscrowLedger.Offer offer : escrow.offersForOwner(owner.getUniqueId())) {
            if (offer.state() != TradeEscrowLedger.OfferState.DELIVERY_PENDING) continue;
            ItemStack marked = findEscrowMarker(owner, offer.id());
            if (marked != null) {
                removeItem(owner, escrowKey, offer.id());
                continue;
            }
            ItemStack source = owner.getInventory().getItem(offer.sourceSlot());
            if (sameOriginal(source, offer.item())) owner.getInventory().setItem(offer.sourceSlot(), null);
        }
    }

    private boolean sameOriginal(ItemStack current, ItemStack original) {
        return current != null && !current.getType().isAir()
                && current.getAmount() == original.getAmount() && current.isSimilar(original);
    }

    private ItemStack findEscrowMarker(Player player, String offerId) {
        for (ItemStack item : player.getInventory().getContents()) {
            if (item == null || !item.hasItemMeta()) continue;
            String marker = item.getItemMeta().getPersistentDataContainer()
                    .get(escrowKey, PersistentDataType.STRING);
            if (offerId.equals(marker)) return item;
        }
        return null;
    }

    private void clearResolvedTradeDeliveryMarkers(Player player) {
        for (ItemStack item : player.getInventory().getContents()) {
            if (item == null || !item.hasItemMeta()) continue;
            String offerId = item.getItemMeta().getPersistentDataContainer()
                    .get(deliveryKey, PersistentDataType.STRING);
            if (offerId == null) continue;
            try {
                if (escrow.state(offerId) == TradeEscrowLedger.OfferState.DELIVERED) {
                    removeItemMarker(player, deliveryKey, offerId);
                }
            } catch (RuntimeException invalid) {
                plugin.getLogger().warning("[Trade] Ignoring malformed trade delivery receipt.");
            }
        }
    }

    private void clearResolvedTradeEscrowMarkers(Player player) {
        for (ItemStack item : player.getInventory().getContents()) {
            if (item == null || !item.hasItemMeta()) continue;
            String offerId = item.getItemMeta().getPersistentDataContainer()
                    .get(escrowKey, PersistentDataType.STRING);
            if (offerId == null) continue;
            try {
                TradeEscrowLedger.Offer offer = escrow.offer(offerId);
                if (offer.state() != TradeEscrowLedger.OfferState.DELIVERED) continue;
                if (offer.recipient().equals(offer.owner())) {
                    removeItemMarker(player, escrowKey, offerId);
                } else {
                    removeItem(player, escrowKey, offerId);
                }
            } catch (RuntimeException invalid) {
                plugin.getLogger().warning("[Trade] Ignoring malformed escrow receipt.");
            }
        }
    }

    private void removeItemMarker(Player player, NamespacedKey key, String offerId) {
        ItemStack[] contents = player.getInventory().getContents();
        for (int slot = 0; slot < contents.length; slot++) {
            ItemStack item = contents[slot];
            if (item == null || !item.hasItemMeta()) continue;
            var meta = item.getItemMeta();
            String marker = meta.getPersistentDataContainer().get(key, PersistentDataType.STRING);
            if (!offerId.equals(marker)) continue;
            meta.getPersistentDataContainer().remove(key);
            item.setItemMeta(meta);
            player.getInventory().setItem(slot, item);
        }
    }

    private void removeItem(Player player, NamespacedKey key, String offerId) {
        ItemStack[] contents = player.getInventory().getContents();
        for (int slot = 0; slot < contents.length; slot++) {
            ItemStack item = contents[slot];
            if (item == null || !item.hasItemMeta()) continue;
            String marker = item.getItemMeta().getPersistentDataContainer().get(key, PersistentDataType.STRING);
            if (offerId.equals(marker)) player.getInventory().setItem(slot, null);
        }
    }

    private void markTradeDelivered(String offerId, Player player) {
        try {
            escrow.markDelivered(offerId);
            removeItemMarker(player, deliveryKey, offerId);
            removeItemMarker(player, escrowKey, offerId);
        } catch (IOException failure) {
            plugin.getLogger().severe("[Trade] Could not persist delivery receipt " + offerId
                    + "; its item marker remains for retry.");
        }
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
        private final String id;
        private final Map<Integer, String> offerIds = new HashMap<>();
        private final UUID first;
        private final UUID second;
        private final String firstName;
        private final String secondName;
        private Inventory inventory;
        private boolean firstConfirmed;
        private boolean secondConfirmed;
        private boolean active = true;

        private TradeSession(String id, UUID first, UUID second, String firstName, String secondName) {
            this.id = id;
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


/** Persistent item escrow ledger. Open sessions are cancelled safely on restart. */
final class TradeEscrowLedger {
    private static final int MAX_SESSIONS = 10_000;
    private static final int MAX_OFFERS = 100_000;
    private static final long MAXIMUM_FILE_BYTES = 16L * 1024L * 1024L;
    private final java.nio.file.Path file;
    private final org.bukkit.configuration.file.YamlConfiguration data =
            new org.bukkit.configuration.file.YamlConfiguration();

    TradeEscrowLedger(java.nio.file.Path file) throws java.io.IOException {
        this.file = java.util.Objects.requireNonNull(file, "file").toAbsolutePath().normalize();
        if (!isSafeLedgerPath(this.file) || !isSafeLedgerPath(backupPath())
                || !isSafeLedgerPath(temporaryPath()) || !isSafeLedgerPath(restoreTemporaryPath())) {
            throw new java.io.IOException("Trade escrow ledger paths are unsafe.");
        }
        java.nio.file.Files.createDirectories(this.file.getParent());
        if (!isSafeLedgerPath(this.file) || !isSafeLedgerPath(backupPath())
                || !isSafeLedgerPath(temporaryPath()) || !isSafeLedgerPath(backupTemporaryPath())
                || !isSafeLedgerPath(restoreTemporaryPath())) {
            throw new java.io.IOException("Trade escrow ledger paths became unsafe after directory creation.");
        }
        loadPrimaryOrBackup();
        cancelOrphanedSessions(java.util.Set.of());
    }

    /** Reject symlinks and non-regular files throughout the existing ledger path. */
    static boolean isSafeLedgerPath(java.nio.file.Path path) {
        if (path == null) return false;
        java.nio.file.Path current = path.toAbsolutePath().normalize();
        boolean first = true;
        while (current != null) {
            if (java.nio.file.Files.isSymbolicLink(current)) return false;
            if (java.nio.file.Files.exists(current, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
                if (first && !java.nio.file.Files.isRegularFile(current, java.nio.file.LinkOption.NOFOLLOW_LINKS)) return false;
                if (!first && !java.nio.file.Files.isDirectory(current, java.nio.file.LinkOption.NOFOLLOW_LINKS)) return false;
            }
            first = false;
            current = current.getParent();
        }
        return true;
    }

    private java.nio.file.Path temporaryPath() {
        return file.resolveSibling(file.getFileName() + ".tmp");
    }

    private java.nio.file.Path backupTemporaryPath() {
        return file.resolveSibling(file.getFileName() + ".bak.tmp");
    }

    private java.nio.file.Path restoreTemporaryPath() {
        return file.resolveSibling(file.getFileName() + ".restore.tmp");
    }

    private void loadPrimaryOrBackup() throws java.io.IOException {
        java.nio.file.Path backup = backupPath();
        if (!isSafeLedgerPath(file) || !isSafeLedgerPath(backup)
                || !isSafeLedgerPath(temporaryPath()) || !isSafeLedgerPath(restoreTemporaryPath())) {
            throw new java.io.IOException("Trade escrow ledger paths are unsafe.");
        }
        if (java.nio.file.Files.exists(file, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
            try {
                org.bukkit.configuration.file.YamlConfiguration loaded = loadStrict(file);
                validateLedger(loaded);
                data.loadFromString(loaded.saveToString());
                return;
            } catch (java.io.IOException primaryFailure) {
                if (!java.nio.file.Files.exists(backup, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
                    throw new java.io.IOException("Trade escrow ledger is invalid and no backup exists; offers were preserved.", primaryFailure);
                }
                try {
                    org.bukkit.configuration.file.YamlConfiguration recovered = loadStrict(backup);
                    validateLedger(recovered);
                    data.loadFromString(recovered.saveToString());
                    restoreBackup(backup);
                    return;
                } catch (java.io.IOException backupFailure) {
                    backupFailure.addSuppressed(primaryFailure);
                    throw new java.io.IOException("Trade escrow primary and backup are invalid; refusing to discard offers.", backupFailure);
                } catch (org.bukkit.configuration.InvalidConfigurationException invalidBackup) {
                    throw new java.io.IOException("Trade escrow backup could not be restored.", invalidBackup);
                }
            } catch (org.bukkit.configuration.InvalidConfigurationException invalid) {
                throw new java.io.IOException("Recovered trade escrow YAML could not be loaded.", invalid);
            }
        }
        if (java.nio.file.Files.exists(backup, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
            try {
                org.bukkit.configuration.file.YamlConfiguration recovered = loadStrict(backup);
                validateLedger(recovered);
                data.loadFromString(recovered.saveToString());
            } catch (org.bukkit.configuration.InvalidConfigurationException invalid) {
                throw new java.io.IOException("Trade escrow backup could not be loaded.", invalid);
            }
            restoreBackup(backup);
        }
    }

    private org.bukkit.configuration.file.YamlConfiguration loadStrict(java.nio.file.Path path)
            throws java.io.IOException {
        if (!isSafeLedgerPath(path) || !java.nio.file.Files.isRegularFile(path, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
            throw new java.io.IOException("Trade escrow is not a safe regular file: " + path.getFileName());
        }
        if (java.nio.file.Files.size(path) > MAXIMUM_FILE_BYTES) {
            throw new java.io.IOException("Trade escrow exceeds the 16 MiB size limit.");
        }
        org.bukkit.configuration.file.YamlConfiguration loaded =
                new org.bukkit.configuration.file.YamlConfiguration();
        try {
            loaded.loadFromString(SafeFileIO.decodeUtf8Strict(
                    SafeFileIO.readRegularFileNoFollow(path, MAXIMUM_FILE_BYTES)));
            return loaded;
        } catch (org.bukkit.configuration.InvalidConfigurationException invalid) {
            throw new java.io.IOException("Invalid trade escrow YAML: " + path.getFileName(), invalid);
        }
    }

    private java.nio.file.Path backupPath() {
        return file.resolveSibling(file.getFileName() + ".bak");
    }

    private void restoreBackup(java.nio.file.Path backup) throws java.io.IOException {
        java.nio.file.Path temporary = restoreTemporaryPath();
        if (!isSafeLedgerPath(file) || !isSafeLedgerPath(backup) || !isSafeLedgerPath(temporary)) {
            throw new java.io.IOException("Trade escrow restore paths are unsafe.");
        }
        try {
            SafeFileIO.copyRegularFileNoFollow(backup, temporary, MAXIMUM_FILE_BYTES);
            validateLedger(loadStrict(temporary));
            moveAtomically(temporary, file);
        } finally {
            java.nio.file.Files.deleteIfExists(temporary);
        }
    }

    synchronized String createSession(java.util.UUID first, java.util.UUID second) throws java.io.IOException {
        org.bukkit.configuration.ConfigurationSection sessions = data.getConfigurationSection("sessions");
        if (sessions != null && sessions.getKeys(false).size() >= MAX_SESSIONS) {
            throw new java.io.IOException("Trade escrow session limit reached.");
        }
        String id = java.util.UUID.randomUUID().toString();
        String path = sessionPath(id);
        mutateAndPersist(() -> {
            data.set(path + ".first", first.toString());
            data.set(path + ".second", second.toString());
            data.set(path + ".state", SessionState.OPEN.name());
        });
        return id;
    }

    synchronized String addOffer(String sessionId, java.util.UUID owner, int sourceSlot,
                                 org.bukkit.inventory.ItemStack item) throws java.io.IOException {
        String session = sessionPath(sessionId);
        if (SessionState.valueOf(data.getString(session + ".state", SessionState.CANCELLED.name()))
                != SessionState.OPEN) throw new IllegalStateException("Trade session is not open.");
        java.util.UUID first = java.util.UUID.fromString(data.getString(session + ".first"));
        java.util.UUID second = java.util.UUID.fromString(data.getString(session + ".second"));
        if (!owner.equals(first) && !owner.equals(second)) throw new IllegalArgumentException("Offer owner is not a participant.");
        if (sourceSlot < 0 || sourceSlot >= 36 || item == null || item.getType().isAir()) {
            throw new IllegalArgumentException("Invalid trade offer.");
        }
        org.bukkit.configuration.ConfigurationSection all = data.getConfigurationSection("sessions");
        int count = 0;
        if (all != null) for (String id : all.getKeys(false)) {
            org.bukkit.configuration.ConfigurationSection offers = data.getConfigurationSection("sessions." + id + ".offers");
            if (offers != null) count += offers.getKeys(false).size();
        }
        if (count >= MAX_OFFERS) throw new java.io.IOException("Trade escrow offer limit reached.");
        String offerId = java.util.UUID.randomUUID().toString();
        String path = session + ".offers." + offerId;
        mutateAndPersist(() -> {
            data.set(path + ".owner", owner.toString());
            data.set(path + ".source_slot", sourceSlot);
            data.set(path + ".item", item.clone());
            data.set(path + ".state", OfferState.OFFERED.name());
        });
        return offerId;
    }

    synchronized void returnOffer(String sessionId, String offerId) throws java.io.IOException {
        String path = offerPath(sessionId, offerId);
        if (OfferState.valueOf(data.getString(path + ".state")) != OfferState.OFFERED) {
            throw new IllegalStateException("Trade offer is no longer available.");
        }
        String owner = data.getString(path + ".owner");
        mutateAndPersist(() -> {
            data.set(path + ".recipient", owner);
            data.set(path + ".state", OfferState.RETURN_PENDING.name());
        });
    }

    synchronized void commitSession(String sessionId) throws java.io.IOException {
        String path = sessionPath(sessionId);
        if (SessionState.valueOf(data.getString(path + ".state")) != SessionState.OPEN) {
            throw new IllegalStateException("Trade session is not open.");
        }
        java.util.UUID first = java.util.UUID.fromString(data.getString(path + ".first"));
        java.util.UUID second = java.util.UUID.fromString(data.getString(path + ".second"));
        mutateAndPersist(() -> {
            org.bukkit.configuration.ConfigurationSection offers = data.getConfigurationSection(path + ".offers");
            if (offers != null) for (String id : offers.getKeys(false)) {
                String offer = path + ".offers." + id;
                if (OfferState.valueOf(data.getString(offer + ".state")) != OfferState.OFFERED) continue;
                java.util.UUID owner = java.util.UUID.fromString(data.getString(offer + ".owner"));
                data.set(offer + ".recipient", owner.equals(first) ? second.toString() : first.toString());
                data.set(offer + ".state", OfferState.DELIVERY_PENDING.name());
            }
            data.set(path + ".state", SessionState.COMMITTED.name());
        });
    }

    synchronized void cancelSession(String sessionId) throws java.io.IOException {
        mutateAndPersist(() -> cancel(sessionPath(sessionId)));
    }

    synchronized void cancelOrphanedSessions(java.util.Set<String> activeSessionIds) throws java.io.IOException {
        org.bukkit.configuration.ConfigurationSection sessions = data.getConfigurationSection("sessions");
        if (sessions == null) return;
        String snapshot = data.saveToString();
        boolean changed = false;
        for (String id : sessions.getKeys(false)) {
            String path = sessionPath(id);
            if (SessionState.valueOf(data.getString(path + ".state", SessionState.CANCELLED.name()))
                    != SessionState.OPEN || activeSessionIds.contains(id)) continue;
            cancel(path);
            changed = true;
        }
        if (changed) persistOrRestore(snapshot);
    }

    private void cancel(String path) {
        if (SessionState.valueOf(data.getString(path + ".state")) != SessionState.OPEN) return;
        org.bukkit.configuration.ConfigurationSection offers = data.getConfigurationSection(path + ".offers");
        if (offers != null) for (String id : offers.getKeys(false)) {
            String offer = path + ".offers." + id;
            if (OfferState.valueOf(data.getString(offer + ".state")) != OfferState.OFFERED) continue;
            String owner = data.getString(offer + ".owner");
            data.set(offer + ".recipient", owner);
            data.set(offer + ".state", OfferState.RETURN_PENDING.name());
        }
        data.set(path + ".state", SessionState.CANCELLED.name());
    }

    synchronized java.util.List<Offer> pendingFor(java.util.UUID recipient) {
        java.util.List<Offer> result = new java.util.ArrayList<>();
        org.bukkit.configuration.ConfigurationSection sessions = data.getConfigurationSection("sessions");
        if (sessions == null) return result;
        for (String sessionId : sessions.getKeys(false)) {
            String session = sessionPath(sessionId);
            org.bukkit.configuration.ConfigurationSection offers = data.getConfigurationSection(session + ".offers");
            if (offers == null) continue;
            for (String id : offers.getKeys(false)) {
                String path = session + ".offers." + id;
                OfferState state = OfferState.valueOf(data.getString(path + ".state"));
                if (state != OfferState.RETURN_PENDING && state != OfferState.DELIVERY_PENDING) continue;
                if (!recipient.toString().equals(data.getString(path + ".recipient"))) continue;
                result.add(readOffer(sessionId, id, path, state));
            }
        }
        return java.util.List.copyOf(result);
    }

    synchronized java.util.List<Offer> offersForOwner(java.util.UUID owner) {
        java.util.List<Offer> result = new java.util.ArrayList<>();
        org.bukkit.configuration.ConfigurationSection sessions = data.getConfigurationSection("sessions");
        if (sessions == null) return result;
        for (String sessionId : sessions.getKeys(false)) {
            String session = sessionPath(sessionId);
            org.bukkit.configuration.ConfigurationSection offers = data.getConfigurationSection(session + ".offers");
            if (offers == null) continue;
            for (String id : offers.getKeys(false)) {
                String path = session + ".offers." + id;
                if (!owner.toString().equals(data.getString(path + ".owner"))) continue;
                OfferState state = OfferState.valueOf(data.getString(path + ".state"));
                if (state == OfferState.DELIVERY_PENDING) result.add(readOffer(sessionId, id, path, state));
            }
        }
        return java.util.List.copyOf(result);
    }

    synchronized Offer offer(String offerId) {
        String path = findOfferPath(offerId);
        String[] parts = path.split("\\.");
        String sessionId = parts[1];
        OfferState state = OfferState.valueOf(data.getString(path + ".state"));
        return readOffer(sessionId, offerId, path, state);
    }

    synchronized OfferState state(String offerId) {
        return offer(offerId).state();
    }

    synchronized void markDelivered(String offerId) throws java.io.IOException {
        String path = findOfferPath(offerId);
        OfferState state = OfferState.valueOf(data.getString(path + ".state"));
        if (state != OfferState.RETURN_PENDING && state != OfferState.DELIVERY_PENDING) {
            throw new IllegalStateException("Trade offer is not awaiting delivery.");
        }
        mutateAndPersist(() -> data.set(path + ".state", OfferState.DELIVERED.name()));
    }

    private Offer readOffer(String sessionId, String id, String path, OfferState state) {
        org.bukkit.inventory.ItemStack item = data.getItemStack(path + ".item");
        if (item == null) throw new IllegalStateException("Trade escrow offer has no item snapshot.");
        return new Offer(sessionId, id, java.util.UUID.fromString(data.getString(path + ".owner")),
                java.util.UUID.fromString(data.getString(path + ".recipient")),
                data.getInt(path + ".source_slot"), item.clone(), state);
    }

    private String findOfferPath(String offerId) {
        org.bukkit.configuration.ConfigurationSection sessions = data.getConfigurationSection("sessions");
        if (sessions != null) for (String sessionId : sessions.getKeys(false)) {
            String path = sessionPath(sessionId) + ".offers." + offerId;
            if (data.contains(path + ".state")) return path;
        }
        throw new IllegalArgumentException("Unknown trade offer.");
    }

    private String offerPath(String sessionId, String offerId) {
        String path = sessionPath(sessionId) + ".offers." + offerId;
        if (!data.contains(path + ".state")) throw new IllegalArgumentException("Unknown trade offer.");
        return path;
    }

    private String sessionPath(String id) {
        if (id == null || !id.matches("[a-fA-F0-9-]{36}")) throw new IllegalArgumentException("Invalid trade session ID.");
        return "sessions." + id;
    }


    private void mutateAndPersist(Runnable mutation) throws java.io.IOException {
        String snapshot = data.saveToString();
        mutation.run();
        persistOrRestore(snapshot);
    }

    private void persistOrRestore(String snapshot) throws java.io.IOException {
        try {
            persist();
        } catch (java.io.IOException failure) {
            try {
                data.loadFromString(snapshot);
            } catch (org.bukkit.configuration.InvalidConfigurationException restoreFailure) {
                failure.addSuppressed(restoreFailure);
            }
            throw failure;
        }
    }

    private void persist() throws java.io.IOException {
        java.nio.file.Path backup = backupPath();
        java.nio.file.Path temporary = temporaryPath();
        java.nio.file.Path backupTemporary = backupTemporaryPath();
        if (!isSafeLedgerPath(file) || !isSafeLedgerPath(backup)
                || !isSafeLedgerPath(temporary) || !isSafeLedgerPath(backupTemporary)
                || !isSafeLedgerPath(restoreTemporaryPath())) {
            throw new java.io.IOException("Trade escrow ledger paths are unsafe.");
        }
        try {
            validateLedger(data);
            byte[] snapshot = data.saveToString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
            if (snapshot.length > MAXIMUM_FILE_BYTES) throw new java.io.IOException("Trade escrow ledger exceeds the 16 MiB size limit.");
            SafeFileIO.writeRegularFileNoFollow(temporary, snapshot, MAXIMUM_FILE_BYTES);
            validateLedger(loadStrict(temporary));
            if (java.nio.file.Files.exists(file, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
                validateLedger(loadStrict(file));
                SafeFileIO.copyRegularFileNoFollow(file, backupTemporary, MAXIMUM_FILE_BYTES);
                validateLedger(loadStrict(backupTemporary));
                moveAtomically(backupTemporary, backup);
            }
            moveAtomically(temporary, file);
        } finally {
            java.nio.file.Files.deleteIfExists(temporary);
            java.nio.file.Files.deleteIfExists(backupTemporary);
        }
    }

    private static void validateLedger(org.bukkit.configuration.file.YamlConfiguration yaml) throws java.io.IOException {
        org.bukkit.configuration.ConfigurationSection sessions = yaml.getConfigurationSection("sessions");
        if (sessions == null) {
            if (!yaml.getKeys(false).isEmpty()) throw new java.io.IOException("Trade escrow ledger has an unexpected structure.");
            return;
        }
        if (yaml.getKeys(false).stream().anyMatch(key -> !key.equals("sessions")) || sessions.getKeys(false).size() > MAX_SESSIONS)
            throw new java.io.IOException("Trade escrow ledger root or session count is invalid.");
        int totalOffers = 0;
        for (String sessionId : sessions.getKeys(false)) {
            try {
                if (!java.util.UUID.fromString(sessionId).toString().equalsIgnoreCase(sessionId)) throw new IllegalArgumentException("Invalid session ID.");
                String path = "sessions." + sessionId;
                java.util.UUID first = java.util.UUID.fromString(yaml.getString(path + ".first", ""));
                java.util.UUID second = java.util.UUID.fromString(yaml.getString(path + ".second", ""));
                if (first.equals(second)) throw new IllegalArgumentException("Participants must differ.");
                SessionState.valueOf(yaml.getString(path + ".state", ""));
                org.bukkit.configuration.ConfigurationSection offers = yaml.getConfigurationSection(path + ".offers");
                if (offers == null) continue;
                totalOffers += offers.getKeys(false).size();
                if (totalOffers > MAX_OFFERS) throw new java.io.IOException("Trade escrow offer limit exceeded.");
                for (String offerId : offers.getKeys(false)) {
                    if (!java.util.UUID.fromString(offerId).toString().equalsIgnoreCase(offerId)) throw new IllegalArgumentException("Invalid offer ID.");
                    String offer = path + ".offers." + offerId;
                    java.util.UUID owner = java.util.UUID.fromString(yaml.getString(offer + ".owner", ""));
                    if (!owner.equals(first) && !owner.equals(second)) throw new IllegalArgumentException("Offer owner is not a participant.");
                    int slot = yaml.getInt(offer + ".source_slot", -1);
                    if (slot < 0 || slot >= 36) throw new IllegalArgumentException("Invalid source slot.");
                    OfferState state = OfferState.valueOf(yaml.getString(offer + ".state", ""));
                    if (state != OfferState.OFFERED) java.util.UUID.fromString(yaml.getString(offer + ".recipient", ""));
                    org.bukkit.inventory.ItemStack item = yaml.getItemStack(offer + ".item");
                    if (item == null || item.getType().isAir() || item.getAmount() < 1) throw new IllegalArgumentException("Invalid item snapshot.");
                }
            } catch (IllegalArgumentException invalid) {
                throw new java.io.IOException("Trade escrow session or offer is semantically invalid: " + sessionId, invalid);
            }
        }
    }

    private void moveAtomically(java.nio.file.Path source, java.nio.file.Path destination)
            throws java.io.IOException {
        try {
            java.nio.file.Files.move(source, destination,
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                    java.nio.file.StandardCopyOption.ATOMIC_MOVE);
        } catch (java.nio.file.AtomicMoveNotSupportedException unsupported) {
            throw new java.io.IOException("Atomic trade escrow replacement is unavailable; refusing a non-atomic write.", unsupported);
        }
    }
    enum SessionState { OPEN, COMMITTED, CANCELLED }
    enum OfferState { OFFERED, RETURN_PENDING, DELIVERY_PENDING, DELIVERED }
    record Offer(String sessionId, String id, java.util.UUID owner, java.util.UUID recipient,
                 int sourceSlot, org.bukkit.inventory.ItemStack item, OfferState state) { }
}
