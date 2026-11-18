package com.platinum.menu;

import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Objects;

/** Presentation-only layout for the live-session Platinum leaderboards. */
public final class LeaderboardMenuRenderer {

    private static final int[] METRIC_SLOTS = {10, 11, 12, 13};
    private static final int[] RESULT_SLOTS = {16, 17, 18, 19, 20, 21, 22, 23, 24};
    private static final Material[] METRIC_ICONS = {
            Material.EXPERIENCE_BOTTLE, Material.NETHER_STAR,
            Material.ENCHANTED_BOOK, Material.ANVIL
    };

    private LeaderboardMenuRenderer() { }

    public static int[] metricSlots() { return METRIC_SLOTS.clone(); }
    public static int[] resultSlots() { return RESULT_SLOTS.clone(); }

    public static void render(Inventory inventory, Snapshot snapshot, int backSlot, Context context) {
        Objects.requireNonNull(inventory, "inventory");
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(context, "context");
        if (backSlot < 0 || backSlot >= inventory.getSize()) {
            throw new IllegalArgumentException("backSlot must be within the target inventory");
        }

        inventory.setItem(4, context.button(snapshot.hidden() ? Material.GRAY_DYE : Material.LIME_DYE,
                context.legacy(NamedTextColor.YELLOW, "") + "Leaderboard visibility: "
                        + (snapshot.hidden()
                        ? context.legacy(NamedTextColor.RED, "") + "HIDDEN"
                        : context.legacy(NamedTextColor.GREEN, "") + "VISIBLE"),
                "Your preference is saved to your profile.",
                "Click to " + (snapshot.hidden() ? "appear on" : "hide from")
                        + " all Platinum leaderboards."));

        for (int index = 0; index < snapshot.metrics().size(); index++) {
            MetricEntry metric = snapshot.metrics().get(index);
            inventory.setItem(METRIC_SLOTS[index], context.button(
                    index == snapshot.selectedMetric() ? Material.LIME_STAINED_GLASS_PANE : METRIC_ICONS[index],
                    (index == snapshot.selectedMetric()
                            ? context.legacy(NamedTextColor.GREEN, "")
                            : context.legacy(NamedTextColor.AQUA, "")) + metric.displayName(),
                    index == snapshot.selectedMetric() ? "Currently viewing" : "Click to view this ranking."));
        }

        MetricEntry selected = snapshot.metrics().get(snapshot.selectedMetric());
        inventory.setItem(15, context.button(Material.BOOK,
                context.legacy(NamedTextColor.GOLD, "") + selected.displayName(),
                "Live shared standings from currently loaded players.",
                "Offline player records are not scanned by this live board."));

        for (int index = 0; index < snapshot.entries().size(); index++) {
            RankedEntry entry = snapshot.entries().get(index);
            Material icon = index == 0 ? Material.GOLD_INGOT
                    : index == 1 ? Material.IRON_INGOT : Material.PAPER;
            inventory.setItem(RESULT_SLOTS[index], context.button(icon,
                    context.legacy(NamedTextColor.YELLOW, "") + "#" + (index + 1) + " " + entry.playerName(),
                    context.legacy(NamedTextColor.GRAY, "") + "Score: "
                            + context.legacy(NamedTextColor.WHITE, "") + entry.value()));
        }
        if (snapshot.entries().isEmpty()) {
            inventory.setItem(22, context.button(Material.BARRIER,
                    context.legacy(NamedTextColor.RED, "") + "No visible players yet",
                    "Players must be online and have leaderboard visibility enabled."));
        }
        inventory.setItem(backSlot, context.button(Material.ARROW,
                context.legacy(NamedTextColor.YELLOW, "") + "Back",
                "Return to Skills & Progression."));
    }

    public record Snapshot(boolean hidden, int selectedMetric, List<MetricEntry> metrics,
                           List<RankedEntry> entries) {
        public Snapshot {
            metrics = List.copyOf(Objects.requireNonNull(metrics, "metrics"));
            entries = List.copyOf(Objects.requireNonNull(entries, "entries"));
            if (metrics.size() != METRIC_SLOTS.length) {
                throw new IllegalArgumentException("exactly four leaderboard metrics are required");
            }
            if (selectedMetric < 0 || selectedMetric >= metrics.size()) {
                throw new IllegalArgumentException("selectedMetric is outside the metric catalogue");
            }
            if (entries.size() > RESULT_SLOTS.length) {
                throw new IllegalArgumentException("at most nine leaderboard entries may be displayed");
            }
        }
    }

    public record MetricEntry(String displayName) {
        public MetricEntry {
            if (displayName == null || displayName.isBlank()) {
                throw new IllegalArgumentException("metric display name is required");
            }
        }
    }

    public record RankedEntry(String playerName, long value) {
        public RankedEntry {
            if (playerName == null || playerName.isBlank()) {
                throw new IllegalArgumentException("ranked player name is required");
            }
        }
    }

    public interface Context {
        ItemStack button(Material material, String title, String... lore);
        String legacy(NamedTextColor color, String text);
    }
}
