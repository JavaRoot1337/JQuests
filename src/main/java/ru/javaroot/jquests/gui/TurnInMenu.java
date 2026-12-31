package ru.javaroot.jquests.gui;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import ru.javaroot.jquests.config.MainConfig;
import ru.javaroot.jquests.config.MessageBundle;
import ru.javaroot.jquests.model.PlayerProfile;
import ru.javaroot.jquests.model.Quest;
import ru.javaroot.jquests.model.QuestPack;
import ru.javaroot.jquests.model.Stage;
import ru.javaroot.jquests.platform.ItemBuilder;
import ru.javaroot.jquests.platform.TextFormatter;
import ru.javaroot.jquests.service.ProgressionRules;
import ru.javaroot.jquests.service.TurnInService;

import java.util.List;
import java.util.Map;

public final class TurnInMenu extends SafeMenu {

    private final MenuNavigator navigator;
    private final PlayerProfile profile;
    private final Stage stage;
    private final Quest quest;
    private final int returnPage;
    private final StageQuestsMenu.FilterMode returnFilter;
    private final MainConfig config;
    private final MessageBundle messages;
    private final QuestPack pack;
    private final TurnInService turnIn;

    public TurnInMenu(MenuNavigator navigator, PlayerProfile profile, Stage stage, Quest quest,
                      int returnPage, StageQuestsMenu.FilterMode returnFilter, MainConfig config,
                      MessageBundle messages, QuestPack pack, TurnInService turnIn) {
        super(27, TextFormatter.applyPlaceholders(messages.raw("gui.turn-in.title"), Map.of("id", quest.id())));
        this.navigator = navigator;
        this.profile = profile;
        this.stage = stage;
        this.quest = quest;
        this.returnPage = returnPage;
        this.returnFilter = returnFilter;
        this.config = config;
        this.messages = messages;
        this.pack = pack;
        this.turnIn = turnIn;
        fillBorder(config.fillerMaterial());
        renderButtons(0);
    }

    private void renderButtons(int found) {
        long left = Math.max(0L, quest.target() - profile.getProgress(quest.id()));
        inventory.setItem(13, ItemBuilder.menuItem(
                Material.LIME_CONCRETE,
                messages.raw("gui.turn-in.submit-name"),
                messages.list("gui.turn-in.submit-lore"),
                Map.of(
                        "found", String.valueOf(found),
                        "left", String.valueOf(left)
                ),
                found > 0 && left > 0
        ));
        inventory.setItem(18, ItemBuilder.menuItem(Material.ARROW, messages.raw("gui.back"), List.of(), Map.of(), false));
        inventory.setItem(26, ItemBuilder.menuItem(Material.BARRIER, messages.raw("gui.close"), List.of(), Map.of(), false));
    }

    public void refreshFor(Player player) {
        renderButtons(turnIn.countMatching(player, quest.filter()));
    }

    @Override
    public void handleClick(InventoryClickEvent event, Player player) {
        int slot = event.getRawSlot();
        if (slot == 13) {
            if (!ProgressionRules.isQuestUnlocked(quest, stage, profile, pack, config) || profile.isCompleted(quest.id())) {
                player.sendMessage(messages.component("general.quest-locked"));
                navigator.playError(player, profile);
                navigator.openStageQuests(player, stage, returnPage, returnFilter);
                return;
            }
            int taken = turnIn.submitMatching(player, profile, stage, quest);
            if (taken <= 0) {
                navigator.playError(player, profile);
            } else {
                navigator.playClick(player, profile);
            }
            if (profile.isCompleted(quest.id())) {
                navigator.openStageQuests(player, stage, returnPage, returnFilter);
            } else {
                refreshFor(player);
            }
        } else if (slot == 18) {
            navigator.playClick(player, profile);
            navigator.openQuestDetail(player, stage, quest, returnPage, returnFilter);
        } else if (slot == 26) {
            navigator.playClick(player, profile);
            player.closeInventory();
        }
    }
}
