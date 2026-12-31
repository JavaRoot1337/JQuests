package ru.javaroot.jquests.gui;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import ru.javaroot.jquests.config.MainConfig;
import ru.javaroot.jquests.config.MessageBundle;
import ru.javaroot.jquests.model.PlayerProfile;
import ru.javaroot.jquests.model.Quest;
import ru.javaroot.jquests.model.Stage;
import ru.javaroot.jquests.platform.ItemBuilder;
import ru.javaroot.jquests.platform.ItemNames;
import ru.javaroot.jquests.platform.TextFormatter;
import ru.javaroot.jquests.service.BossBarService;
import ru.javaroot.jquests.service.TestModeService;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class TestMenu extends SafeMenu {

    private final MenuNavigator navigator;
    private final PlayerProfile profile;
    private final TestModeService testMode;
    private final BossBarService bossBars;
    private final MessageBundle messages;
    private final int page;
    private final int pages;
    private final Map<Integer, Quest> slotQuests = new HashMap<>();

    public TestMenu(MenuNavigator navigator, PlayerProfile profile, TestModeService testMode,
                    BossBarService bossBars, int requestedPage, MainConfig config, MessageBundle messages) {
        super(54, buildTitle(profile, testMode, requestedPage, config, messages));
        this.navigator = navigator;
        this.profile = profile;
        this.testMode = testMode;
        this.bossBars = bossBars;
        this.messages = messages;

        Stage stage = testMode.stage();
        List<Quest> all = stage.quests();
        List<Integer> slots = config.questSlots();
        int perPage = Math.max(1, slots.size());
        this.pages = Math.max(1, (int) Math.ceil((double) all.size() / perPage));
        this.page = Math.max(0, Math.min(requestedPage, pages - 1));

        fillBorder(config.fillerMaterial());

        int start = page * perPage;
        for (int i = 0; i < perPage && (start + i) < all.size(); i++) {
            Quest quest = all.get(start + i);
            int slot = slots.get(i);
            boolean done = testMode.isCompleted(profile.uuid(), quest.id());
            String status = done ? messages.raw("gui.status-complete") : messages.raw("gui.status-available");
            String color = done ? "&#6DD17A" : "&#E6B450";
            Material icon = done ? Material.LIME_DYE : quest.icon();
            Map<String, String> ph = Map.of(
                    "color", color,
                    "type", ItemNames.questType(quest.type(), messages),
                    "id", quest.id(),
                    "status", status,
                    "progress", done ? "1" : "0"
            );
            inventory.setItem(slot, ItemBuilder.menuItem(
                    icon,
                    messages.raw("gui.test.quest-name"),
                    messages.list("gui.test.quest-lore"),
                    ph,
                    done
            ));
            slotQuests.put(slot, quest);
        }

        inventory.setItem(45, ItemBuilder.menuItem(Material.ARROW, messages.raw("gui.back"), List.of(), Map.of(), false));
        if (page > 0) {
            inventory.setItem(47, ItemBuilder.menuItem(Material.SPECTRAL_ARROW, messages.raw("gui.prev-page"),
                    List.of(), Map.of("page", String.valueOf(page)), false));
        }
        inventory.setItem(49, ItemBuilder.menuItem(
                Material.TNT,
                messages.raw("gui.test.reset-name"),
                messages.list("gui.test.reset-lore"),
                Map.of(),
                false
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
        Quest quest = slotQuests.get(slot);
        if (quest != null) {
            if (testMode.isCompleted(player.getUniqueId(), quest.id())) {
                navigator.playError(player, profile);
                return;
            }
            testMode.setActiveQuest(player.getUniqueId(), quest.id());
            bossBars.showOrUpdate(player, profile, quest, 0L, true);
            player.sendMessage(messages.component("bossbar.pinned-set", Map.of(
                    "title", ItemNames.questType(quest.type(), messages)
            )));
            navigator.playClick(player, profile);
            if (event.isLeftClick()) {
                player.closeInventory();
            }
            return;
        }
        if (slot == 45) {
            navigator.playClick(player, profile);
            navigator.openStages(player);
        } else if (slot == 47 && page > 0) {
            navigator.playClick(player, profile);
            navigator.openTest(player, page - 1);
        } else if (slot == 49) {
            testMode.reset(player.getUniqueId());
            bossBars.hide(player);
            player.sendMessage(messages.component("gui.test.reset-chat"));
            navigator.playClick(player, profile);
            navigator.openTest(player, 0);
        } else if (slot == 51 && page + 1 < pages) {
            navigator.playClick(player, profile);
            navigator.openTest(player, page + 1);
        } else if (slot == 53) {
            navigator.playClick(player, profile);
            player.closeInventory();
        }
    }

    private static String buildTitle(PlayerProfile profile, TestModeService testMode,
                                     int requestedPage, MainConfig config, MessageBundle messages) {
        int total = testMode.stage().quests().size();
        int done = testMode.completedCount(profile.uuid());
        int perPage = Math.max(1, config.questSlots().size());
        int pages = Math.max(1, (int) Math.ceil((double) total / perPage));
        int page = Math.max(0, Math.min(requestedPage, pages - 1));
        return TextFormatter.applyPlaceholders(messages.raw("gui.test.title"), Map.of(
                "done", String.valueOf(done),
                "total", String.valueOf(total),
                "page", String.valueOf(page + 1),
                "pages", String.valueOf(pages)
        ));
    }
}
