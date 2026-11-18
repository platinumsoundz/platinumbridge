package com.platinum.menu;

import com.platinum.core.profile.PlayerProfile;
import com.platinum.core.profile.ProfileVisibility;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

/** Read-only presentation for the player's own profile and privacy settings. */
public final class CharacterProfileMenuRenderer {

    private CharacterProfileMenuRenderer() { }

    public static void renderProfile(Player player, PlayerProfile profile, Context context) {
        Inventory inventory = context.profileInventory();
        inventory.setItem(4, context.button(Material.PLAYER_HEAD,
                context.legacy(NamedTextColor.AQUA, "") + player.getName(),
                "Platinum Level: " + profile.level(),
                "Total Platinum XP: " + profile.experience(),
                "Owned content definitions: " + profile.ownedContent().size(),
                "Unique owned content instances: " + profile.contentInstances().size()));
        inventory.setItem(26, context.button(Material.COMPARATOR,
                context.legacy(NamedTextColor.AQUA, "") + "Profile & Privacy Settings",
                "Choose whether a future public profile can show your details.",
                "Visibility is private by default."));
        inventory.setItem(49, context.button(Material.ARROW,
                context.legacy(NamedTextColor.YELLOW, "") + "Back", "Return to Player & Profile."));
        player.openInventory(inventory);
    }

    public static void renderSettings(Player player, PlayerProfile profile, Context context) {
        Inventory inventory = context.settingsInventory();
        inventory.setItem(4, context.button(Material.PLAYER_HEAD,
                context.legacy(NamedTextColor.AQUA, "") + "Your privacy choices",
                "Changes are saved to your profile.",
                "Private profiles are not shown publicly."));
        inventory.setItem(10, context.button(profile.profileVisibility() == ProfileVisibility.PUBLIC
                        ? Material.ENDER_EYE : Material.BARRIER,
                context.legacy(profile.profileVisibility() == ProfileVisibility.PUBLIC
                        ? NamedTextColor.GREEN : NamedTextColor.YELLOW, "") + "Profile visibility: "
                        + profile.profileVisibility().name(),
                "Click to switch between PRIVATE and PUBLIC.",
                "Public sharing is an explicit choice."));
        inventory.setItem(12, context.button(profile.showOnlineStatus() ? Material.LIME_DYE : Material.GRAY_DYE,
                context.legacy(profile.showOnlineStatus() ? NamedTextColor.GREEN : NamedTextColor.GRAY, "")
                        + "Show online status: " + (profile.showOnlineStatus() ? "ON" : "OFF"),
                "Controls online status on future public profile surfaces.",
                "This does not override PRIVATE profile visibility."));
        inventory.setItem(14, context.button(profile.showProgression() ? Material.EXPERIENCE_BOTTLE : Material.GRAY_DYE,
                context.legacy(profile.showProgression() ? NamedTextColor.GREEN : NamedTextColor.GRAY, "")
                        + "Show progression: " + (profile.showProgression() ? "ON" : "OFF"),
                "Controls progression details on future public profile surfaces.",
                "This does not override PRIVATE profile visibility."));
        inventory.setItem(16, context.button(Material.COMPARATOR,
                context.legacy(NamedTextColor.AQUA, "") + "Interface profile: "
                        + profile.interfaceProfile().displayName(),
                "Sets your default HUD layout and information density.",
                "CLASSIC: familiar full HUD; COMPACT: fewer displays;",
                "RPG: full progression HUD; MINIMAL: hide optional HUD;",
                "ACCESSIBILITY: reduced visual clutter and title fades.",
                "Your individual HUD toggles always override these defaults."));
        inventory.setItem(49, context.button(Material.ARROW,
                context.legacy(NamedTextColor.YELLOW, "") + "Back", "Return to your Platinum profile."));
        player.openInventory(inventory);
    }

    public interface Context {
        Inventory profileInventory();
        Inventory settingsInventory();
        ItemStack button(Material material, String title, String... lore);
        String legacy(NamedTextColor color, String text);
    }
}
