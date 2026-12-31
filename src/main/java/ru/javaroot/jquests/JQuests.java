package ru.javaroot.jquests;

import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;
import ru.javaroot.jquests.command.AdminCommand;
import ru.javaroot.jquests.command.QuestCommand;
import ru.javaroot.jquests.config.ConfigFiles;
import ru.javaroot.jquests.config.MainConfig;
import ru.javaroot.jquests.config.MessageBundle;
import ru.javaroot.jquests.config.QuestLoader;
import ru.javaroot.jquests.gui.MenuNavigator;
import ru.javaroot.jquests.hook.HookRegistry;
import ru.javaroot.jquests.list.BlockActionList;
import ru.javaroot.jquests.list.EntityCombatList;
import ru.javaroot.jquests.list.InventoryActionList;
import ru.javaroot.jquests.list.MenuList;
import ru.javaroot.jquests.list.MovePortalList;
import ru.javaroot.jquests.list.SessionList;
import ru.javaroot.jquests.model.QuestPack;
import ru.javaroot.jquests.platform.PaperTaskRunner;
import ru.javaroot.jquests.platform.TaskRunner;
import ru.javaroot.jquests.service.AbuseGuard;
import ru.javaroot.jquests.service.ActionRunner;
import ru.javaroot.jquests.service.BossBarService;
import ru.javaroot.jquests.service.LeaderboardService;
import ru.javaroot.jquests.service.ProfileService;
import ru.javaroot.jquests.service.QuestService;
import ru.javaroot.jquests.service.RewardService;
import ru.javaroot.jquests.service.TestModeService;
import ru.javaroot.jquests.service.TurnInService;
import ru.javaroot.jquests.storage.QuestStorage;
import ru.javaroot.jquests.storage.StorageFactory;
import ru.javaroot.jquests.update.UpdateChecker;
import ru.javaroot.jquests.update.UpdateCommand;
import ru.javaroot.jquests.update.UpdateDownloader;

import java.io.File;
import java.nio.file.Path;
import java.util.List;

public final class JQuests extends JavaPlugin {

    private static final int STARTER_STAGES = 14;

    private volatile MainConfig mainConfig;
    private volatile MessageBundle messages;
    private volatile QuestPack questPack;

    private ConfigFiles configFiles;
    private TaskRunner tasks;
    private QuestStorage storage;
    private HookRegistry hooks;
    private ProfileService profiles;
    private RewardService rewards;
    private BossBarService bossBars;
    private AbuseGuard abuseGuard;
    private TestModeService testMode;
    private QuestService quests;
    private LeaderboardService leaderboard;
    private MenuNavigator menus;
    private UpdateChecker updateChecker;
    private UpdateCommand updateCommand;

    @Override
    public void onEnable() {
        configFiles = new ConfigFiles(this, getLogger());
        configFiles.ensureDefaults(STARTER_STAGES);
        reloadSnapshots();

        tasks = new PaperTaskRunner(this);
        storage = StorageFactory.create(mainConfig, getDataFolder().toPath(), getLogger());
        storage.initSchema();

        profiles = new ProfileService(storage, tasks, () -> mainConfig, getLogger());
        leaderboard = new LeaderboardService(storage, tasks, () -> mainConfig);
        hooks = new HookRegistry();
        ActionRunner actionRunner = new ActionRunner(tasks, hooks.initEconomy(getLogger()));
        rewards = new RewardService(storage, tasks, actionRunner, () -> mainConfig, () -> messages);
        hooks.initPlaceholders(getPluginMeta().getVersion(), getLogger(), profiles, rewards, leaderboard,
                () -> mainConfig, () -> questPack);

        bossBars = new BossBarService(() -> mainConfig, () -> messages);
        abuseGuard = new AbuseGuard(storage, tasks, () -> mainConfig);
        abuseGuard.preloadPlacedBlocksAsync();
        testMode = new TestModeService();
        quests = new QuestService(profiles, rewards, bossBars, testMode, tasks,
                () -> mainConfig, () -> messages, () -> questPack);
        TurnInService turnIn = new TurnInService(quests);
        menus = new MenuNavigator(profiles, rewards, bossBars, turnIn, testMode, leaderboard, storage, tasks,
                () -> mainConfig, () -> messages, () -> questPack);

        String currentVersion = getPluginMeta().getVersion();
        updateChecker = new UpdateChecker(currentVersion, tasks, () -> mainConfig, () -> messages, getLogger());
        Path updateDir = Bukkit.getUpdateFolderFile().toPath();
        UpdateDownloader downloader = new UpdateDownloader(updateDir, getFile().getName(), currentVersion, tasks, getLogger());
        updateCommand = new UpdateCommand(updateChecker, downloader, tasks, () -> mainConfig, () -> messages);

        registerLists();
        registerCommands();
        startTasks();
        leaderboard.refreshAsync();
        updateChecker.checkOnStartupAsync();
    }

