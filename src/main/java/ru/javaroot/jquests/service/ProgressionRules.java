package ru.javaroot.jquests.service;

import ru.javaroot.jquests.config.MainConfig;
import ru.javaroot.jquests.model.PlayerProfile;
import ru.javaroot.jquests.model.Quest;
import ru.javaroot.jquests.model.QuestPack;
import ru.javaroot.jquests.model.Stage;

public final class ProgressionRules {

    private ProgressionRules() {
    }

    public static int requiredToUnlockNext(Stage stage, MainConfig config) {
        int total = stage.quests().size();
        if (config.strictSequentialStages()) {
            return total;
        }
        return Math.min(total, Math.max(1, stage.unlockRequired()));
    }

    public static boolean isStageUnlocked(Stage stage, PlayerProfile profile, QuestPack pack, MainConfig config) {
        if (stage.number() <= 1) {
            return true;
        }
        Stage previous = pack.stage(stage.number() - 1);
        if (previous == null) {
            return true;
        }
        int required = requiredToUnlockNext(previous, config);
        return profile.completedInStage(previous) >= required;
    }

    public static boolean isQuestUnlocked(Quest quest, Stage stage, PlayerProfile profile, QuestPack pack, MainConfig config) {
        if (!isStageUnlocked(stage, profile, pack, config)) {
            return false;
        }
        if (!config.strictSequentialQuests()) {
            return true;
        }
        if (quest.order() <= 1) {
            return true;
        }
        for (Quest candidate : stage.quests()) {
            if (candidate.order() < quest.order() && !profile.isCompleted(candidate.id())) {
                return false;
            }
        }
        return true;
    }

    public static boolean isStageComplete(Stage stage, PlayerProfile profile) {
        return !stage.quests().isEmpty() && profile.completedInStage(stage) >= stage.quests().size();
    }

    public static Quest findFirstAvailableQuest(PlayerProfile profile, QuestPack pack, MainConfig config) {
        for (Stage stage : pack.stages()) {
            if (!isStageUnlocked(stage, profile, pack, config)) {
                continue;
            }
            for (Quest quest : stage.quests()) {
                if (profile.isCompleted(quest.id())) {
                    continue;
                }
                if (isQuestUnlocked(quest, stage, profile, pack, config)) {
                    return quest;
                }
            }
        }
        return null;
    }

    public static int currentStageNumber(PlayerProfile profile, QuestPack pack, MainConfig config) {
        int last = 1;
        for (Stage stage : pack.stages()) {
            if (isStageUnlocked(stage, profile, pack, config)) {
                last = stage.number();
            } else {
                break;
            }
        }
        return last;
    }
}
