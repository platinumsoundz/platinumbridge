package com.platinum.core.death;

import com.platinum.Platinum;
import com.platinum.core.setup.TestModeStorageScope;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.Sign;
import org.bukkit.block.sign.Side;
import org.bukkit.block.TileState;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.block.BlockBurnEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.event.inventory.InventoryPickupItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Durable, non-expiring death recovery. The YAML record is authoritative;
 * the physical chest/sign are protected markers, not a second item store.
 * Ambiguous interrupted claims are held for manual review and never replayed.
 */
public final class TombstoneService implements Listener {
    private static final long MAX_FILE_BYTES = 2L * 1024L * 1024L;
    private static final int MAX_RECORDS = 2_000;
    private static final int MAX_ITEMS = 45;
    private static final int LIST_PAGE_SIZE = 20;
    private static final long MAX_TOTAL_STORAGE_BYTES = 32L * 1024L * 1024L;
    private final Platinum plugin;
    private final Path directory;
    private final NamespacedKey markerKey;
    private final Map<UUID, Tombstone> records = new HashMap<>();
    private final ClaimInventoryAdder claimInventoryAdder;

    /** Narrow inventory boundary for reproducible partial/uncertain claim tests. */
    @FunctionalInterface
    interface ClaimInventoryAdder {
        Map<Integer, ItemStack> add(Player actor, ItemStack... items);
    }

    public TombstoneService(Platinum plugin) {
        this(plugin, Objects.requireNonNull(plugin, "plugin").storageScope());
    }

    /**
     * Bootstrap-owned death recovery follows the same immutable scope as the
     * module registry. It is deliberately unavailable in TEST until vanilla
     * player inventories, world markers and claim recovery are isolated.
     */
    public TombstoneService(Platinum plugin, TestModeStorageScope storageScope) {
        this(plugin, liveDirectory(plugin, storageScope),
                (actor, items) -> actor.getInventory().addItem(items));
    }

    private static Path liveDirectory(Platinum plugin, TestModeStorageScope storageScope) {
        Objects.requireNonNull(plugin, "plugin");
        requireLiveScope(storageScope);
        return plugin.getDataFolder().toPath().resolve("tombstones");
    }

    static void requireLiveScope(TestModeStorageScope storageScope) {
        Objects.requireNonNull(storageScope, "storageScope");
        if (storageScope.isTest()) {
            throw new IllegalStateException("Tombstone recovery is disabled in Test Mode until player inventories, world markers and claim recovery are isolated.");
        }
    }

    /** Test seam for an explicit storage directory; production behaviour is unchanged. */
    TombstoneService(Platinum plugin, Path directory) {
        this(plugin, directory, (actor, items) -> actor.getInventory().addItem(items));
    }

