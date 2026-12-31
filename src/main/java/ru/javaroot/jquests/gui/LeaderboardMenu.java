package ru.javaroot.jquests.gui;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import ru.javaroot.jquests.config.MainConfig;
import ru.javaroot.jquests.config.MessageBundle;
import ru.javaroot.jquests.model.LeaderboardEntry;
import ru.javaroot.jquests.model.PlayerProfile;
import ru.javaroot.jquests.model.QuestPack;
import ru.javaroot.jquests.platform.ItemBuilder;
import ru.javaroot.jquests.platform.TextFormatter;

import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class LeaderboardMenu extends SafeMenu {

    private static final int[] SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34
    };

    private final MenuNavigator navigator;
    private final PlayerProfile profile;

    public LeaderboardMenu(MenuNavigator navigator, PlayerProfile profile, List<LeaderboardEntry> entries,
                           MainConfig config, MessageBundle messages, QuestPack pack) {
        super(45, TextFormatter.applyPlaceholders(messages.raw("gui.leaderboard.title"),
                Map.of("season", config.season())));
        this.navigator = navigator;
        this.profile = profile;
        fillBorder(config.fillerMaterial());

        int total = Math.max(1, pack.totalQuests());
        for (int i = 0; i < entries.size() && i < SLOTS.length; i++) {
            LeaderboardEntry entry = entries.get(i);
            String pct = String.format(Locale.ROOT, "%.1f", (double) entry.completedCount() * 100.0 / total);
            Material icon = switch (i) {
                case 0 -> Material.GOLD_BLOCK;
                case 1 -> Material.IRON_BLOCK;
                case 2 -> Material.COPPER_BLOCK;
                default -> Material.PLAYER_HEAD;
            };
            inventory.setItem(SLOTS[i], ItemBuilder.menuItem(
                    icon,
                    messages.raw("gui.leaderboard.entry-name"),
                    messages.list("gui.leaderboard.entry-lore"),
                    Map.of(
                            "pos", String.valueOf(i + 1),
                            "name", entry.name(),
                            "completed", String.valueOf(entry.completedCount()),
                            "total", String.valueOf(pack.totalQuests()),
                            "percent", pct
                    ),
                    i < 3
            ));
        }
        inventory.setItem(36, ItemBuilder.menuItem(Material.ARROW, messages.raw("gui.back"), List.of(), Map.of(), false));
        inventory.setItem(44, ItemBuilder.menuItem(Material.BARRIER, messages.raw("gui.close"), List.of(), Map.of(), false));
    }

    @Override
    public void handleClick(InventoryClickEvent event, Player player) {
        int slot = event.getRawSlot();
        if (slot == 36) {
            navigator.playClick(player, profile);
            navigator.openStages(player);
        } else if (slot == 44) {
            navigator.playClick(player, profile);
            player.closeInventory();
        }
    }
}
