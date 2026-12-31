package ru.javaroot.jquests.gui;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import ru.javaroot.jquests.config.MainConfig;
import ru.javaroot.jquests.config.MessageBundle;
import ru.javaroot.jquests.model.PlayerProfile;
import ru.javaroot.jquests.model.Quest;
import ru.javaroot.jquests.model.QuestPack;
import ru.javaroot.jquests.model.RewardEntry;
import ru.javaroot.jquests.model.Stage;
import ru.javaroot.jquests.platform.ItemBuilder;
import ru.javaroot.jquests.platform.TextFormatter;
import ru.javaroot.jquests.service.ProgressionRules;
import ru.javaroot.jquests.service.RewardService;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class StagesMenu extends SafeMenu {

    private final MenuNavigator navigator;
    private final PlayerProfile profile;
    private final MainConfig config;
    private final MessageBundle messages;
    private final QuestPack pack;
    private final Map<Integer, Stage> slotStages = new HashMap<>();
    private final Quest quickQuest;
    private final int bottomRow;

    public StagesMenu(MenuNavigator navigator, PlayerProfile profile, MainConfig config,
                      MessageBundle messages, QuestPack pack, RewardService rewards) {
        super(config.stagesRows() * 9, TextFormatter.applyPlaceholders(
                messages.raw("gui.stages.title"), Map.of("season", config.season())));
        this.navigator = navigator;
        this.profile = profile;
        this.config = config;
        this.messages = messages;
        this.pack = pack;
        this.bottomRow = (config.stagesRows() - 1) * 9;
        this.quickQuest = ProgressionRules.findFirstAvailableQuest(profile, pack, config);

        fillBorder(config.fillerMaterial());

        List<Integer> slots = config.stageSlots();
        List<Stage> stages = pack.stages();
        for (int i = 0; i < stages.size() && i < slots.size(); i++) {
            Stage stage = stages.get(i);
            int slot = slots.get(i);
            if (slot < 0 || slot >= bottomRow) {
                continue;
            }
            boolean unlocked = ProgressionRules.isStageUnlocked(stage, profile, pack, config);
            int done = profile.completedInStage(stage);
            int total = stage.quests().size();
            int required = ProgressionRules.requiredToUnlockNext(stage, config);
            boolean complete = done >= total && total > 0;
            String status = !unlocked
                    ? messages.raw("gui.status-locked")
                    : complete
                    ? messages.raw("gui.status-complete")
                    : done >= required
                    ? messages.raw("gui.status-threshold")
                    : messages.raw("gui.status-open");
            String bar = TextFormatter.progressBar(done, total, 10,
                    messages.raw("gui.bar-fill", "█"),
                    messages.raw("gui.bar-empty", "░"),
                    messages.raw("gui.bar-fill-color", "&#6DD17A"),
                    messages.raw("gui.bar-empty-color", "&8"));
            Material icon = unlocked ? stage.icon() : Material.IRON_BARS;
            Map<String, String> ph = Map.of(
                    "stage", String.valueOf(stage.number()),
                    "title", stage.title(),
                    "status", status,
                    "bar", bar,
                    "completed", String.valueOf(done),
                    "total", String.valueOf(total),
                    "required", String.valueOf(required),
                    "bonus", formatBonus(stage.bonusRewards(), messages)
            );
            inventory.setItem(slot, ItemBuilder.menuItem(
                    icon,
                    messages.raw("gui.stages.stage-name"),
                    messages.list("gui.stages.stage-lore"),
                    ph,
                    complete
            ));
            slotStages.put(slot, stage);
        }

        if (quickQuest != null) {
            inventory.setItem(bottomRow + 2, ItemBuilder.menuItem(
                    quickQuest.icon(),
                    messages.raw("gui.stages.quick-current-name"),
                    messages.list("gui.stages.quick-current-lore"),
                    Map.of(
                            "title", quickQuest.title(),
                            "progress", String.valueOf(profile.getProgress(quickQuest.id())),
                            "target", String.valueOf(quickQuest.target())
                    ),
                    true
            ));
        } else {
            inventory.setItem(bottomRow + 2, ItemBuilder.menuItem(
                    Material.NETHER_STAR,
                    messages.raw("gui.stages.quick-current-name"),
                    List.of(messages.raw("gui.stages.quick-current-none")),
                    Map.of(),
                    false
            ));
        }

        int pending = rewards.cachedPendingCount(profile.uuid());
        inventory.setItem(bottomRow + 3, ItemBuilder.menuItem(
                Material.ENDER_CHEST,
                messages.raw("gui.stages.rewards-name"),
                messages.list("gui.stages.rewards-lore"),
                Map.of("pending", String.valueOf(pending)),
                pending > 0
        ));

        int totalQuests = Math.max(1, pack.totalQuests());
        int totalDone = profile.completedCount();
        String pct = String.format(Locale.ROOT, "%.1f", (double) totalDone * 100.0 / totalQuests);
        inventory.setItem(bottomRow + 5, ItemBuilder.menuItem(
                Material.GOLDEN_HELMET,
                messages.raw("gui.stages.top-name"),
                messages.list("gui.stages.top-lore"),
                Map.of(
                        "completed", String.valueOf(totalDone),
                        "total", String.valueOf(pack.totalQuests()),
                        "percent", pct
                ),
                false
        ));

        inventory.setItem(bottomRow + 6, ItemBuilder.menuItem(
                Material.COMPARATOR,
                messages.raw("gui.stages.settings-name"),
                messages.list("gui.stages.settings-lore"),
                Map.of(),
                false
        ));

        inventory.setItem(bottomRow + 8, ItemBuilder.menuItem(
                Material.BARRIER,
                messages.raw("gui.close"),
                List.of(),
                Map.of(),
                false
        ));
    }

    @Override
    public void handleClick(InventoryClickEvent event, Player player) {
        int slot = event.getRawSlot();
        Stage stage = slotStages.get(slot);
        if (stage != null) {
            if (!ProgressionRules.isStageUnlocked(stage, profile, pack, config)) {
                player.sendMessage(messages.component("general.stage-locked"));
                navigator.playError(player, profile);
                return;
            }
            navigator.playClick(player, profile);
            navigator.openStageQuests(player, stage, 0, StageQuestsMenu.FilterMode.ALL);
            return;
        }
        if (slot == bottomRow + 2 && quickQuest != null) {
            Stage qs = pack.stage(quickQuest.stageNumber());
            if (qs != null) {
                navigator.playClick(player, profile);
                navigator.openQuestDetail(player, qs, quickQuest, 0, StageQuestsMenu.FilterMode.ALL);
            }
        } else if (slot == bottomRow + 3) {
            navigator.playClick(player, profile);
            navigator.openRewards(player, 0);
        } else if (slot == bottomRow + 5) {
            navigator.playClick(player, profile);
            navigator.openLeaderboard(player);
        } else if (slot == bottomRow + 6) {
            navigator.playClick(player, profile);
            navigator.openSettings(player);
        } else if (slot == bottomRow + 8) {
            navigator.playClick(player, profile);
            player.closeInventory();
        }
    }

    private static String formatBonus(List<RewardEntry> bonus, MessageBundle messages) {
        if (bonus == null || bonus.isEmpty()) {
            return messages.raw("gui.stages.bonus-none", "нет");
        }
        return TextFormatter.applyPlaceholders(messages.raw("gui.stages.bonus-count", "%count% поз."),
                Map.of("count", String.valueOf(bonus.size())));
    }
}
