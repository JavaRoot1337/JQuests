package ru.javaroot.jquests.gui;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import ru.javaroot.jquests.config.MainConfig;
import ru.javaroot.jquests.config.MessageBundle;
import ru.javaroot.jquests.model.PlayerProfile;
import ru.javaroot.jquests.model.Quest;
import ru.javaroot.jquests.model.QuestPack;
import ru.javaroot.jquests.model.Stage;
import ru.javaroot.jquests.platform.SoundPlayer;
import ru.javaroot.jquests.platform.TaskRunner;
import ru.javaroot.jquests.service.BossBarService;
import ru.javaroot.jquests.service.LeaderboardService;
import ru.javaroot.jquests.service.ProfileService;
import ru.javaroot.jquests.service.RewardService;
import ru.javaroot.jquests.service.TestModeService;
import ru.javaroot.jquests.service.TurnInService;
import ru.javaroot.jquests.storage.QuestStorage;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public final class MenuNavigator {

    private final ProfileService profiles;
    private final RewardService rewards;
    private final BossBarService bossBars;
    private final TurnInService turnIn;
    private final TestModeService testMode;
    private final LeaderboardService leaderboard;
    private final QuestStorage storage;
    private final TaskRunner tasks;
    private final Supplier<MainConfig> configSupplier;
    private final Supplier<MessageBundle> messagesSupplier;
    private final Supplier<QuestPack> packSupplier;
    private final ConcurrentHashMap<UUID, Long> clickTimes = new ConcurrentHashMap<>();

    public MenuNavigator(ProfileService profiles, RewardService rewards, BossBarService bossBars,
                         TurnInService turnIn, TestModeService testMode, LeaderboardService leaderboard,
                         QuestStorage storage, TaskRunner tasks, Supplier<MainConfig> configSupplier,
                         Supplier<MessageBundle> messagesSupplier, Supplier<QuestPack> packSupplier) {
        this.profiles = profiles;
        this.rewards = rewards;
        this.bossBars = bossBars;
        this.turnIn = turnIn;
        this.testMode = testMode;
        this.leaderboard = leaderboard;
        this.storage = storage;
        this.tasks = tasks;
        this.configSupplier = configSupplier;
        this.messagesSupplier = messagesSupplier;
        this.packSupplier = packSupplier;
    }

    public boolean canClick(UUID uuid) {
        long cd = configSupplier.get().guiClickCooldownMs();
        if (cd <= 0L) {
            return true;
        }
        long now = System.currentTimeMillis();
        Long prev = clickTimes.get(uuid);
        if (prev != null && now < prev) {
            return false;
        }
        clickTimes.put(uuid, now + cd);
        return true;
    }

    public void playClick(Player player, PlayerProfile profile) {
        if (profile != null && profile.soundsEnabled()) {
            SoundPlayer.play(player, configSupplier.get().sound("click"));
        }
    }

    public void playError(Player player, PlayerProfile profile) {
        if (profile != null && profile.soundsEnabled()) {
            SoundPlayer.play(player, configSupplier.get().sound("error"));
        }
    }

    public void openStages(Player player) {
        PlayerProfile profile = requireProfile(player);
        if (profile == null) {
            return;
        }
        StagesMenu menu = new StagesMenu(this, profile, configSupplier.get(), messagesSupplier.get(),
                packSupplier.get(), rewards);
        player.openInventory(menu.getInventory());
    }

    public void openStageQuests(Player player, Stage stage, int page, StageQuestsMenu.FilterMode filter) {
        PlayerProfile profile = requireProfile(player);
        if (profile == null) {
            return;
        }
        StageQuestsMenu menu = new StageQuestsMenu(this, profile, stage, page, filter,
                configSupplier.get(), messagesSupplier.get(), packSupplier.get(), bossBars);
        player.openInventory(menu.getInventory());
    }

    public void openQuestDetail(Player player, Stage stage, Quest quest, int returnPage,
                                StageQuestsMenu.FilterMode returnFilter) {
        PlayerProfile profile = requireProfile(player);
        if (profile == null) {
            return;
        }
        QuestDetailMenu menu = new QuestDetailMenu(this, profile, stage, quest, returnPage, returnFilter,
                configSupplier.get(), messagesSupplier.get(), packSupplier.get(), bossBars);
        player.openInventory(menu.getInventory());
    }

    public void openTurnIn(Player player, Stage stage, Quest quest, int returnPage,
                           StageQuestsMenu.FilterMode returnFilter) {
        PlayerProfile profile = requireProfile(player);
        if (profile == null) {
            return;
        }
        TurnInMenu menu = new TurnInMenu(this, profile, stage, quest, returnPage, returnFilter,
                configSupplier.get(), messagesSupplier.get(), packSupplier.get(), turnIn);
        menu.refreshFor(player);
        player.openInventory(menu.getInventory());
    }

    public void openRewards(Player player, int page) {
        PlayerProfile profile = requireProfile(player);
        if (profile == null) {
            return;
        }
        MainConfig config = configSupplier.get();
        MessageBundle messages = messagesSupplier.get();
        tasks.runAsync(() -> {
            var list = storage.loadPendingRewards(config.season(), player.getUniqueId());
            tasks.runAtEntity(player, () -> {
                RewardsMenu menu = new RewardsMenu(this, profile, list, page, config, messages, rewards);
                player.openInventory(menu.getInventory());
            });
        });
    }

    public void openLeaderboard(Player player) {
        PlayerProfile profile = requireProfile(player);
        if (profile == null) {
            return;
        }
        LeaderboardMenu menu = new LeaderboardMenu(this, profile, leaderboard.entries(),
                configSupplier.get(), messagesSupplier.get(), packSupplier.get());
        player.openInventory(menu.getInventory());
    }

    public void openSettings(Player player) {
        PlayerProfile profile = requireProfile(player);
        if (profile == null) {
            return;
        }
        SettingsMenu menu = new SettingsMenu(this, profile, configSupplier.get(), messagesSupplier.get(), bossBars);
        player.openInventory(menu.getInventory());
    }

    public void openTest(Player player, int page) {
        PlayerProfile profile = requireProfile(player);
        if (profile == null) {
            return;
        }
        testMode.enable(player.getUniqueId());
        TestMenu menu = new TestMenu(this, profile, testMode, bossBars, page, configSupplier.get(), messagesSupplier.get());
        player.openInventory(menu.getInventory());
    }

    public void closeIfCustom(Player player) {
        if (player.getOpenInventory().getTopInventory().getHolder() instanceof SafeMenu) {
            player.closeInventory();
        }
        clickTimes.remove(player.getUniqueId());
    }

    public void closeAll() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            tasks.runAtEntity(player, () -> closeIfCustom(player));
        }
    }

    private PlayerProfile requireProfile(Player player) {
        PlayerProfile profile = profiles.getLoaded(player.getUniqueId());
        if (profile == null) {
            player.sendMessage(messagesSupplier.get().component("general.profile-loading"));
            return null;
        }
        return profile;
    }
}
