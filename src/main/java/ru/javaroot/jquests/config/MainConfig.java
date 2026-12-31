package ru.javaroot.jquests.config;

import net.kyori.adventure.bossbar.BossBar;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import ru.javaroot.jquests.platform.SoundPlayer;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class MainConfig {

    private final String season;
    private final String storageType;
    private final String sqliteFile;
    private final String mysqlHost;
    private final int mysqlPort;
    private final String mysqlDatabase;
    private final String mysqlUsername;
    private final String mysqlPassword;
    private final String mysqlParams;
    private final int mysqlPoolSize;
    private final long mysqlMaxLifetimeMs;
    private final int autosaveSeconds;
    private final boolean requireActiveQuest;
    private final boolean strictSequentialQuests;
    private final boolean strictSequentialStages;
    private final boolean countLockedQuests;
    private final Set<String> allowedWorlds;
    private final Set<String> disabledWorlds;
    private final boolean ignoreCreative;
    private final boolean respectCancelledEvents;
    private final boolean bossbarEnabled;
    private final BossBar.Color bossbarColor;
    private final BossBar.Overlay bossbarOverlay;
    private final boolean bossbarAutoTrack;
    private final int bossbarAutoHideSeconds;
    private final long bossbarThrottleMs;
    private final boolean actionbarEnabled;
    private final long actionbarThrottleMs;
    private final boolean titleOnQuestComplete;
    private final boolean titleOnStageComplete;
    private final boolean particlesOnComplete;
    private final boolean broadcastStageComplete;
    private final Map<String, SoundPlayer.ParsedSound> sounds;
    private final boolean autoDeliverRewards;
    private final boolean notifyPendingOnJoin;
    private final int maxClaimBatch;
    private final boolean trackPlacedBlocks;
    private final int portalCooldownSeconds;
    private final int milkCooldownSeconds;
    private final double maxMoveStepBlocks;
    private final double moveFlushDistance;
    private final boolean uniquePositions;
    private final boolean persistAbuseInStorage;
    private final long guiClickCooldownMs;
    private final int stagesRows;
    private final Material fillerMaterial;
    private final List<Integer> stageSlots;
    private final List<Integer> questSlots;
    private final int leaderboardRefreshSeconds;
    private final boolean updatesEnabled;
    private final String updatesGithubRepo;
    private final boolean updatesCheckOnStartup;
    private final int updatesCheckIntervalMinutes;
    private final boolean updatesNotifyAdminsOnJoin;
    private final boolean updatesIncludePrereleases;
    private final boolean updatesAllowCommandDownload;

    public MainConfig(
            String season,
            String storageType,
            String sqliteFile,
            String mysqlHost,
            int mysqlPort,
            String mysqlDatabase,
            String mysqlUsername,
            String mysqlPassword,
            String mysqlParams,
            int mysqlPoolSize,
            long mysqlMaxLifetimeMs,
            int autosaveSeconds,
            boolean requireActiveQuest,
            boolean strictSequentialQuests,
            boolean strictSequentialStages,
            boolean countLockedQuests,
            Set<String> allowedWorlds,
            Set<String> disabledWorlds,
            boolean ignoreCreative,
            boolean respectCancelledEvents,
            boolean bossbarEnabled,
            BossBar.Color bossbarColor,
            BossBar.Overlay bossbarOverlay,
            boolean bossbarAutoTrack,
            int bossbarAutoHideSeconds,
            long bossbarThrottleMs,
            boolean actionbarEnabled,
            long actionbarThrottleMs,
            boolean titleOnQuestComplete,
            boolean titleOnStageComplete,
            boolean particlesOnComplete,
            boolean broadcastStageComplete,
            Map<String, SoundPlayer.ParsedSound> sounds,
            boolean autoDeliverRewards,
            boolean notifyPendingOnJoin,
            int maxClaimBatch,
            boolean trackPlacedBlocks,
            int portalCooldownSeconds,
            int milkCooldownSeconds,
            double maxMoveStepBlocks,
            double moveFlushDistance,
            boolean uniquePositions,
            boolean persistAbuseInStorage,
            long guiClickCooldownMs,
            int stagesRows,
            Material fillerMaterial,
            List<Integer> stageSlots,
            List<Integer> questSlots,
            int leaderboardRefreshSeconds,
            boolean updatesEnabled,
            String updatesGithubRepo,
            boolean updatesCheckOnStartup,
            int updatesCheckIntervalMinutes,
            boolean updatesNotifyAdminsOnJoin,
            boolean updatesIncludePrereleases,
            boolean updatesAllowCommandDownload
    ) {
        this.season = season;
        this.storageType = storageType;
        this.sqliteFile = sqliteFile;
        this.mysqlHost = mysqlHost;
        this.mysqlPort = mysqlPort;
        this.mysqlDatabase = mysqlDatabase;
        this.mysqlUsername = mysqlUsername;
        this.mysqlPassword = mysqlPassword;
        this.mysqlParams = mysqlParams;
        this.mysqlPoolSize = mysqlPoolSize;
        this.mysqlMaxLifetimeMs = mysqlMaxLifetimeMs;
        this.autosaveSeconds = autosaveSeconds;
        this.requireActiveQuest = requireActiveQuest;
        this.strictSequentialQuests = strictSequentialQuests;
        this.strictSequentialStages = strictSequentialStages;
        this.countLockedQuests = countLockedQuests;
        this.allowedWorlds = allowedWorlds;
        this.disabledWorlds = disabledWorlds;
        this.ignoreCreative = ignoreCreative;
        this.respectCancelledEvents = respectCancelledEvents;
        this.bossbarEnabled = bossbarEnabled;
        this.bossbarColor = bossbarColor;
        this.bossbarOverlay = bossbarOverlay;
        this.bossbarAutoTrack = bossbarAutoTrack;
        this.bossbarAutoHideSeconds = bossbarAutoHideSeconds;
        this.bossbarThrottleMs = bossbarThrottleMs;
        this.actionbarEnabled = actionbarEnabled;
        this.actionbarThrottleMs = actionbarThrottleMs;
        this.titleOnQuestComplete = titleOnQuestComplete;
        this.titleOnStageComplete = titleOnStageComplete;
        this.particlesOnComplete = particlesOnComplete;
        this.broadcastStageComplete = broadcastStageComplete;
        this.sounds = sounds;
        this.autoDeliverRewards = autoDeliverRewards;
        this.notifyPendingOnJoin = notifyPendingOnJoin;
        this.maxClaimBatch = maxClaimBatch;
        this.trackPlacedBlocks = trackPlacedBlocks;
        this.portalCooldownSeconds = portalCooldownSeconds;
        this.milkCooldownSeconds = milkCooldownSeconds;
        this.maxMoveStepBlocks = maxMoveStepBlocks;
        this.moveFlushDistance = moveFlushDistance;
        this.uniquePositions = uniquePositions;
        this.persistAbuseInStorage = persistAbuseInStorage;
        this.guiClickCooldownMs = guiClickCooldownMs;
        this.stagesRows = stagesRows;
        this.fillerMaterial = fillerMaterial;
        this.stageSlots = stageSlots;
        this.questSlots = questSlots;
        this.leaderboardRefreshSeconds = leaderboardRefreshSeconds;
        this.updatesEnabled = updatesEnabled;
        this.updatesGithubRepo = updatesGithubRepo;
        this.updatesCheckOnStartup = updatesCheckOnStartup;
        this.updatesCheckIntervalMinutes = updatesCheckIntervalMinutes;
        this.updatesNotifyAdminsOnJoin = updatesNotifyAdminsOnJoin;
        this.updatesIncludePrereleases = updatesIncludePrereleases;
        this.updatesAllowCommandDownload = updatesAllowCommandDownload;
    }

    public static MainConfig fromYaml(YamlConfiguration yaml) {
        String season = nonBlank(yaml.getString("season"), "s1");
        String storageType = nonBlank(yaml.getString("storage.type"), "sqlite").toLowerCase(Locale.ROOT);
        if (!storageType.equals("mysql") && !storageType.equals("mariadb")) {
            storageType = "sqlite";
        }
        String sqliteFile = nonBlank(yaml.getString("storage.sqlite-file"), "jquests.db");
        String mysqlHost = nonBlank(yaml.getString("storage.mysql.host"), "127.0.0.1");
        int mysqlPort = clamp(yaml.getInt("storage.mysql.port", 3306), 1, 65535);
        String mysqlDatabase = nonBlank(yaml.getString("storage.mysql.database"), "jquests");
        String mysqlUsername = nonBlank(yaml.getString("storage.mysql.username"), "root");
        String mysqlPassword = yaml.getString("storage.mysql.password", "");
        String mysqlParams = nonBlank(yaml.getString("storage.mysql.params"), "useSSL=false&characterEncoding=utf8");
        int mysqlPoolSize = clamp(yaml.getInt("storage.mysql.pool-size", 8), 1, 32);
        long mysqlMaxLifetime = Math.max(60_000L, yaml.getLong("storage.mysql.max-lifetime-ms", 1_800_000L));
        int autosaveSeconds = clamp(yaml.getInt("autosave-seconds", 60), 10, 3600);

        boolean requireActive = yaml.getBoolean("progression.require-active-quest", true);
        boolean strictQuests = yaml.getBoolean("progression.strict-sequential-quests", true);
        boolean strictStages = yaml.getBoolean("progression.strict-sequential-stages", true);
        boolean countLocked = yaml.getBoolean("progression.count-locked-quests", false);
        Set<String> allowedWorlds = toLowerSet(yaml.getStringList("progression.allowed-worlds"));
        Set<String> disabledWorlds = toLowerSet(yaml.getStringList("progression.disabled-worlds"));
        boolean ignoreCreative = yaml.getBoolean("progression.ignore-creative", true);
        boolean respectCancelled = yaml.getBoolean("progression.respect-cancelled-events", true);

        boolean bossbarEnabled = yaml.getBoolean("bossbar.enabled", true);
        BossBar.Color bossbarColor = parseColor(yaml.getString("bossbar.color"), BossBar.Color.GREEN);
        BossBar.Overlay bossbarOverlay = parseOverlay(yaml.getString("bossbar.overlay"), BossBar.Overlay.NOTCHED_10);
        boolean bossbarAutoTrack = yaml.getBoolean("bossbar.auto-track-on-progress", true);
        int bossbarAutoHide = clamp(yaml.getInt("bossbar.auto-hide-seconds", 25), 0, 3600);
        long bossbarThrottle = Math.max(0L, yaml.getLong("bossbar.update-throttle-ms", 200L));

        boolean actionbarEnabled = yaml.getBoolean("feedback.actionbar-enabled", true);
        long actionbarThrottle = Math.max(0L, yaml.getLong("feedback.actionbar-throttle-ms", 350L));
        boolean titleQuest = yaml.getBoolean("feedback.title-on-quest-complete", true);
        boolean titleStage = yaml.getBoolean("feedback.title-on-stage-complete", true);
        boolean particles = yaml.getBoolean("feedback.particles-on-complete", true);
        boolean broadcastStage = yaml.getBoolean("feedback.broadcast-stage-complete", true);

        Map<String, SoundPlayer.ParsedSound> sounds = new LinkedHashMap<>();
        ConfigurationSection soundSec = yaml.getConfigurationSection("feedback.sounds");
        if (soundSec != null) {
            for (String key : soundSec.getKeys(false)) {
                SoundPlayer.ParsedSound parsed = SoundPlayer.parse(soundSec.getString(key));
                if (parsed != null) {
                    sounds.put(key, parsed);
                }
            }
        }

        boolean autoDeliver = yaml.getBoolean("rewards.auto-deliver-on-complete", true);
        boolean notifyPending = yaml.getBoolean("rewards.notify-pending-on-join", true);
        int maxClaimBatch = clamp(yaml.getInt("rewards.max-claim-batch", 54), 1, 256);

        boolean trackPlaced = yaml.getBoolean("anti-abuse.track-placed-blocks", true);
        int portalCd = clamp(yaml.getInt("anti-abuse.portal-cooldown-seconds", 300), 0, 86400);
        int milkCd = clamp(yaml.getInt("anti-abuse.milk-entity-cooldown-seconds", 300), 0, 86400);
        double maxStep = Math.max(1.0, yaml.getDouble("anti-abuse.max-move-step-blocks", 16.0));
        double flushDist = Math.max(1.0, yaml.getDouble("anti-abuse.move-flush-distance", 10.0));
        boolean uniquePos = yaml.getBoolean("anti-abuse.unique-positions", true);
        boolean persistAbuse = yaml.getBoolean("anti-abuse.persist-in-storage", true);
        long guiCooldown = Math.max(0L, yaml.getLong("anti-abuse.gui-click-cooldown-ms", 150L));

        int stagesRows = clamp(yaml.getInt("gui.stages-rows", 6), 3, 6);
        Material filler = Material.matchMaterial(nonBlank(yaml.getString("gui.filler-material"), "GRAY_STAINED_GLASS_PANE"));
        if (filler == null || (Bukkit.getServer() != null && !filler.isItem())) {
            filler = Material.GRAY_STAINED_GLASS_PANE;
        }
        List<Integer> stageSlots = yaml.getIntegerList("gui.stage-slots");
        if (stageSlots.isEmpty()) {
            stageSlots = List.of(10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25);
        }
        List<Integer> questSlots = yaml.getIntegerList("gui.quest-slots");
        if (questSlots.isEmpty()) {
            questSlots = List.of(10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25,
                    28, 29, 30, 31, 32, 33, 34, 37, 38, 39, 40, 41, 42, 43);
        }
        int lbRefresh = clamp(yaml.getInt("gui.leaderboard-refresh-seconds", 120), 15, 3600);

        boolean updatesEnabled = yaml.getBoolean("updates.enabled", true);
        String updatesRepo = nonBlank(yaml.getString("updates.github-repo"), "JavaRoot1337/JQuests");
        boolean updatesStartup = yaml.getBoolean("updates.check-on-startup", true);
        int updatesInterval = clamp(yaml.getInt("updates.check-interval-minutes", 360), 15, 10080);
        boolean updatesNotify = yaml.getBoolean("updates.notify-admins-on-join", true);
        boolean updatesPre = yaml.getBoolean("updates.include-prereleases", false);
        boolean updatesDownload = yaml.getBoolean("updates.allow-command-download", true);

        return new MainConfig(
                season, storageType, sqliteFile, mysqlHost, mysqlPort, mysqlDatabase, mysqlUsername,
                mysqlPassword, mysqlParams, mysqlPoolSize, mysqlMaxLifetime, autosaveSeconds,
                requireActive, strictQuests, strictStages, countLocked, allowedWorlds, disabledWorlds,
                ignoreCreative, respectCancelled, bossbarEnabled, bossbarColor, bossbarOverlay,
                bossbarAutoTrack, bossbarAutoHide, bossbarThrottle, actionbarEnabled,
                actionbarThrottle, titleQuest, titleStage, particles, broadcastStage,
                Collections.unmodifiableMap(sounds), autoDeliver, notifyPending, maxClaimBatch,
                trackPlaced, portalCd, milkCd, maxStep, flushDist, uniquePos, persistAbuse,
                guiCooldown, stagesRows, filler, List.copyOf(stageSlots), List.copyOf(questSlots),
                lbRefresh, updatesEnabled, updatesRepo, updatesStartup, updatesInterval,
                updatesNotify, updatesPre, updatesDownload
        );
    }

    public boolean isWorldAllowed(String worldName) {
        if (worldName == null) {
            return false;
        }
        String lower = worldName.toLowerCase(Locale.ROOT);
        if (disabledWorlds.contains(lower)) {
            return false;
        }
        return allowedWorlds.isEmpty() || allowedWorlds.contains(lower);
    }

    public SoundPlayer.ParsedSound sound(String key) {
        return sounds.get(key);
    }

    public String season() { return season; }
    public String storageType() { return storageType; }
    public String sqliteFile() { return sqliteFile; }
    public String mysqlHost() { return mysqlHost; }
    public int mysqlPort() { return mysqlPort; }
    public String mysqlDatabase() { return mysqlDatabase; }
    public String mysqlUsername() { return mysqlUsername; }
    public String mysqlPassword() { return mysqlPassword; }
    public String mysqlParams() { return mysqlParams; }
    public int mysqlPoolSize() { return mysqlPoolSize; }
    public long mysqlMaxLifetimeMs() { return mysqlMaxLifetimeMs; }
    public int autosaveSeconds() { return autosaveSeconds; }
    public boolean requireActiveQuest() { return requireActiveQuest; }
    public boolean strictSequentialQuests() { return strictSequentialQuests; }
    public boolean strictSequentialStages() { return strictSequentialStages; }
    public boolean countLockedQuests() { return countLockedQuests; }
    public boolean ignoreCreative() { return ignoreCreative; }
    public boolean respectCancelledEvents() { return respectCancelledEvents; }
    public boolean bossbarEnabled() { return bossbarEnabled; }
    public BossBar.Color bossbarColor() { return bossbarColor; }
    public BossBar.Overlay bossbarOverlay() { return bossbarOverlay; }
    public boolean bossbarAutoTrack() { return bossbarAutoTrack; }
    public int bossbarAutoHideSeconds() { return bossbarAutoHideSeconds; }
    public long bossbarThrottleMs() { return bossbarThrottleMs; }
    public boolean actionbarEnabled() { return actionbarEnabled; }
    public long actionbarThrottleMs() { return actionbarThrottleMs; }
    public boolean titleOnQuestComplete() { return titleOnQuestComplete; }
    public boolean titleOnStageComplete() { return titleOnStageComplete; }
    public boolean particlesOnComplete() { return particlesOnComplete; }
    public boolean broadcastStageComplete() { return broadcastStageComplete; }
    public boolean autoDeliverRewards() { return autoDeliverRewards; }
    public boolean notifyPendingOnJoin() { return notifyPendingOnJoin; }
    public int maxClaimBatch() { return maxClaimBatch; }
    public boolean trackPlacedBlocks() { return trackPlacedBlocks; }
    public int portalCooldownSeconds() { return portalCooldownSeconds; }
    public int milkCooldownSeconds() { return milkCooldownSeconds; }
    public double maxMoveStepBlocks() { return maxMoveStepBlocks; }
    public double moveFlushDistance() { return moveFlushDistance; }
    public boolean uniquePositions() { return uniquePositions; }
    public boolean persistAbuseInStorage() { return persistAbuseInStorage; }
    public long guiClickCooldownMs() { return guiClickCooldownMs; }
    public int stagesRows() { return stagesRows; }
    public Material fillerMaterial() { return fillerMaterial; }
    public List<Integer> stageSlots() { return stageSlots; }
    public List<Integer> questSlots() { return questSlots; }
    public int leaderboardRefreshSeconds() { return leaderboardRefreshSeconds; }
    public boolean updatesEnabled() { return updatesEnabled; }
    public String updatesGithubRepo() { return updatesGithubRepo; }
    public boolean updatesCheckOnStartup() { return updatesCheckOnStartup; }
    public int updatesCheckIntervalMinutes() { return updatesCheckIntervalMinutes; }
    public boolean updatesNotifyAdminsOnJoin() { return updatesNotifyAdminsOnJoin; }
    public boolean updatesIncludePrereleases() { return updatesIncludePrereleases; }
    public boolean updatesAllowCommandDownload() { return updatesAllowCommandDownload; }

    private static String nonBlank(String raw, String fallback) {
        return (raw == null || raw.isBlank()) ? fallback : raw.trim();
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static Set<String> toLowerSet(List<String> list) {
        if (list == null || list.isEmpty()) {
            return Collections.emptySet();
        }
        Set<String> out = new LinkedHashSet<>();
        for (String item : list) {
            if (item != null && !item.isBlank()) {
                out.add(item.trim().toLowerCase(Locale.ROOT));
            }
        }
        return Collections.unmodifiableSet(out);
    }

    private static BossBar.Color parseColor(String raw, BossBar.Color fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        try {
            return BossBar.Color.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return fallback;
        }
    }

    private static BossBar.Overlay parseOverlay(String raw, BossBar.Overlay fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        String norm = raw.trim().toUpperCase(Locale.ROOT);
        if (norm.equals("SOLID")) {
            return BossBar.Overlay.PROGRESS;
        }
        try {
            return BossBar.Overlay.valueOf(norm);
        } catch (IllegalArgumentException ignored) {
            return fallback;
        }
    }
}