    /** Test seam for controlled inventory outcomes at the real claim boundary. */
    TombstoneService(Platinum plugin, Path directory, ClaimInventoryAdder claimInventoryAdder) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.directory = Objects.requireNonNull(directory, "directory");
        this.claimInventoryAdder = Objects.requireNonNull(claimInventoryAdder, "claimInventoryAdder");
        // Keep the existing persistent-data namespace stable across the
        // plugin descriptor rename; old world markers must remain readable.
        this.markerKey = com.platinum.core.persistence.PersistentDataKeys.key("tombstone_id");
        loadAll();
    }

    public record Summary(UUID id, UUID owner, long createdAt, String cause,
                          String worldName, int x, int y, int z, int itemStacks,
                          boolean claimPending, UUID pendingActor) { }

    static final class Tombstone {
        final UUID id;
        final UUID owner;
        final String ownerName;
        final long createdAt;
        final String cause;
        final UUID worldId;
        final String worldName;
        final int x, y, z;
        final List<ItemStack> items;
        boolean claimPending;
        UUID pendingActor;
        final List<ItemStack> pendingItems = new ArrayList<>();

        Tombstone(UUID id, UUID owner, String ownerName, long createdAt, String cause,
                          UUID worldId, String worldName, int x, int y, int z,
                          List<ItemStack> items) {
            this.id = id; this.owner = owner;
            this.ownerName = ownerName == null || ownerName.isBlank() ? owner.toString().substring(0, 8) : ownerName;
            this.createdAt = createdAt;
            this.cause = cause; this.worldId = worldId; this.worldName = worldName;
            this.x = x; this.y = y; this.z = z; this.items = new ArrayList<>(items);
        }
    }

    private static final class GraveHolder implements InventoryHolder {
        private final UUID tombstoneId;
        private Inventory inventory;
        private GraveHolder(UUID tombstoneId) { this.tombstoneId = tombstoneId; }
        private UUID tombstoneId() { return tombstoneId; }
        @Override public Inventory getInventory() { return inventory; }
    }

    public void emergencyRespawn(Player player) {
        if (player == null || !player.isOnline()
                || !plugin.getConfig().getBoolean("core.death-recovery.enabled", false)
                || !plugin.getConfig().getBoolean("core.death-recovery.emergency-respawn.enabled", false)
                || !plugin.getConfig().getBoolean("core.death-recovery.tombstones.enabled", false)) return;
        player.setHealth(0.0);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlayerDeath(PlayerDeathEvent event) {
        if (!plugin.getConfig().getBoolean("core.death-recovery.enabled", false)
                || !plugin.getConfig().getBoolean("core.death-recovery.tombstones.enabled", false)) return;
        captureDeath(event.getEntity(), event.getDrops());
    }

    /**
     * Captures eligible drops through the same durable path used by the Bukkit
     * death listener. Package scope permits service-level failure and restart
     * tests without manufacturing a Paper event implementation.
     */
    boolean captureDeath(Player player, List<ItemStack> eventDrops) {
        if (player == null || eventDrops == null
                || !plugin.getConfig().getBoolean("core.death-recovery.enabled", false)
                || !plugin.getConfig().getBoolean("core.death-recovery.tombstones.enabled", false)) return false;
        NamespacedKey menuItemKey = com.platinum.core.persistence.PersistentDataKeys.key("menu_item");
        if (records.size() >= MAX_RECORDS) {
            plugin.getLogger().severe("[Tombstones] Record cap reached; vanilla death drops were left untouched.");
            return false;
        }
        List<ItemStack> drops = eventDrops.stream()
                .filter(Objects::nonNull).filter(item -> !item.getType().isAir())
                .filter(item -> item.getItemMeta() == null
                        || !item.getItemMeta().getPersistentDataContainer().has(menuItemKey, PersistentDataType.BYTE))
                .map(ItemStack::clone).toList();
        if (drops.isEmpty() || drops.size() > MAX_ITEMS) return false;
        Location death = player.getLocation().clone();
        World deathWorld = death.getWorld();
        if (deathWorld == null) return false;
        UUID id = UUID.randomUUID();
        String cause = readableCause(player);
        Tombstone record = new Tombstone(id, player.getUniqueId(), player.getName(), System.currentTimeMillis(),
                cause, deathWorld.getUID(), deathWorld.getName(),
                death.getBlockX(), death.getBlockY(), death.getBlockZ(), drops);
        try {
            save(record);
        } catch (IOException | RuntimeException failure) {
            plugin.getLogger().severe("[Tombstones] Could not durably secure death drops for "
                    + player.getUniqueId() + "; vanilla drops were left untouched: " + failure.getMessage());
            return false;
        }
        records.put(id, record);
        // Clear only after the durable copy is committed. If persistence fails,
        // vanilla drops remain the only recoverable copy.
        eventDrops.clear();
        try { placeMarker(record, death); }
        catch (RuntimeException markerFailure) {
            plugin.getLogger().warning("[Tombstones] Durable tombstone " + id
                    + " has no physical marker; use /grave open " + id + ": " + markerFailure.getMessage());
        }
        player.sendMessage("Your items have been secured in tombstone " + id
                + ". Only you can access it for 10 minutes; it remains until claimed.");
        return true;
    }

    @EventHandler(ignoreCancelled = true)
    public void onMarkerInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK
                || event.getClickedBlock() == null || !isMarker(event.getClickedBlock())) return;
        event.setCancelled(true);
        UUID id = markerId(event.getClickedBlock());
        if (id == null) return;
        open(event.getPlayer(), id);
    }

    public boolean open(Player actor, UUID id) {
        Tombstone record = records.get(id);
        if (record == null) {
            actor.sendMessage("That tombstone could not be found.");
            return false;
        }
        if (record.claimPending) {
            actor.sendMessage("This tombstone has an interrupted claim and is locked for manual recovery review.");
            return false;
        }
        if (!TombstoneAccessRules.mayAccess(record.owner, actor.getUniqueId(),
                record.createdAt, System.currentTimeMillis())) {
            long remaining = TombstoneAccessRules.remainingOwnerProtectionMillis(
                    record.createdAt, System.currentTimeMillis());
            actor.sendMessage("This tombstone is owner-protected for another "
                    + Math.max(1L, (remaining + 999L) / 1000L) + " seconds.");
            return false;
        }
        GraveHolder holder = new GraveHolder(id);
        Inventory inventory = Bukkit.createInventory(holder, 54,
                Component.text("Tombstone • " + record.owner.toString().substring(0, 8)));
        holder.inventory = inventory;
        for (int i = 0; i < Math.min(45, record.items.size()); i++) {
            inventory.setItem(i, record.items.get(i).clone());
        }
        inventory.setItem(49, named(Material.HOPPER, "Claim all items"));
        inventory.setItem(53, named(Material.BARRIER, "Close"));
        actor.openInventory(inventory);
        return true;
    }

    @EventHandler(ignoreCancelled = true)
    public void onTombstoneInventoryDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof GraveHolder) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onTombstoneInventoryClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof GraveHolder holder)) return;
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)
                || event.getClickedInventory() != event.getView().getTopInventory()) return;
        Tombstone record = records.get(holder.tombstoneId());
        if (record == null || record.claimPending) {
            player.closeInventory();
            player.sendMessage("This tombstone is unavailable or requires recovery review.");
            return;
        }
        if (event.getRawSlot() == 53) {
            player.closeInventory();
            return;
        }
        if (event.getRawSlot() == 49) {
            List<Integer> allSlots = new ArrayList<>();
            for (int i = 0; i < record.items.size(); i++) allSlots.add(i);
            claim(player, record, allSlots);
            return;
        }
        int slot = event.getRawSlot();
        if (slot < 0 || slot >= Math.min(45, record.items.size())) return;
        claim(player, record, List.of(slot));
    }

    void claim(Player actor, UUID tombstoneId, List<Integer> requestedIndexes) {
        Tombstone record = records.get(tombstoneId);
        if (record == null) {
            actor.sendMessage("That tombstone could not be found.");
            return;
        }
        claim(actor, record, requestedIndexes);
    }

    void claim(Player actor, Tombstone record, List<Integer> requestedIndexes) {
        if (!TombstoneAccessRules.mayAccess(record.owner, actor.getUniqueId(),
                record.createdAt, System.currentTimeMillis())) {
            actor.sendMessage("The owner-only protection window is still active.");
            return;
        }
        List<Integer> indexes = new ArrayList<>(requestedIndexes.stream().distinct()
                .filter(i -> i >= 0 && i < record.items.size()).sorted().toList());
        if (indexes.isEmpty()) return;
        List<ItemStack> transfer = indexes.stream().map(i -> record.items.get(i).clone()).toList();
        if (!canFit(actor, transfer)) {
            actor.sendMessage("Make enough room in your inventory before claiming these items.");
            return;
        }
        record.claimPending = true;
        record.pendingActor = actor.getUniqueId();
        record.pendingItems.clear();
        transfer.forEach(item -> record.pendingItems.add(item.clone()));
        TombstoneClaimFlow.Outcome outcome = TombstoneClaimFlow.execute(
                () -> {
                    try {
                        save(record); // durable intent before removing the source items
                        return true;
                    } catch (IOException | RuntimeException failure) {
                        plugin.getLogger().severe("[Tombstones] Claim intent could not be saved for "
                                + record.id + ": " + failure.getMessage());
                        return false;
                    }
                },
                () -> {
                    indexes.sort(Comparator.reverseOrder());
                    for (int index : indexes) record.items.remove(index);
                    try {
                        save(record); // source record now excludes the in-flight delivery
                        return true;
                    } catch (IOException | RuntimeException failure) {
                        plugin.getLogger().severe("[Tombstones] Claim source update failed for "
                                + record.id + ": " + failure.getMessage());
                        return false;
                    }
                },
                () -> {
                    try {
                        boolean delivered = TombstoneInventoryDelivery.deliver(
                                items -> claimInventoryAdder.add(actor, items), transfer);
                        if (!delivered) {
                            plugin.getLogger().severe("[Tombstones] Inventory delivery was incomplete for "
                                    + record.id + "; the pending claim is locked for manual review.");
                            return false;
                        }
                        return true;
                    } catch (RuntimeException deliveryFailure) {
                        plugin.getLogger().severe("[Tombstones] Inventory delivery became uncertain for "
                                + record.id + ": " + deliveryFailure.getMessage());
                        return false;
                    }
                },
                () -> {
                    record.claimPending = false;
                    record.pendingActor = null;
                    record.pendingItems.clear();
                    try {
                        save(record);
                        return true;
                    } catch (IOException | RuntimeException failure) {
                        // Restore the in-memory pending payload to match the last durable record.
                        record.claimPending = true;
                        record.pendingActor = actor.getUniqueId();
                        record.pendingItems.clear();
                        transfer.forEach(item -> record.pendingItems.add(item.clone()));
                        plugin.getLogger().severe("[Tombstones] Final claim receipt failed for "
                                + record.id + ": " + failure.getMessage());
                        return false;
                    }
                });

        if (outcome == TombstoneClaimFlow.Outcome.INTENT_FAILED) {
            record.claimPending = false;
            record.pendingActor = null;
            record.pendingItems.clear();
            actor.sendMessage("The claim could not be safely prepared. No items were transferred.");
            return;
        }
        if (outcome == TombstoneClaimFlow.Outcome.SOURCE_UPDATE_FAILED) {
            actor.sendMessage("The claim is locked for manual recovery. No items were transferred.");
            return;
        }
        if (outcome == TombstoneClaimFlow.Outcome.DELIVERY_UNCERTAIN) {
            actor.sendMessage("The transfer became incomplete. This tombstone is locked for manual recovery review.");
            return;
        }
        if (outcome == TombstoneClaimFlow.Outcome.RECEIPT_FAILED) {
            actor.sendMessage("Items were transferred, but the final receipt could not be saved. Keep your inventory unchanged and contact an administrator for reconciliation.");
            return;
        }

        // The receipt is now durable. Marker cleanup and player messaging are
        // presentation work, not part of the item-transfer transaction: their
        // failure must never turn a committed claim back into a pending claim.
        if (record.items.isEmpty()) {
            try {
                removeMarker(record);
            } catch (RuntimeException markerFailure) {
                plugin.getLogger().warning("[Tombstones] Claim receipt is committed, but marker cleanup failed for "
                        + record.id + ": " + markerFailure.getMessage());
            }
        }
        actor.sendMessage("Tombstone items claimed. The tombstone record is retained permanently.");
        actor.closeInventory();
    }

    public List<Summary> list(UUID owner, boolean includePublic) {
        return list(owner, includePublic, 0);
    }

    public List<Summary> list(UUID owner, boolean includePublic, int page) {
        long offset = (long) Math.max(0, page) * LIST_PAGE_SIZE;
        return records.values().stream()
                .filter(r -> includePublic || r.owner.equals(owner))
                .sorted(Comparator.comparingLong((Tombstone r) -> r.createdAt).reversed())
                .skip(offset).limit(LIST_PAGE_SIZE)
                .map(r -> new Summary(r.id, r.owner, r.createdAt, r.cause, r.worldName,
                        r.x, r.y, r.z, r.claimPending ? r.pendingItems.size() : r.items.size(),
                        r.claimPending, r.pendingActor)).toList();
    }

    public int ownedCount(UUID owner) {
        return (int) records.values().stream().filter(r -> r.owner.equals(owner)).count();
    }

    public List<Summary> recoveryQueue() {
        return records.values().stream().filter(r -> r.claimPending)
                .map(r -> new Summary(r.id, r.owner, r.createdAt, r.cause, r.worldName,
                        r.x, r.y, r.z, r.pendingItems.size(), true, r.pendingActor)).toList();
    }

    /** Lists only graves whose ten-minute owner-only window has elapsed. */
    public List<Summary> publicList() {
        return publicList(0);
    }

    public List<Summary> publicList(int page) {
        long now = System.currentTimeMillis();
        long offset = (long) Math.max(0, page) * LIST_PAGE_SIZE;
        return records.values().stream()
                .filter(r -> !r.claimPending
                        && !TombstoneAccessRules.ownerProtectionActive(r.createdAt, now))
                .sorted(Comparator.comparingLong((Tombstone r) -> r.createdAt).reversed())
                .skip(offset).limit(LIST_PAGE_SIZE)
                .map(r -> new Summary(r.id, r.owner, r.createdAt, r.cause, r.worldName,
                        r.x, r.y, r.z, r.items.size(), false, null)).toList();
    }

    public int publicCount() {
        long now = System.currentTimeMillis();
        return (int) records.values().stream()
                .filter(r -> !r.claimPending
                        && !TombstoneAccessRules.ownerProtectionActive(r.createdAt, now)).count();
    }

    public List<String> recoveryDetails(UUID id) {
        Tombstone record = records.get(id);
        if (record == null || !record.claimPending) return List.of();
        List<String> details = new ArrayList<>();
        for (ItemStack item : record.pendingItems) {
            details.add(item.getType().name() + " x" + item.getAmount());
        }
        return List.copyOf(details);
    }

    private boolean canFit(Player player, List<ItemStack> additions) {
        return TombstoneInventoryCapacity.canFit(
                player.getInventory().getStorageContents(), additions);
    }

    private void placeMarker(Tombstone record, Location death) {
        World world = death.getWorld();
        for (int radius = 0; radius <= 4; radius++) {
            for (int dx = -radius; dx <= radius; dx++) for (int dz = -radius; dz <= radius; dz++) {
                if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                int x = death.getBlockX() + dx, z = death.getBlockZ() + dz;
                if (!world.isChunkLoaded(x >> 4, z >> 4)) continue;
                for (int y = Math.max(world.getMinHeight() + 1, death.getBlockY() - 2);
                     y <= Math.min(world.getMaxHeight() - 2, death.getBlockY() + 2); y++) {
                    Block floor = world.getBlockAt(x, y - 1, z);
                    Block chest = world.getBlockAt(x, y, z);
                    if (!floor.getType().isSolid() || !chest.getType().isAir()
                            || !world.getWorldBorder().isInside(chest.getLocation())
                            || !outsideClaims(chest.getLocation())) continue;
                    Block signBlock = null;
                    int[][] sides = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
                    for (int[] side : sides) {
                        int sx = x + side[0], sz = z + side[1];
                        if (!world.isChunkLoaded(sx >> 4, sz >> 4)) continue;
                        Block candidate = world.getBlockAt(sx, y, sz);
                        Block support = world.getBlockAt(sx, y - 1, sz);
                        if (candidate.getType().isAir() && support.getType().isSolid()
                                && world.getWorldBorder().isInside(candidate.getLocation())
                                && outsideClaims(candidate.getLocation())) {
                            signBlock = candidate;
                            break;
                        }
                    }
                    if (signBlock == null) continue;
                    chest.setType(Material.CHEST, false);
                    boolean chestTagged = false;
                    if (chest.getState() instanceof TileState tile) {
                        tile.getPersistentDataContainer().set(markerKey, PersistentDataType.STRING, record.id.toString());
                        chestTagged = tile.update(true, false);
                    }
                    if (!chestTagged) {
                        chest.setType(Material.AIR, false);
                        continue;
                    }
                    signBlock.setType(Material.OAK_SIGN, false);
                    boolean signTagged = false;
                    if (signBlock.getState() instanceof Sign sign) {
                        var front = sign.getSide(Side.FRONT);
                        front.line(0, Component.text("Tombstone"));
                        front.line(1, Component.text(record.ownerName.length() > 15 ? record.ownerName.substring(0, 15) : record.ownerName));
                        front.line(2, Component.text(record.cause.length() > 15 ? record.cause.substring(0, 15) : record.cause));
                        front.line(3, Component.text(java.time.format.DateTimeFormatter.ofPattern("MM-dd HH:mm")
                                .withZone(java.time.ZoneId.systemDefault())
                                .format(java.time.Instant.ofEpochMilli(record.createdAt))));
                        sign.getPersistentDataContainer().set(markerKey, PersistentDataType.STRING, record.id.toString());
                        signTagged = sign.update(true, false);
                    }
                    // The chest remains a valid marker if the sign cannot be
                    // persisted; never leave an untagged sign beside it.
                    if (!signTagged) signBlock.setType(Material.AIR, false);
                    return;
                }
            }
        }
        plugin.getLogger().warning("[Tombstones] No safe physical marker location for " + record.id
                + "; items remain available through /grave.");
    }

    private boolean outsideClaims(Location location) {
        try {
            if (plugin.getConfig().getBoolean("core.modules.properties.enabled", true)
                    && plugin.getConfig().getBoolean("core.properties.enabled", true)
                    && plugin.getPropertyModule().service().claimAt(location) != null) return false;
            return true;
        } catch (RuntimeException unavailable) {
            return false;
        }
    }

    private boolean isMarker(Block block) {
        // A malformed marker UUID must still protect the block. Treat marker-key
        // presence as authoritative for protection; UUID parsing is only needed
        // when resolving a tombstone for interaction or cleanup.
        if (!(block.getState() instanceof TileState tile)) return false;
        return tile.getPersistentDataContainer().has(markerKey, PersistentDataType.STRING);
    }
    private UUID markerId(Block block) {
        if (!(block.getState() instanceof TileState tile)) return null;
        String raw = tile.getPersistentDataContainer().get(markerKey, PersistentDataType.STRING);
        if (raw == null) return null;
        try { return UUID.fromString(raw); } catch (IllegalArgumentException ignored) { return null; }
    }

    private void removeMarker(Tombstone record) {
        World world = Bukkit.getWorld(record.worldId);
        if (world == null || !world.isChunkLoaded(record.x >> 4, record.z >> 4)) return;
        for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) {
            for (int y = record.y - 3; y <= record.y + 3; y++) {
                int x = record.x + dx, z = record.z + dz;
                if (!world.isChunkLoaded(x >> 4, z >> 4)) continue;
                Block block = world.getBlockAt(x, y, z);
                if (record.id.equals(markerId(block))) block.setType(Material.AIR, false);
            }
        }
    }

    private void protect(BlockBreakEvent event) { if (isMarker(event.getBlock())) event.setCancelled(true); }
    @EventHandler(ignoreCancelled = true) public void onBreak(BlockBreakEvent e) { protect(e); }
    @EventHandler(ignoreCancelled = true) public void onBurn(BlockBurnEvent e) { if (isMarker(e.getBlock())) e.setCancelled(true); }
    @EventHandler(ignoreCancelled = true) public void onFluidFlow(BlockFromToEvent e) {
        if (isMarker(e.getToBlock())) e.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onBlockExplosion(BlockExplodeEvent e) { e.blockList().removeIf(this::isMarker); }
    @EventHandler(ignoreCancelled = true) public void onEntityExplosion(EntityExplodeEvent e) { e.blockList().removeIf(this::isMarker); }
    @EventHandler(ignoreCancelled = true) public void onPistonExtend(BlockPistonExtendEvent e) {
        if (e.getBlocks().stream().anyMatch(this::isMarker)) e.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onPistonRetract(BlockPistonRetractEvent e) {
        if (e.getBlocks().stream().anyMatch(this::isMarker)) e.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onInventoryMove(InventoryMoveItemEvent e) {
        if (isMarkerInventory(e.getSource()) || isMarkerInventory(e.getDestination())) e.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onInventoryPickup(InventoryPickupItemEvent e) {
        if (isMarkerInventory(e.getInventory())) e.setCancelled(true);
    }

    private boolean isMarkerInventory(Inventory inventory) {
        return inventory != null && inventory.getHolder() instanceof org.bukkit.block.BlockState state
                && isMarker(state.getBlock());
    }

    static java.util.Set<String> storedRecordIds(List<Path> files) {
        java.util.Set<String> ids = new java.util.HashSet<>();
        for (Path path : files) {
            String name = path.getFileName().toString();
            if (name.endsWith(".yml.bak")) {
                ids.add(name.substring(0, name.length() - ".yml.bak".length()));
            } else if (name.endsWith(".yml")) {
                ids.add(name.substring(0, name.length() - ".yml".length()));
            }
        }
        return java.util.Set.copyOf(ids);
    }

    private void loadAll() {
        try {
            TombstoneStoragePaths.requireSafeDirectory(directory);
            Files.createDirectories(directory);
            TombstoneStoragePaths.requireSafeDirectory(directory);
            try (var files = Files.list(directory)) {
                List<Path> storageFiles = files.filter(path -> {
                    String name = path.getFileName().toString();
                    return name.endsWith(".yml") || name.endsWith(".yml.bak")
                            || name.endsWith(".yml.tmp") || name.endsWith(".yml.bak.tmp")
                            || name.contains(".yml.corrupt-");
                }).toList();
                if (storageFiles.size() > MAX_RECORDS * 8L) {
                    throw new IOException("Tombstone storage file count exceeds safety limit.");
                }
                long totalBytes = 0L;
                java.util.Set<String> recordNames = new java.util.TreeSet<>();
                for (Path path : storageFiles) {
                    String name = path.getFileName().toString();
                    TombstoneStoragePaths.requireSafeFile(path);
                    totalBytes += TombstoneStoragePaths.sizeRegularFileNoFollow(path);
                    if (totalBytes > MAX_TOTAL_STORAGE_BYTES) {
                        throw new IOException("Tombstone storage exceeds aggregate size limit.");
                    }
                    if (name.endsWith(".yml")) recordNames.add(name);
                    else if (name.endsWith(".yml.bak")) recordNames.add(name.substring(0, name.length() - 4));
                }
                if (recordNames.size() > MAX_RECORDS) {
                    throw new IOException("Tombstone record count exceeds safety limit.");
                }
                for (String fileName : recordNames) {
                    Path primary = directory.resolve(fileName);
                    Path backup = directory.resolve(fileName + ".bak");
                    TombstoneReadResult readResult = null;
                    try {
                        readResult = readPrimaryOrBackup(primary, backup, fileName);
                    } catch (IOException invalidRecord) {
                        plugin.getLogger().severe("[Tombstones] No valid primary or backup; preserved for manual inspection: "
                                + fileName + " (" + invalidRecord.getMessage() + ")");
                    }
                    if (readResult != null && readResult.usedBackup()) {
                        plugin.getLogger().warning("[Tombstones] Loaded validated backup for " + fileName
                                + "; the primary was missing or invalid and has been preserved.");
                    }
                    Tombstone record = readResult == null ? null : readResult.record();
                    if (record != null) records.put(record.id, record);
                }
            }
        } catch (IOException | RuntimeException failure) {
            plugin.getLogger().severe("[Tombstones] Storage unavailable; death capture will fail closed: " + failure.getMessage());
        }
    }

    static record TombstoneReadResult(Tombstone record, boolean usedBackup) { }

    /**
     * Reads a valid primary first and falls back to a validated backup without
     * mutating either file. A damaged primary is deliberately preserved.
     */
    static TombstoneReadResult readPrimaryOrBackup(Path primary, Path backup,
                                                    String expectedFileName) throws IOException {
        IOException primaryFailure = null;
        if (Files.exists(primary, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
            try {
                return new TombstoneReadResult(readRecord(primary, expectedFileName), false);
            } catch (IOException invalidPrimary) {
                primaryFailure = invalidPrimary;
            }
        }
        if (Files.exists(backup, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
            try {
                return new TombstoneReadResult(readRecord(backup, expectedFileName), true);
            } catch (IOException invalidBackup) {
                if (primaryFailure != null) invalidBackup.addSuppressed(primaryFailure);
                throw invalidBackup;
            }
        }
        if (primaryFailure != null) throw primaryFailure;
        throw new IOException("Tombstone primary and backup are both missing.");
    }

    static Tombstone readRecord(Path path, String expectedFileName) throws IOException {
        byte[] snapshot = TombstoneStoragePaths.readRegularFileNoFollow(path, MAX_FILE_BYTES);
        YamlConfiguration yaml = new YamlConfiguration();
        try {
            String decoded = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(snapshot)).toString();
            yaml.loadFromString(decoded);
        } catch (CharacterCodingException malformed) {
            throw new IOException("Tombstone record is not valid UTF-8.", malformed);
        } catch (InvalidConfigurationException invalid) {
            throw new IOException("Invalid tombstone YAML.", invalid);
        }
        Tombstone record = decode(yaml);
        if (record == null || !(record.id + ".yml").equals(expectedFileName)) {
            throw new IOException("Tombstone data failed semantic validation or filename identity check.");
        }
        return record;
    }

    static Tombstone decode(YamlConfiguration yaml) {
        try {
            if (yaml.getInt("schema-version", -1) != 1
                    || !yaml.contains("items")
                    || yaml.getLong("created-at", 0L) <= 0L) return null;
            UUID id = UUID.fromString(yaml.getString("id", ""));
            UUID owner = UUID.fromString(yaml.getString("owner", ""));
            UUID worldId = UUID.fromString(yaml.getString("world-uuid", ""));
            List<ItemStack> items = decodeItems(yaml.getList("items"));
            if (items.size() > MAX_ITEMS) return null;
            Tombstone r = new Tombstone(id, owner,
                    yaml.getString("owner-name", owner.toString().substring(0, 8)),
                    yaml.getLong("created-at"), yaml.getString("cause", "Unknown"),
                    worldId, yaml.getString("world-name", "Unknown"), yaml.getInt("x"),
                    yaml.getInt("y"), yaml.getInt("z"), items);
            r.claimPending = yaml.getBoolean("claim-pending", false);
            String actor = yaml.getString("pending-actor", "");
            if (!actor.isBlank()) r.pendingActor = UUID.fromString(actor);
            if (yaml.contains("pending-items")) {
                r.pendingItems.addAll(decodeItems(yaml.getList("pending-items")));
            }
            if (!TombstoneClaimState.isValid(r.claimPending, r.pendingActor,
                    r.pendingItems, MAX_ITEMS)) return null;
            return r;
        } catch (RuntimeException invalid) {
            return null;
        }
    }

    static List<ItemStack> decodeItems(List<?> rows) {
        if (rows == null) throw new IllegalArgumentException("Tombstone item list is missing.");
        List<ItemStack> items = new ArrayList<>();
        for (Object row : rows) {
            if (!(row instanceof Map<?, ?> map)) {
                throw new IllegalArgumentException("Tombstone contains a malformed item entry.");
            }
            // Paper's serialized ItemStack map has used both the legacy
            // type/amount pair and the newer id/count pair. Accept either
            // representation, but keep rejecting missing, fractional or
            // non-positive quantities before handing data to Bukkit.
            Object rawType = map.containsKey("type") ? map.get("type") : map.get("id");
            String type = rawType instanceof org.bukkit.Material material
                    ? material.name() : rawType instanceof String name ? name : null;
            Object rawAmount = map.containsKey("amount") ? map.get("amount") : map.get("count");
            if (type == null || type.isBlank()
                    || !(rawAmount instanceof Number amount)
                    || !Double.isFinite(amount.doubleValue())
                    || amount.doubleValue() != Math.rint(amount.doubleValue())
                    || amount.doubleValue() <= 0.0D
                    || amount.doubleValue() > Integer.MAX_VALUE) {
                throw new IllegalArgumentException("Tombstone item entry is missing a valid type or positive amount.");
            }
            Map<String, Object> serialized = new HashMap<>();
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                if (!(entry.getKey() instanceof String key)) {
                    throw new IllegalArgumentException("Tombstone item entry contains a non-string key.");
                }
                serialized.put(key, entry.getValue());
            }
            ItemStack item;
            try {
                item = ItemStack.deserialize(serialized);
            } catch (RuntimeException malformed) {
                throw new IllegalArgumentException("Tombstone contains a malformed item entry.", malformed);
            }
            if (item == null || item.getType().isAir() || item.getAmount() <= 0) {
                throw new IllegalArgumentException("Tombstone contains an invalid item entry.");
            }
            items.add(item);
        }
        return items;
    }

    /**
     * Test seam: exposes the durable save path so load/save tests can
     * verify the round trip without driving a player-death event.
     */
    void saveRecord(Tombstone r) throws IOException {
        save(r);
    }

    private void save(Tombstone r) throws IOException {
        TombstoneStoragePaths.requireSafeDirectory(directory);
        Files.createDirectories(directory);
        TombstoneStoragePaths.requireSafeDirectory(directory);
        Path target = directory.resolve(r.id + ".yml");
        Path temp = directory.resolve(r.id + ".yml.tmp");
        Path backup = directory.resolve(r.id + ".yml.bak");
        Path backupTemporary = directory.resolve(r.id + ".yml.bak.tmp");
        TombstoneStoragePaths.requireSafeFile(target);
        TombstoneStoragePaths.requireSafeFile(temp);
        TombstoneStoragePaths.requireSafeFile(backup);
        TombstoneStoragePaths.requireSafeFile(backupTemporary);
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("schema-version", 1); yaml.set("id", r.id.toString());
        yaml.set("owner", r.owner.toString()); yaml.set("owner-name", r.ownerName);
        yaml.set("created-at", r.createdAt);
        yaml.set("cause", r.cause); yaml.set("world-uuid", r.worldId.toString());
        yaml.set("world-name", r.worldName); yaml.set("x", r.x); yaml.set("y", r.y); yaml.set("z", r.z);
        yaml.set("claim-pending", r.claimPending);
        yaml.set("pending-actor", r.pendingActor == null ? "" : r.pendingActor.toString());
        yaml.set("items", r.items.stream().map(ItemStack::serialize).toList());
        yaml.set("pending-items", r.pendingItems.stream().map(ItemStack::serialize).toList());
        byte[] serialized = yaml.saveToString().getBytes(StandardCharsets.UTF_8);
        if (serialized.length > MAX_FILE_BYTES) {
            throw new IOException("Tombstone record exceeds size limit.");
        }
        TombstoneStoragePaths.writeForcedFileNoFollow(temp, serialized);
        if (TombstoneStoragePaths.sizeRegularFileNoFollow(temp) > MAX_FILE_BYTES) { Files.deleteIfExists(temp); throw new IOException("Tombstone record exceeds size limit."); }
        try (var files = Files.list(directory)) {
            List<Path> existing = files.filter(path -> {
                String name = path.getFileName().toString();
                return name.endsWith(".yml") || name.endsWith(".yml.bak")
                        || name.endsWith(".yml.bak.tmp") || name.contains(".yml.corrupt-")
                        || (name.endsWith(".yml.tmp") && !path.equals(temp));
            }).toList();
            java.util.Set<String> storedRecordIds = storedRecordIds(existing);
            boolean creating = !Files.exists(target, java.nio.file.LinkOption.NOFOLLOW_LINKS)
                    && !Files.exists(backup, java.nio.file.LinkOption.NOFOLLOW_LINKS);
            if (creating && storedRecordIds.size() >= MAX_RECORDS) {
                Files.deleteIfExists(temp);
                throw new IOException("Tombstone record count exceeds safety limit.");
            }
            long total = TombstoneStoragePaths.sizeRegularFileNoFollow(temp);
            for (Path path : existing) {
                try {
                    TombstoneStoragePaths.requireSafeFile(path);
                } catch (IOException unsafePath) {
                    Files.deleteIfExists(temp);
                    throw unsafePath;
                }
                total += TombstoneStoragePaths.sizeRegularFileNoFollow(path);
            }
            if (total > MAX_TOTAL_STORAGE_BYTES) {
                Files.deleteIfExists(temp);
                throw new IOException("Tombstone storage would exceed aggregate size limit.");
            }
        }
        try {
            readRecord(temp, target.getFileName().toString());
        } catch (IOException invalidCandidate) {
            Files.deleteIfExists(temp);
            throw new IOException("Tombstone snapshot candidate failed validation.", invalidCandidate);
        }
        if (Files.exists(target, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
            boolean primaryIsValid = false;
            try {
                readRecord(target, target.getFileName().toString());
                primaryIsValid = true;
            } catch (IOException ignored) {
                primaryIsValid = false;
            }
            if (primaryIsValid) {
                try {
                    TombstoneStoragePaths.copyRegularFileNoFollow(
                            target, backupTemporary, MAX_FILE_BYTES);
                    readRecord(backupTemporary, target.getFileName().toString());
                    try {
                        Files.move(backupTemporary, backup, StandardCopyOption.ATOMIC_MOVE,
                                StandardCopyOption.REPLACE_EXISTING);
                    } catch (java.nio.file.AtomicMoveNotSupportedException unsupported) {
                        throw new IOException("Atomic tombstone backup rotation is unavailable.", unsupported);
                    }
                } catch (IOException backupFailure) {
                    Files.deleteIfExists(temp);
                    throw backupFailure;
                } finally {
                    Files.deleteIfExists(backupTemporary);
                }
            } else {
                try {
                    if (!Files.isRegularFile(backup, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
                        throw new IOException("Existing tombstone is corrupt and has no safe backup; refusing to overwrite it.");
                    }
                    readRecord(backup, target.getFileName().toString());
                    if (Files.exists(target, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
                        Path corruptArchive = target.resolveSibling(target.getFileName() + ".corrupt-" + UUID.randomUUID());
                        TombstoneStoragePaths.requireSafeFile(corruptArchive);
                        try {
                            Files.move(target, corruptArchive, StandardCopyOption.ATOMIC_MOVE);
                        } catch (java.nio.file.AtomicMoveNotSupportedException unsupported) {
                            throw new IOException("Atomic preservation of the damaged tombstone is unavailable.", unsupported);
                        }
                    }
                } catch (IOException recoveryFailure) {
                    Files.deleteIfExists(temp);
                    throw recoveryFailure;
                }
            }
            // The verified backup remains untouched while the new primary is promoted.
        }
        try {
            Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (java.nio.file.AtomicMoveNotSupportedException unsupported) {
            Files.deleteIfExists(temp);
            throw new IOException("Atomic tombstone replacement is unavailable; refusing a non-atomic save.", unsupported);
        }
    }

    private static ItemStack named(Material material, String name) {
        ItemStack item = new ItemStack(material);
        var meta = item.getItemMeta(); meta.customName(Component.text(name)); item.setItemMeta(meta);
        return item;
    }

    private static String readableCause(Player player) {
        var last = player.getLastDamageCause();
        if (last == null) return "Unknown cause";
        String raw = last.getCause().name().toLowerCase(java.util.Locale.ROOT).replace('_', ' ');
        return raw.isBlank() ? "Unknown cause" : Character.toUpperCase(raw.charAt(0)) + raw.substring(1);
    }
}
