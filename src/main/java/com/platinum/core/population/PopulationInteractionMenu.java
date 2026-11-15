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
import com.platinum.Platinum;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/** Owner-bound inventory interface for registered, permission-checked NPC actions. */
public final class PopulationInteractionMenu implements Listener {
    private final Platinum plugin;
    private final PopulationModule module;
    private final PopulationNpcDirectory npcs;
    private final MannequinPopulationEntityAdapter entities;
    private final PopulationActionRegistry actions;
    private final NamespacedKey actionKey;

    public PopulationInteractionMenu(Platinum plugin, PopulationModule module,
                                     PopulationNpcDirectory npcs,
                                     MannequinPopulationEntityAdapter entities,
                                     PopulationActionRegistry actions) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.module = Objects.requireNonNull(module, "module");
        this.npcs = Objects.requireNonNull(npcs, "npcs");
        this.entities = Objects.requireNonNull(entities, "entities");
        this.actions = Objects.requireNonNull(actions, "actions");
        actionKey = com.platinum.core.persistence.PersistentDataKeys.key("population_action_id");
    }

    @EventHandler(ignoreCancelled = true)
    public void onNpcInteract(PlayerInteractEntityEvent event) {
        if (!(event.getRightClicked() instanceof Mannequin mannequin)
                || !entities.isPopulationNpc(mannequin)) return;
        event.setCancelled(true);
        Player player = event.getPlayer();
        if (!allowsPopulationPermission(player, PopulationPermissions.INTERACT)) {
            player.sendMessage(Component.text("You do not have permission to interact with inhabitants.",
                    NamedTextColor.RED));
            return;
        }
        PopulationNpcIdentity identity = registeredIdentity(mannequin);
        if (identity == null) {
            player.sendMessage(Component.text("This inhabitant's identity is unavailable.", NamedTextColor.YELLOW));
            return;
        }
        open(player, identity, mannequin.getUniqueId());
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
                player.getUniqueId(), current, holder.runtimeEntityId, null, false, false);
        PopulationActionResult result = module.executeAction(actionId, context, (actor, permission) ->
                actor.equals(player.getUniqueId()) && allowsPopulationPermission(player, permission));
        NamedTextColor color = switch (result.status()) {
            case SUCCESS -> NamedTextColor.GREEN;
            case DENIED, UNAVAILABLE -> NamedTextColor.YELLOW;
            case FAILED -> NamedTextColor.RED;
        };
        player.sendMessage(Component.text(result.message(), color));
        if (result.status() != PopulationActionResult.Status.SUCCESS) return;
        player.closeInventory();
    }

    private boolean allowsPopulationPermission(Player player, String permission) {
        if (player == null || permission == null) return false;
        if (PopulationPermissions.INTERACT.equals(permission)) {
            return plugin.getCapabilityService().allows(player, "population.interact");
        }
        String actionPrefix = "platinum.population.action.";
        if (permission.startsWith(actionPrefix)) {
            String actionId = permission.substring(actionPrefix.length());
            return plugin.getCapabilityService().allows(player, "population.action." + actionId);
        }
        return false;
    }

    private void open(Player player, PopulationNpcIdentity identity, UUID runtimeEntityId) {
        List<Map.Entry<String, PopulationActionDefinition>> available = actions.snapshot().entrySet().stream()
                .filter(entry -> entry.getValue().allowedRoles().contains(identity.role()))
                .filter(entry -> allowsPopulationPermission(player, entry.getValue().permission()))
                .filter(entry -> !entry.getKey().startsWith("quest.")
                        || plugin.getConfig().getBoolean("core.quests.enabled", true))
                .filter(entry -> !entry.getKey().startsWith("banker.")
                        || plugin.getConfig().getBoolean("core.economy.enabled", true))
                .filter(entry -> !(entry.getKey().startsWith("companion.recruit.")
                        || entry.getKey().startsWith("companion.rescue."))
                        || (plugin.getConfig().getBoolean("core.adventure.enabled", false)
                        && plugin.getConfig().getBoolean("core.adventure.pets.enabled", false)))
                .filter(entry -> !entry.getKey().startsWith("companion.rescue.")
                        || rescueActionVisible(player, identity, entry.getKey()))
                .sorted(Map.Entry.comparingByKey())
                .toList();
        if (available.isEmpty()) {
            player.sendMessage(Component.text(identity.displayName()
                    + " has no available services for you right now.", NamedTextColor.YELLOW));
            return;
        }
        ActionHolder holder = new ActionHolder(player.getUniqueId(), identity.npcId(), identity, runtimeEntityId);
        Inventory inventory = Bukkit.createInventory(holder, 54,
                Component.text(identity.displayName() + " • Services"));
        holder.inventory = inventory;
        int count = Math.min(available.size(), inventory.getSize());
        for (int index = 0; index < count; index++) {
            var action = available.get(index);
            ItemStack item = new ItemStack(iconFor(action.getKey()));
            ItemMeta meta = item.getItemMeta();
            meta.displayName(Component.text(displayName(action.getKey()), NamedTextColor.GOLD));
            meta.lore(List.of(Component.text(description(action.getKey()), NamedTextColor.GRAY),
                    Component.text("Click to continue", NamedTextColor.YELLOW)));
            meta.getPersistentDataContainer().set(actionKey, PersistentDataType.STRING, action.getKey());
            item.setItemMeta(meta);
            inventory.setItem(index, item);
        }
        player.openInventory(inventory);
    }

    private boolean rescueActionVisible(Player player, PopulationNpcIdentity identity, String actionId) {
        if (player == null || identity == null || plugin.getAdventureModule() == null
                || !plugin.getConfig().getBoolean("core.quests.enabled", true)) return false;
        try {
            boolean protectorComplete = plugin.getQuestModule().service().states(player).stream()
                    .anyMatch(state -> state.quest().id().equals("monster_hunter") && state.completed());
            if (!protectorComplete) return false;
            String beginPrefix = "companion.rescue.begin.";
            String claimPrefix = "companion.rescue.claim.";
            boolean begin = actionId.startsWith(beginPrefix);
            if (!begin && !actionId.startsWith(claimPrefix)) return false;
            String family = actionId.substring((begin ? beginPrefix : claimPrefix).length());
            boolean alreadyOwned = plugin.getAdventureModule().companionRoster(player).stream()
                    .anyMatch(companion -> companion.catalogueId().equals(family));
            if (alreadyOwned) return false;
            String encounterId = PopulationBuiltInActions.rescueEncounterId(identity.npcId(), family);
            boolean active = plugin.getAdventureModule().hasTrustedCompanionRescue(
                    player, encounterId, family);
            return begin ? !active : active;
        } catch (RuntimeException unavailable) {
            return false;
        }
    }

    private PopulationNpcIdentity registeredIdentity(Mannequin mannequin) {
        UUID id = entities.identityId(mannequin).orElse(null);
        if (id == null) return null;
        PopulationNpcIdentity identity = npcs.find(id).orElse(null);
        if (identity == null || entities.role(mannequin).filter(identity.role()::equals).isEmpty()
                || !identity.factionId().equals(entities.factionId(mannequin).orElse(""))) return null;
        return identity;
    }

    private static Material iconFor(String actionId) {
        if (actionId.startsWith("quest.")) return Material.WRITABLE_BOOK;
        if (actionId.startsWith("banker.")) return Material.EMERALD;
        if (actionId.startsWith("companion.rescue.")) return Material.LEAD;
        if (actionId.endsWith("wolf")) return Material.WOLF_SPAWN_EGG;
        if (actionId.endsWith("horse")) return Material.SADDLE;
        if (actionId.endsWith("cat")) return Material.CAT_SPAWN_EGG;
        if (actionId.endsWith("parrot")) return Material.PARROT_SPAWN_EGG;
        if (actionId.equals("guide.exploration")) return Material.COMPASS;
        if (actionId.equals("guide.dungeons")) return Material.ENDER_EYE;
        return Material.BOOK;
    }

    private static String description(String actionId) {
        if (actionId.equals("quest.board")) return "View available and active quests";
        if (actionId.startsWith("quest.accept.")) return "Accept this quest to track its objective";
        if (actionId.equals("banker.balance")) return "View your Platinum balance; no money is moved";
        if (actionId.startsWith("companion.rescue.begin.")) return "Open a time-limited rescue after the protector quest";
        if (actionId.startsWith("companion.rescue.claim.")) return "Claim your active rescue into your stable";
        if (actionId.startsWith("companion.recruit.")) return "Recruit a companion into your stable";
        return "Read-only guide service";
    }

    private static String displayName(String actionId) {
        String suffix = actionId.substring(actionId.lastIndexOf('.') + 1);
        return switch (suffix) {
            case "welcome" -> "Welcome";
            case "quests" -> "Quest Guidance";
            case "exploration" -> "Exploration Tips";
            case "dungeons" -> "Expedition Guidance";
            case "board" -> "Quest Board";
            case "balance" -> "Bank Balance";
            case "begin" -> "Begin Rescue";
            case "claim" -> "Claim Rescue";
            default -> {
                if (actionId.startsWith("quest.accept.")) {
                    yield "Accept " + suffix.replace('_', ' ');
                }
                String family = actionId.substring(actionId.lastIndexOf('.') + 1);
                if (actionId.startsWith("companion.rescue.begin.")) yield "Begin " + family + " Rescue";
                if (actionId.startsWith("companion.rescue.claim.")) yield "Claim " + family + " Rescue";
                yield actionId.endsWith("wolf") ? "Recruit Wolf"
                        : actionId.endsWith("horse") ? "Recruit Horse" : suffix.replace('-', ' ');
            }
        };
    }

    private static final class ActionHolder implements InventoryHolder {
        private final UUID ownerId;
        private final UUID npcId;
        private final PopulationNpcIdentity identity;
        private final UUID runtimeEntityId;
        private Inventory inventory;

        private ActionHolder(UUID ownerId, UUID npcId, PopulationNpcIdentity identity, UUID runtimeEntityId) {
            this.ownerId = ownerId;
            this.npcId = npcId;
            this.identity = identity;
            this.runtimeEntityId = runtimeEntityId;
        }

        @Override public Inventory getInventory() { return inventory; }
    }
}
