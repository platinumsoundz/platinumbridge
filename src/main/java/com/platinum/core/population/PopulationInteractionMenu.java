package com.platinum.core.population;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/** Owner-bound inventory interface for registered, permission-checked NPC actions. */
public final class PopulationInteractionMenu implements Listener {
    private final JavaPlugin plugin;
    private final PopulationModule module;
    private final PopulationNpcDirectory npcs;
    private final MannequinPopulationEntityAdapter entities;
    private final PopulationActionRegistry actions;
    private final NamespacedKey actionKey;

    public PopulationInteractionMenu(JavaPlugin plugin, PopulationModule module,
                                     PopulationNpcDirectory npcs,
                                     MannequinPopulationEntityAdapter entities,
                                     PopulationActionRegistry actions) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.module = Objects.requireNonNull(module, "module");
        this.npcs = Objects.requireNonNull(npcs, "npcs");
        this.entities = Objects.requireNonNull(entities, "entities");
        this.actions = Objects.requireNonNull(actions, "actions");
        actionKey = new NamespacedKey(plugin, "population_action_id");
    }

    @EventHandler(ignoreCancelled = true)
    public void onNpcInteract(PlayerInteractEntityEvent event) {
        if (!(event.getRightClicked() instanceof Mannequin mannequin)
                || !entities.isPopulationNpc(mannequin)) return;
        event.setCancelled(true);
        Player player = event.getPlayer();
        if (!player.hasPermission(PopulationPermissions.INTERACT)) {
            player.sendMessage(Component.text("You do not have permission to interact with inhabitants.",
                    NamedTextColor.RED));
            return;
        }
        PopulationNpcIdentity identity = registeredIdentity(mannequin);
        if (identity == null) {
            player.sendMessage(Component.text("This inhabitant's identity is unavailable.", NamedTextColor.YELLOW));
            return;
        }
        open(player, identity);
    }

    @EventHandler
    public void onMenuClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof ActionHolder holder)) return;
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)
                || !player.getUniqueId().equals(holder.ownerId)
                || event.getClickedInventory() != event.getView().getTopInventory()) return;
        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getType().isAir() || !clicked.hasItemMeta()) return;
        String actionId = clicked.getItemMeta().getPersistentDataContainer()
                .get(actionKey, PersistentDataType.STRING);
        if (actionId == null) return;
        PopulationNpcIdentity current = npcs.find(holder.npcId).orElse(null);
        if (current == null || !current.equals(holder.identity)) {
            player.closeInventory();
            player.sendMessage(Component.text("That inhabitant is no longer registered.", NamedTextColor.YELLOW));
            return;
        }
        PopulationActionContext context = new PopulationActionContext(
                player.getUniqueId(), current, null, false, false);
        PopulationActionResult result = module.executeAction(actionId, context, (actor, permission) ->
                actor.equals(player.getUniqueId()) && player.hasPermission(permission));
        NamedTextColor color = switch (result.status()) {
            case SUCCESS -> NamedTextColor.GREEN;
            case DENIED -> NamedTextColor.YELLOW;
            case FAILED -> NamedTextColor.RED;
        };
        player.sendMessage(Component.text(result.message(), color));
        if (result.status() != PopulationActionResult.Status.SUCCESS) return;
        player.closeInventory();
    }

    private void open(Player player, PopulationNpcIdentity identity) {
        List<Map.Entry<String, PopulationActionDefinition>> available = actions.snapshot().entrySet().stream()
                .filter(entry -> entry.getValue().allowedRoles().contains(identity.role()))
                .filter(entry -> player.hasPermission(entry.getValue().permission()))
                .sorted(Map.Entry.comparingByKey())
                .toList();
        if (available.isEmpty()) {
            player.sendMessage(Component.text(identity.displayName()
                    + " has no available services for you right now.", NamedTextColor.YELLOW));
            return;
        }
        ActionHolder holder = new ActionHolder(player.getUniqueId(), identity.npcId(), identity);
        Inventory inventory = Bukkit.createInventory(holder, 27,
                Component.text(identity.displayName() + " • Services"));
        holder.inventory = inventory;
        Material[] icons = {Material.BOOK, Material.MAP, Material.COMPASS, Material.ENDER_EYE};
        int[] slots = {10, 12, 14, 16};
        int count = Math.min(available.size(), slots.length);
        for (int index = 0; index < count; index++) {
            var action = available.get(index);
            ItemStack item = new ItemStack(icons[index]);
            ItemMeta meta = item.getItemMeta();
            meta.displayName(Component.text(displayName(action.getKey()), NamedTextColor.GOLD));
            meta.lore(List.of(Component.text("Read-only guide service", NamedTextColor.GRAY),
                    Component.text("Click to speak", NamedTextColor.YELLOW)));
            meta.getPersistentDataContainer().set(actionKey, PersistentDataType.STRING, action.getKey());
            item.setItemMeta(meta);
            inventory.setItem(slots[index], item);
        }
        player.openInventory(inventory);
    }

    private PopulationNpcIdentity registeredIdentity(Mannequin mannequin) {
        UUID id = entities.identityId(mannequin).orElse(null);
        if (id == null) return null;
        PopulationNpcIdentity identity = npcs.find(id).orElse(null);
        if (identity == null || entities.role(mannequin).filter(identity.role()::equals).isEmpty()
                || !identity.factionId().equals(entities.factionId(mannequin).orElse(""))) return null;
        return identity;
    }

    private static String displayName(String actionId) {
        String suffix = actionId.substring(actionId.lastIndexOf('.') + 1);
        return switch (suffix) {
            case "welcome" -> "Welcome";
            case "quests" -> "Quest Guidance";
            case "exploration" -> "Exploration Tips";
            case "dungeons" -> "Expedition Guidance";
            default -> suffix.replace('-', ' ');
        };
    }

    private static final class ActionHolder implements InventoryHolder {
        private final UUID ownerId;
        private final UUID npcId;
        private final PopulationNpcIdentity identity;
        private Inventory inventory;

        private ActionHolder(UUID ownerId, UUID npcId, PopulationNpcIdentity identity) {
            this.ownerId = ownerId;
            this.npcId = npcId;
            this.identity = identity;
        }

        @Override public Inventory getInventory() { return inventory; }
    }
}
