package ru.javaroot.jquests.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import ru.javaroot.jquests.config.MainConfig;
import ru.javaroot.jquests.config.MessageBundle;
import ru.javaroot.jquests.model.PendingReward;
import ru.javaroot.jquests.model.PlayerProfile;
import ru.javaroot.jquests.platform.ItemBuilder;
import ru.javaroot.jquests.platform.ItemNames;
import ru.javaroot.jquests.platform.TextFormatter;
import ru.javaroot.jquests.service.RewardService;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class RewardsMenu extends SafeMenu {

    private static final int[] ITEM_SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43
    };

    private final MenuNavigator navigator;
    private final PlayerProfile profile;
    private final List<PendingReward> pending;
    private final int page;
    private final int pages;
    private final RewardService rewards;
    private final Map<Integer, PendingReward> slotRewards = new HashMap<>();

    public RewardsMenu(MenuNavigator navigator, PlayerProfile profile, List<PendingReward> pending,
                       int requestedPage, MainConfig config, MessageBundle messages, RewardService rewards) {
        super(54, buildTitle(pending.size(), requestedPage, messages));
        this.navigator = navigator;
        this.profile = profile;
        this.pending = pending;
        this.rewards = rewards;
        int perPage = ITEM_SLOTS.length;
        this.pages = Math.max(1, (int) Math.ceil((double) pending.size() / perPage));
        this.page = Math.max(0, Math.min(requestedPage, pages - 1));

        fillBorder(config.fillerMaterial());

        if (pending.isEmpty()) {
            inventory.setItem(22, ItemBuilder.menuItem(
                    Material.GRAY_STAINED_GLASS_PANE,
                    messages.raw("gui.rewards.empty-name"),
                    List.of(),
                    Map.of(),
                    false
            ));
        } else {
            int start = page * perPage;
            for (int i = 0; i < perPage && (start + i) < pending.size(); i++) {
                PendingReward entry = pending.get(start + i);
                int slot = ITEM_SLOTS[i];
                Component itemTitle = TextFormatter.format(messages.raw("gui.rewards.entry-name", "&#E6B450Награда: &f%item%")
                        .replace("%item%", ""))
                        .append(ItemNames.material(entry.material()).color(NamedTextColor.WHITE));
                List<Component> lore = new ArrayList<>();
                Map<String, String> ph = Map.of(
                        "source", entry.rewardId(),
                        "amount", String.valueOf(entry.amount())
                );
                for (String line : messages.list("gui.rewards.entry-lore")) {
                    lore.add(TextFormatter.format(line, ph));
                }
                inventory.setItem(slot, ItemBuilder.menuItem(
                        entry.material(),
                        itemTitle,
                        lore,
                        !entry.meta().isEmpty()
                ));
                slotRewards.put(slot, entry);
            }
        }

        inventory.setItem(45, ItemBuilder.menuItem(Material.ARROW, messages.raw("gui.back"), List.of(), Map.of(), false));
        if (page > 0) {
            inventory.setItem(47, ItemBuilder.menuItem(Material.SPECTRAL_ARROW, messages.raw("gui.prev-page"),
                    List.of(), Map.of("page", String.valueOf(page)), false));
        }
        inventory.setItem(49, ItemBuilder.menuItem(
                Material.CHEST,
                messages.raw("gui.rewards.claim-all-name"),
                messages.list("gui.rewards.claim-all-lore"),
                Map.of(),
                !pending.isEmpty()
        ));
        if (page + 1 < pages) {
            inventory.setItem(51, ItemBuilder.menuItem(Material.SPECTRAL_ARROW, messages.raw("gui.next-page"),
                    List.of(), Map.of("page", String.valueOf(page + 2)), false));
        }
        inventory.setItem(53, ItemBuilder.menuItem(Material.BARRIER, messages.raw("gui.close"), List.of(), Map.of(), false));
    }

    @Override
    public void handleClick(InventoryClickEvent event, Player player) {
        int slot = event.getRawSlot();
        PendingReward entry = slotRewards.get(slot);
        if (entry != null) {
            rewards.claimSingle(player, entry, () -> navigator.openRewards(player, page));
            return;
        }
        if (slot == 45) {
            navigator.playClick(player, profile);
            navigator.openStages(player);
        } else if (slot == 47 && page > 0) {
            navigator.playClick(player, profile);
            navigator.openRewards(player, page - 1);
        } else if (slot == 49) {
            rewards.claimAll(player, pending, () -> navigator.openRewards(player, 0));
        } else if (slot == 51 && page + 1 < pages) {
            navigator.playClick(player, profile);
            navigator.openRewards(player, page + 1);
        } else if (slot == 53) {
            navigator.playClick(player, profile);
            player.closeInventory();
        }
    }

    private static String buildTitle(int count, int requestedPage, MessageBundle messages) {
        int pages = Math.max(1, (int) Math.ceil((double) count / ITEM_SLOTS.length));
        int page = Math.max(0, Math.min(requestedPage, pages - 1));
        return TextFormatter.applyPlaceholders(messages.raw("gui.rewards.title"), Map.of(
                "page", String.valueOf(page + 1),
                "pages", String.valueOf(pages)
        ));
    }
}