    @Override
    public void onDisable() {
        if (tasks != null) {
            tasks.cancelAll();
        }
        if (menus != null) {
            menus.closeAll();
        }
        if (bossBars != null) {
            bossBars.hideAll();
        }
        if (profiles != null) {
            profiles.flushSync(8L);
        }
        if (hooks != null) {
            hooks.unregister();
        }
        if (storage != null) {
            storage.close();
        }
    }

    private void registerLists() {
        PluginManager pm = Bukkit.getPluginManager();
        pm.registerEvents(new SessionList(profiles, rewards, bossBars, quests, testMode, abuseGuard, menus, tasks,
                updateChecker, () -> mainConfig, () -> messages), this);
        pm.registerEvents(new BlockActionList(quests, abuseGuard, tasks, () -> mainConfig), this);
        pm.registerEvents(new InventoryActionList(this, quests, abuseGuard, tasks, () -> mainConfig), this);
        pm.registerEvents(new EntityCombatList(this, quests, abuseGuard, tasks, () -> mainConfig), this);
        pm.registerEvents(new MovePortalList(quests, abuseGuard, tasks, () -> mainConfig), this);
        pm.registerEvents(new MenuList(menus), this);
    }

    private void registerCommands() {
        QuestCommand questCmd = new QuestCommand(menus, profiles, bossBars,
                () -> mainConfig, () -> messages, () -> questPack);
        AdminCommand adminCmd = new AdminCommand(profiles, quests, rewards, bossBars, abuseGuard, storage, tasks,
                updateCommand, () -> mainConfig, () -> messages, () -> questPack, this::reloadAll, this::switchSeason);

        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> {
            event.registrar().register("quest", "Открыть квесты", List.of("quests"), questCmd);
            event.registrar().register("jq", "Управление JQuests", List.of("jquests"), adminCmd);
        });
    }

    private void startTasks() {
        int autosave = mainConfig.autosaveSeconds();
        tasks.runAsyncTimer(profiles::saveDirtyAsync, autosave, autosave);
        tasks.runAsyncTimer(leaderboard::refreshAsync, 5L, mainConfig.leaderboardRefreshSeconds());
        tasks.runAsyncTimer(abuseGuard::cleanupExpired, 120L, 300L);
        tasks.runGlobalTimer(bossBars::cleanupIdle, 20L * 5L, 20L * 5L);
        long updateIntervalSec = Math.max(900L, mainConfig.updatesCheckIntervalMinutes() * 60L);
        tasks.runAsyncTimer(() -> updateChecker.checkAsync(false), updateIntervalSec, updateIntervalSec);
    }

    private long reloadAll() {
        long start = System.nanoTime();
        if (menus != null) {
            menus.closeAll();
        }
        if (bossBars != null) {
            bossBars.hideAll();
        }
        reloadSnapshots();
        if (leaderboard != null) {
            leaderboard.refreshAsync();
        }
        return (System.nanoTime() - start) / 1_000_000L;
    }

    private void switchSeason(String newSeason) {
        configFiles.saveSeason(newSeason);
        reloadSnapshots();
        if (profiles != null) {
            profiles.reloadSeason(newSeason);
        }
        if (bossBars != null) {
            bossBars.hideAll();
        }
        if (menus != null) {
            menus.closeAll();
        }
        for (var player : Bukkit.getOnlinePlayers()) {
            profiles.loadAsync(player.getUniqueId(), player.getName());
            rewards.refreshPendingCount(player.getUniqueId());
        }
        if (leaderboard != null) {
            leaderboard.refreshAsync();
        }
    }

    private void reloadSnapshots() {
        if (configFiles != null) {
            configFiles.migrateConfigs();
        }
        File dataDir = getDataFolder();
        mainConfig = MainConfig.fromYaml(YamlConfiguration.loadConfiguration(new File(dataDir, "config.yml")));
        messages = new MessageBundle(YamlConfiguration.loadConfiguration(new File(dataDir, "message.yml")));
        questPack = new QuestLoader(getLogger()).loadDirectory(dataDir.toPath().resolve("quests"));
    }
}
