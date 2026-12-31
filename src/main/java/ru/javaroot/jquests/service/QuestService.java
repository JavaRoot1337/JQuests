package ru.javaroot.jquests.service;

import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import ru.javaroot.jquests.config.MainConfig;
import ru.javaroot.jquests.config.MessageBundle;
import ru.javaroot.jquests.model.PlayerProfile;
import ru.javaroot.jquests.model.Quest;
import ru.javaroot.jquests.model.QuestPack;
import ru.javaroot.jquests.model.QuestType;
import ru.javaroot.jquests.model.Stage;
import ru.javaroot.jquests.platform.ItemNames;
import ru.javaroot.jquests.platform.SoundPlayer;
import ru.javaroot.jquests.platform.TaskRunner;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiPredicate;
import java.util.function.Supplier;

public final class QuestService {

    private final ProfileService profiles;
    private final RewardService rewards;
    private final BossBarService bossBars;
    private final TestModeService testMode;
    private final TaskRunner tasks;
    private final Supplier<MainConfig> configSupplier;
    private final Supplier<MessageBundle> messagesSupplier;
    private final Supplier<QuestPack> packSupplier;
    private final ConcurrentHashMap<UUID, Long> actionbarTimes = new ConcurrentHashMap<>();

    public QuestService(ProfileService profiles, RewardService rewards, BossBarService bossBars,
                        TestModeService testMode, TaskRunner tasks, Supplier<MainConfig> configSupplier,
                        Supplier<MessageBundle> messagesSupplier, Supplier<QuestPack> packSupplier) {
        this.profiles = profiles;
        this.rewards = rewards;
        this.bossBars = bossBars;
        this.testMode = testMode;
        this.tasks = tasks;
        this.configSupplier = configSupplier;
        this.messagesSupplier = messagesSupplier;
        this.packSupplier = packSupplier;
    }

    public boolean canTrackPlayer(Player player) {
        if (player == null || !player.isOnline()) {
            return false;
        }
        MainConfig config = configSupplier.get();
        if (config.ignoreCreative()) {
            GameMode mode = player.getGameMode();
            if (mode == GameMode.CREATIVE || mode == GameMode.SPECTATOR) {
                return false;
            }
        }
        return config.isWorldAllowed(player.getWorld().getName());
    }

    public boolean hasActiveType(Player player, QuestType type) {
        if (player == null || !player.isOnline()) {
            return false;
        }
        if (testMode != null) {
            Quest testQuest = testMode.questOfType(type);
            if (testQuest != null && testMode.isActiveQuest(player.getUniqueId(), testQuest.id())) {
                return true;
            }
        }
        MainConfig config = configSupplier.get();
        if (!config.requireActiveQuest()) {
            return true;
        }
        PlayerProfile profile = profiles.getLoaded(player.getUniqueId());
        if (profile == null || profile.pinnedQuestId() == null) {
            return false;
        }
        Quest pinned = packSupplier.get().quest(profile.pinnedQuestId());
        return pinned != null && pinned.type() == type;
    }

    public void handleAction(Player player, QuestType type, long delta, BiPredicate<Quest, PlayerProfile> matcher) {
        if (delta <= 0L || !canTrackPlayer(player)) {
            return;
        }
        PlayerProfile profile = profiles.getLoaded(player.getUniqueId());
        if (profile == null) {
            return;
        }
        if (testMode != null && testMode.isActive(player.getUniqueId())) {
            Quest testQuest = testMode.questOfType(type);
            if (testQuest != null && testMode.isActiveQuest(player.getUniqueId(), testQuest.id())
                    && !testMode.isCompleted(player.getUniqueId(), testQuest.id())) {
                if (testMode.markCompleted(player.getUniqueId(), testQuest.id())) {
                    MessageBundle messages = messagesSupplier.get();
                    player.sendMessage(messages.component("gui.test.completed-chat", Map.of(
                            "type", ItemNames.questType(type, messages),
                            "id", testQuest.id()
                    )));
                    if (profile.soundsEnabled()) {
                        SoundPlayer.play(player, configSupplier.get().sound("quest-complete"));
                    }
                    bossBars.hide(player);
                }
            }
        }
        MainConfig config = configSupplier.get();
        QuestPack pack = packSupplier.get();
        List<Quest> candidates = pack.questsOfType(type);
        if (candidates.isEmpty()) {
            return;
        }
        String activeId = profile.pinnedQuestId();
        if (config.requireActiveQuest() && (activeId == null || activeId.isBlank())) {
            return;
        }
        for (Quest quest : candidates) {
            if (config.requireActiveQuest() && !quest.id().equals(activeId)) {
                continue;
            }
            if (profile.isCompleted(quest.id())) {
                continue;
            }
            Stage stage = pack.stage(quest.stageNumber());
            if (stage == null) {
                continue;
            }
            if (!config.countLockedQuests() && !ProgressionRules.isQuestUnlocked(quest, stage, profile, pack, config)) {
                continue;
            }
            if (matcher != null && !matcher.test(quest, profile)) {
                continue;
            }
            addProgress(player, profile, stage, quest, delta);
        }
    }

