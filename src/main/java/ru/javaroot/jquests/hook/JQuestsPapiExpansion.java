package ru.javaroot.jquests.hook;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;
import ru.javaroot.jquests.config.MainConfig;
import ru.javaroot.jquests.model.LeaderboardEntry;
import ru.javaroot.jquests.model.PlayerProfile;
import ru.javaroot.jquests.model.Quest;
import ru.javaroot.jquests.model.QuestPack;
import ru.javaroot.jquests.model.Stage;
import ru.javaroot.jquests.service.LeaderboardService;
import ru.javaroot.jquests.service.ProfileService;
import ru.javaroot.jquests.service.ProgressionRules;
import ru.javaroot.jquests.service.RewardService;

import java.util.Locale;
import java.util.function.Supplier;

public final class JQuestsPapiExpansion extends PlaceholderExpansion {

    private final String version;
    private final ProfileService profiles;
    private final RewardService rewards;
    private final LeaderboardService leaderboard;
    private final Supplier<MainConfig> configSupplier;
    private final Supplier<QuestPack> packSupplier;

    public JQuestsPapiExpansion(String version, ProfileService profiles, RewardService rewards,
                                LeaderboardService leaderboard, Supplier<MainConfig> configSupplier,
                                Supplier<QuestPack> packSupplier) {
        this.version = version;
        this.profiles = profiles;
        this.rewards = rewards;
        this.leaderboard = leaderboard;
        this.configSupplier = configSupplier;
        this.packSupplier = packSupplier;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "jquests";
    }

    @Override
    public @NotNull String getAuthor() {
        return "JavaRoot";
    }

    @Override
    public @NotNull String getVersion() {
        return version;
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer offlinePlayer, @NotNull String params) {
        MainConfig config = configSupplier.get();
        QuestPack pack = packSupplier.get();
        if (params.equalsIgnoreCase("season")) {
            return config.season();
        }
        if (params.equalsIgnoreCase("total")) {
            return String.valueOf(pack.totalQuests());
        }
        if (params.startsWith("top_name_")) {
            int pos = parseInt(params.substring("top_name_".length()));
            LeaderboardEntry entry = leaderboard.at(pos);
            return entry == null ? "-" : entry.name();
        }
        if (params.startsWith("top_value_")) {
            int pos = parseInt(params.substring("top_value_".length()));
            LeaderboardEntry entry = leaderboard.at(pos);
            return entry == null ? "0" : String.valueOf(entry.completedCount());
        }
        if (offlinePlayer == null) {
            return params.equalsIgnoreCase("tracked_title") ? "-" : "0";
        }
        PlayerProfile profile = profiles.getLoaded(offlinePlayer.getUniqueId());
        if (profile == null) {
            return params.equalsIgnoreCase("tracked_title") ? "-" : "0";
        }
        if (params.equalsIgnoreCase("completed")) {
            return String.valueOf(profile.completedCount());
        }
        if (params.equalsIgnoreCase("percent")) {
            int total = Math.max(1, pack.totalQuests());
            return String.format(Locale.ROOT, "%.1f", (double) profile.completedCount() * 100.0 / total);
        }
        if (params.equalsIgnoreCase("stage_current")) {
            return String.valueOf(ProgressionRules.currentStageNumber(profile, pack, config));
        }
        if (params.startsWith("stage_completed_")) {
            int stageNum = parseInt(params.substring("stage_completed_".length()));
            Stage stage = pack.stage(stageNum);
            return stage == null ? "0" : String.valueOf(profile.completedInStage(stage));
        }
        if (params.equalsIgnoreCase("pending_rewards")) {
            return String.valueOf(rewards.cachedPendingCount(offlinePlayer.getUniqueId()));
        }
        if (params.startsWith("tracked_")) {
            String pinnedId = profile.pinnedQuestId();
            Quest quest = pinnedId == null ? ProgressionRules.findFirstAvailableQuest(profile, pack, config) : pack.quest(pinnedId);
            if (quest == null) {
                return params.equalsIgnoreCase("tracked_title") ? "-" : "0";
            }
            if (params.equalsIgnoreCase("tracked_title")) {
                return quest.title();
            }
            if (params.equalsIgnoreCase("tracked_progress")) {
                return String.valueOf(profile.getProgress(quest.id()));
            }
            if (params.equalsIgnoreCase("tracked_target")) {
                return String.valueOf(quest.target());
            }
        }
        return null;
    }

    private static int parseInt(String raw) {
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException ignored) {
            return -1;
        }
    }
}
