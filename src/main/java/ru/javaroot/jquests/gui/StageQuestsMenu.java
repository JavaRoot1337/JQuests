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
import ru.javaroot.jquests.platform.ItemNames;
import ru.javaroot.jquests.platform.TextFormatter;
import ru.javaroot.jquests.service.BossBarService;
import ru.javaroot.jquests.service.ProgressionRules;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class StageQuestsMenu extends SafeMenu {

    public enum FilterMode {
        ALL,
        AVAILABLE,
        ACTIVE,
        COMPLETED;

        public FilterMode next() {
            FilterMode[] values = values();
            return values[(ordinal() + 1) % values.length];
        }
    }

    private final MenuNavigator navigator;
    private final PlayerProfile profile;
    private final Stage stage;
    private final int page;
    private final int pages;
    private final FilterMode filter;
    private final MainConfig config;
    private final MessageBundle messages;
    private final QuestPack pack;
    private final BossBarService bossBars;
    private final Map<Integer, Quest> slotQuests = new HashMap<>();

    public StageQuestsMenu(MenuNavigator navigator, PlayerProfile profile, Stage stage,
                           int requestedPage, FilterMode filter, MainConfig config,
                           MessageBundle messages, QuestPack pack, BossBarService bossBars) {
        super(54, buildTitle(stage, requestedPage, filter, profile, pack, config, messages));
        this.navigator = navigator;
        this.profile = profile;
        this.stage = stage;
        this.filter = filter;
        this.config = config;
        this.messages = messages;
        this.pack = pack;
        this.bossBars = bossBars;

        List<Quest> filtered = filterQuests(stage, profile, pack, config, filter);
        List<Integer> slots = config.questSlots();
        int perPage = Math.max(1, slots.size());
        this.pages = Math.max(1, (int) Math.ceil((double) filtered.size() / perPage));
        this.page = Math.max(0, Math.min(requestedPage, pages - 1));

        fillBorder(config.fillerMaterial());

        int start = page * perPage;
        for (int i = 0; i < perPage && (start + i) < filtered.size(); i++) {
            Quest quest = filtered.get(start + i);
            int slot = slots.get(i);
            boolean completed = profile.isCompleted(quest.id());
            boolean unlocked = ProgressionRules.isQuestUnlocked(quest, stage, profile, pack, config);
            long progress = profile.getProgress(quest.id());
            String status = completed
                    ? messages.raw("gui.status-complete")
                    : !unlocked
                    ? messages.raw("gui.status-locked")
                    : progress > 0
                    ? messages.raw("gui.status-open")
                    : messages.raw("gui.status-available");
            String color = completed ? "&#6DD17A" : (!unlocked ? "&#E06C75" : "&#E6B450");
            Material icon = !unlocked ? Material.GRAY_DYE : (completed ? Material.LIME_DYE : quest.icon());
            String bar = TextFormatter.progressBar(progress, quest.target(), 10,
                    messages.raw("gui.bar-fill", "█"),
                    messages.raw("gui.bar-empty", "░"),
                    messages.raw("gui.bar-fill-color", "&#6DD17A"),
                    messages.raw("gui.bar-empty-color", "&8"));
            String goal = quest.filter().rawLabel().isEmpty() ? ItemNames.questType(quest.type(), messages) : quest.filter().rawLabel();
            Map<String, String> ph = Map.of(
                    "color", color,
                    "id", quest.id(),
                    "title", quest.title(),
                    "status", status,
                    "bar", bar,
                    "progress", String.valueOf(Math.min(progress, quest.target())),
                    "target", String.valueOf(quest.target()),
                    "goal", goal,
                    "reward_count", String.valueOf(quest.rewards().size())
            );
            inventory.setItem(slot, ItemBuilder.menuItem(
                    icon,
                    messages.raw("gui.quests.quest-name"),
                    messages.list("gui.quests.quest-lore"),
                    ph,
                    quest.id().equals(profile.pinnedQuestId())
            ));
            slotQuests.put(slot, quest);
        }

        inventory.setItem(45, ItemBuilder.menuItem(Material.ARROW, messages.raw("gui.back"), List.of(), Map.of(), false));
        if (page > 0) {
            inventory.setItem(47, ItemBuilder.menuItem(Material.SPECTRAL_ARROW, messages.raw("gui.prev-page"),
                    List.of(), Map.of("page", String.valueOf(page)), false));
        }
        inventory.setItem(49, ItemBuilder.menuItem(
                Material.HOPPER,
                messages.raw("gui.quests.filter-name"),
                messages.list("gui.quests.filter-lore"),
                Map.of("filter", filterName(filter, messages)),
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
            boolean unlocked = ProgressionRules.isQuestUnlocked(quest, stage, profile, pack, config);
            if (event.isRightClick()) {
                if (!unlocked || profile.isCompleted(quest.id())) {
                    navigator.playError(player, profile);
                    return;
                }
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
                navigator.openStageQuests(player, stage, page, filter);
                return;
            }
            if (!unlocked && !profile.isCompleted(quest.id())) {
                player.sendMessage(messages.component("general.quest-locked"));
                navigator.playError(player, profile);
                return;
            }
            navigator.playClick(player, profile);
            navigator.openQuestDetail(player, stage, quest, page, filter);
            return;
        }
        if (slot == 45) {
            navigator.playClick(player, profile);
            navigator.openStages(player);
        } else if (slot == 47 && page > 0) {
            navigator.playClick(player, profile);
            navigator.openStageQuests(player, stage, page - 1, filter);
        } else if (slot == 49) {
            navigator.playClick(player, profile);
            navigator.openStageQuests(player, stage, 0, filter.next());
        } else if (slot == 51 && page + 1 < pages) {
            navigator.playClick(player, profile);
            navigator.openStageQuests(player, stage, page + 1, filter);
        } else if (slot == 53) {
            navigator.playClick(player, profile);
            player.closeInventory();
        }
    }

    private static List<Quest> filterQuests(Stage stage, PlayerProfile profile, QuestPack pack,
                                            MainConfig config, FilterMode filter) {
        List<Quest> out = new ArrayList<>();
        for (Quest quest : stage.quests()) {
            boolean done = profile.isCompleted(quest.id());
            boolean unlocked = ProgressionRules.isQuestUnlocked(quest, stage, profile, pack, config);
            long progress = profile.getProgress(quest.id());
            boolean include = switch (filter) {
                case ALL -> true;
                case AVAILABLE -> unlocked && !done;
                case ACTIVE -> unlocked && !done && progress > 0;
                case COMPLETED -> done;
            };
            if (include) {
                out.add(quest);
            }
        }
        return out;
    }

    private static String buildTitle(Stage stage, int requestedPage, FilterMode filter, PlayerProfile profile,
                                     QuestPack pack, MainConfig config, MessageBundle messages) {
        int total = filterQuests(stage, profile, pack, config, filter).size();
        int perPage = Math.max(1, config.questSlots().size());
        int pages = Math.max(1, (int) Math.ceil((double) total / perPage));
        int page = Math.max(0, Math.min(requestedPage, pages - 1));
        return TextFormatter.applyPlaceholders(messages.raw("gui.quests.title"), Map.of(
                "stage", String.valueOf(stage.number()),
                "title", stage.title(),
                "page", String.valueOf(page + 1),
                "pages", String.valueOf(pages)
        ));
    }

    private static String filterName(FilterMode mode, MessageBundle messages) {
        return switch (mode) {
            case ALL -> messages.raw("gui.quests.filter-all");
            case AVAILABLE -> messages.raw("gui.quests.filter-available");
            case ACTIVE -> messages.raw("gui.quests.filter-active");
            case COMPLETED -> messages.raw("gui.quests.filter-completed");
        };
    }
}
