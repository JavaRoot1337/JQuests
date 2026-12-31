package ru.javaroot.jquests.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import ru.javaroot.jquests.config.MainConfig;
import ru.javaroot.jquests.config.MessageBundle;
import ru.javaroot.jquests.model.PlayerProfile;
import ru.javaroot.jquests.model.Quest;
import ru.javaroot.jquests.model.QuestPack;
import ru.javaroot.jquests.model.QuestType;
import ru.javaroot.jquests.model.RewardEntry;
import ru.javaroot.jquests.model.Stage;
import ru.javaroot.jquests.platform.ItemBuilder;
import ru.javaroot.jquests.platform.ItemNames;
import ru.javaroot.jquests.platform.TextFormatter;
import ru.javaroot.jquests.service.BossBarService;
import ru.javaroot.jquests.service.ProgressionRules;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class QuestDetailMenu extends SafeMenu {

    private final MenuNavigator navigator;
    private final PlayerProfile profile;
    private final Stage stage;
    private final Quest quest;
    private final int returnPage;
    private final StageQuestsMenu.FilterMode returnFilter;
    private final MessageBundle messages;
    private final BossBarService bossBars;
    private final boolean canTurnIn;
    private final boolean unlocked;

    public QuestDetailMenu(MenuNavigator navigator, PlayerProfile profile, Stage stage, Quest quest,
                           int returnPage, StageQuestsMenu.FilterMode returnFilter, MainConfig config,
                           MessageBundle messages, QuestPack pack, BossBarService bossBars) {
        super(45, TextFormatter.applyPlaceholders(messages.raw("gui.detail.title"), Map.of(
                "id", quest.id(),
                "title", quest.title()
        )));
        this.navigator = navigator;
        this.profile = profile;
        this.stage = stage;
        this.quest = quest;
        this.returnPage = returnPage;
        this.returnFilter = returnFilter;
        this.messages = messages;
        this.bossBars = bossBars;
        this.unlocked = ProgressionRules.isQuestUnlocked(quest, stage, profile, pack, config);
        this.canTurnIn = quest.type() == QuestType.TURN_IN && unlocked && !profile.isCompleted(quest.id());

        fillBorder(config.fillerMaterial());

        long progress = profile.getProgress(quest.id());
        boolean completed = profile.isCompleted(quest.id());
        String status = completed
                ? messages.raw("gui.status-complete")
                : unlocked ? messages.raw("gui.status-open") : messages.raw("gui.status-locked");
        String bar = TextFormatter.progressBar(progress, quest.target(), 12,
                messages.raw("gui.bar-fill", "█"),
                messages.raw("gui.bar-empty", "░"),
                messages.raw("gui.bar-fill-color", "&#6DD17A"),
                messages.raw("gui.bar-empty-color", "&8"));
        String goal = quest.filter().rawLabel().isEmpty() ? ItemNames.questType(quest.type(), messages) : quest.filter().rawLabel();
        inventory.setItem(13, ItemBuilder.menuItem(
                quest.icon(),
                messages.raw("gui.detail.info-name"),
                messages.list("gui.detail.info-lore"),
                Map.of(
                        "title", quest.title(),
                        "status", status,
                        "bar", bar,
                        "progress", String.valueOf(Math.min(progress, quest.target())),
                        "target", String.valueOf(quest.target()),
                        "type", ItemNames.questType(quest.type(), messages),
                        "goal", goal
                ),
                completed
        ));

        int[] rewardSlots = {19, 20, 21, 22, 23, 24, 25};
        List<RewardEntry> rewardList = quest.rewards();
        for (int i = 0; i < rewardList.size() && i < rewardSlots.length; i++) {
            RewardEntry entry = rewardList.get(i);
            Component rewardName = TextFormatter.format(messages.raw("gui.detail.reward-name", "&#E6B450Награда: &f%item%")
                    .replace("%item%", ""))
                    .append(ItemNames.material(entry.material()).color(NamedTextColor.WHITE));
            List<Component> lore = new ArrayList<>();
            Map<String, String> ph = Map.of("amount", String.valueOf(entry.amount()));
            Component extra = describeMeta(entry, messages);
            boolean extraPlaced = false;
            for (String line : messages.list("gui.detail.reward-lore")) {
                if (line.contains("%extra%")) {
                    extraPlaced = true;
                    if (extra != null) {
                        lore.add(extra);
                    }
                    continue;
                }
                lore.add(TextFormatter.format(line, ph));
            }
            if (!extraPlaced && extra != null) {
                lore.add(Math.min(1, lore.size()), extra);
            }
            inventory.setItem(rewardSlots[i], ItemBuilder.menuItem(
                    entry.material(),
                    rewardName,
                    lore,
                    !entry.meta().isEmpty()
            ));
        }

        inventory.setItem(36, ItemBuilder.menuItem(Material.ARROW, messages.raw("gui.back"), List.of(), Map.of(), false));

        if (!completed && unlocked) {
            inventory.setItem(39, ItemBuilder.menuItem(
                    Material.COMPASS,
                    messages.raw("gui.detail.track-name"),
                    messages.list("gui.detail.track-lore"),
                    Map.of(),
                    quest.id().equals(profile.pinnedQuestId())
            ));
        }
        if (canTurnIn) {
            long left = Math.max(0L, quest.target() - progress);
            inventory.setItem(41, ItemBuilder.menuItem(
                    Material.CHEST,
                    messages.raw("gui.detail.turn-in-name"),
                    messages.list("gui.detail.turn-in-lore"),
                    Map.of("left", String.valueOf(left)),
                    true
            ));
        }
        inventory.setItem(44, ItemBuilder.menuItem(Material.BARRIER, messages.raw("gui.close"), List.of(), Map.of(), false));
    }

    @Override
    public void handleClick(InventoryClickEvent event, Player player) {
        int slot = event.getRawSlot();
        if (slot == 36) {
            navigator.playClick(player, profile);
            navigator.openStageQuests(player, stage, returnPage, returnFilter);
        } else if (slot == 39 && unlocked && !profile.isCompleted(quest.id())) {
            if (quest.id().equals(profile.pinnedQuestId())) {
                profile.setPinnedQuestId(null);
                bossBars.hide(player);
                player.sendMessage(messages.component("bossbar.pinned-clear"));
            } else {
                profile.setPinnedQuestId(quest.id());
                bossBars.showOrUpdate(player, profile, quest, profile.getProgress(quest.id()), true);
                player.sendMessage(messages.component("bossbar.pinned-set", Map.of("title", quest.title())));
            }
            navigator.playClick(player, profile);
            navigator.openQuestDetail(player, stage, quest, returnPage, returnFilter);
        } else if (slot == 41 && canTurnIn) {
            navigator.playClick(player, profile);
            navigator.openTurnIn(player, stage, quest, returnPage, returnFilter);
        } else if (slot == 44) {
            navigator.playClick(player, profile);
            player.closeInventory();
        }
    }

    private static Component describeMeta(RewardEntry entry, MessageBundle messages) {
        if (entry.meta().isEmpty()) {
            return null;
        }
        if (entry.meta().fireworkPower() > 0) {
            return TextFormatter.format(messages.raw("gui.detail.meta-firework", "&7Длительность полёта: &f%power%"),
                    Map.of("power", String.valueOf(entry.meta().fireworkPower())));
        }
        if (!entry.meta().storedEnchants().isEmpty()) {
            String prefix = messages.raw("gui.detail.meta-enchants", "&7Чары: &f");
            return TextFormatter.format(prefix).append(ItemNames.enchantments(entry.meta().storedEnchants()));
        }
        if (entry.meta().customName() != null && !entry.meta().customName().isEmpty()) {
            return TextFormatter.format(messages.raw("gui.detail.meta-name", "&7Название: &f%name%"),
                    Map.of("name", entry.meta().customName()));
        }
        return null;
    }
}