    public boolean addProgress(Player player, PlayerProfile profile, Stage stage, Quest quest, long delta) {
        if (delta <= 0L || profile.isCompleted(quest.id())) {
            return false;
        }
        long current = profile.getProgress(quest.id());
        long next = Math.min(quest.target(), current + delta);
        long actualDelta = next - current;
        if (actualDelta <= 0L) {
            return false;
        }
        MainConfig config = configSupplier.get();
        MessageBundle messages = messagesSupplier.get();
        if (next >= quest.target()) {
            completeQuest(player, profile, stage, quest);
            return true;
        }
        profile.setProgress(quest.id(), next);
        if (player != null && player.isOnline()) {
            boolean shouldShowBar = quest.id().equals(profile.pinnedQuestId())
                    || (config.bossbarAutoTrack() && profile.autoTrackEnabled());
            if (shouldShowBar) {
                bossBars.showOrUpdate(player, profile, quest, next, false);
            }
            if (config.actionbarEnabled() && profile.actionbarEnabled()) {
                long now = System.currentTimeMillis();
                Long prev = actionbarTimes.get(player.getUniqueId());
                if (prev == null || (now - prev) >= config.actionbarThrottleMs()) {
                    actionbarTimes.put(player.getUniqueId(), now);
                    player.sendActionBar(messages.component("progress.actionbar", Map.of(
                            "title", quest.title(),
                            "progress", String.valueOf(next),
                            "target", String.valueOf(quest.target()),
                            "delta", String.valueOf(actualDelta)
                    )));
                }
            }
            if (profile.soundsEnabled()) {
                SoundPlayer.play(player, config.sound("quest-progress"));
            }
        }
        return false;
    }

    public void completeQuest(Player player, PlayerProfile profile, Stage stage, Quest quest) {
        QuestPack pack = packSupplier.get();
        MainConfig config = configSupplier.get();
        MessageBundle messages = messagesSupplier.get();

        boolean wasNextStageUnlocked = false;
        Stage nextStage = pack.stage(stage.number() + 1);
        if (nextStage != null) {
            wasNextStageUnlocked = ProgressionRules.isStageUnlocked(nextStage, profile, pack, config);
        }

        if (!profile.markCompleted(quest.id(), quest.target(), System.currentTimeMillis())) {
            return;
        }

        Map<String, String> ph = Map.of(
                "player", profile.name() == null ? "" : profile.name(),
                "id", quest.id(),
                "title", quest.title(),
                "stage", String.valueOf(stage.number()),
                "order", String.format("%02d", quest.order())
        );

        rewards.grantOnce(profile, quest.id(), quest.rewards(), quest.actions(), ph);

        if (player != null && player.isOnline()) {
            player.sendMessage(messages.component("progress.quest-complete", ph));
            if (config.titleOnQuestComplete()) {
                player.showTitle(Title.title(
                        messages.component("progress.quest-complete-title", ph),
                        messages.component("progress.quest-complete-subtitle", ph),
                        Title.Times.times(Duration.ofMillis(250), Duration.ofMillis(1800), Duration.ofMillis(400))
                ));
            }
            if (profile.soundsEnabled()) {
                SoundPlayer.play(player, config.sound("quest-complete"));
            }
            if (config.particlesOnComplete()) {
                player.spawnParticle(Particle.HAPPY_VILLAGER, player.getLocation().add(0, 1.2, 0), 18, 0.5, 0.5, 0.5, 0.05);
            }
            if (quest.id().equals(profile.pinnedQuestId())) {
                profile.setPinnedQuestId(null);
            }
            if (!config.requireActiveQuest() && config.bossbarAutoTrack() && profile.autoTrackEnabled()) {
                Quest nextQuest = ProgressionRules.findFirstAvailableQuest(profile, pack, config);
                if (nextQuest != null) {
                    bossBars.showOrUpdate(player, profile, nextQuest, profile.getProgress(nextQuest.id()), true);
                } else {
                    bossBars.hide(player);
                }
            } else {
                bossBars.hide(player);
            }
        }

        if (nextStage != null && !wasNextStageUnlocked && ProgressionRules.isStageUnlocked(nextStage, profile, pack, config)) {
            if (player != null && player.isOnline()) {
                Map<String, String> stagePh = Map.of(
                        "stage", String.valueOf(nextStage.number()),
                        "title", nextStage.title()
                );
                player.sendMessage(messages.component("progress.stage-unlock", stagePh));
                if (profile.soundsEnabled()) {
                    SoundPlayer.play(player, config.sound("stage-unlock"));
                }
            }
        }

        if (ProgressionRules.isStageComplete(stage, profile)) {
            String bonusId = stage.bonusRewardId();
            Map<String, String> stagePh = Map.of(
                    "player", profile.name() == null ? "" : profile.name(),
                    "stage", String.valueOf(stage.number()),
                    "title", stage.title()
            );
            rewards.grantOnce(profile, bonusId, stage.bonusRewards(), stage.bonusActions(), stagePh);
            if (player != null && player.isOnline()) {
                player.sendMessage(messages.component("progress.stage-complete", stagePh));
                if (config.titleOnStageComplete()) {
                    player.showTitle(Title.title(
                            messages.component("progress.stage-complete-title", stagePh),
                            messages.component("progress.stage-complete-subtitle", stagePh),
                            Title.Times.times(Duration.ofMillis(300), Duration.ofMillis(2600), Duration.ofMillis(500))
                    ));
                }
                if (profile.soundsEnabled()) {
                    SoundPlayer.play(player, config.sound("stage-complete"));
                }
            }
            if (config.broadcastStageComplete()) {
                var broadcast = messages.component("progress.stage-complete-broadcast", stagePh);
                for (Player online : Bukkit.getOnlinePlayers()) {
                    tasks.runAtEntity(online, () -> online.sendMessage(broadcast));
                }
            }
        }
    }

    public void evict(UUID uuid) {
        actionbarTimes.remove(uuid);
    }
}
