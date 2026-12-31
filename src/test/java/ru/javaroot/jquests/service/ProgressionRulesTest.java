package ru.javaroot.jquests.service;

import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import ru.javaroot.jquests.config.MainConfig;
import ru.javaroot.jquests.model.PlayerProfile;
import ru.javaroot.jquests.model.Quest;
import ru.javaroot.jquests.model.QuestFilter;
import ru.javaroot.jquests.model.QuestPack;
import ru.javaroot.jquests.model.QuestType;
import ru.javaroot.jquests.model.Stage;

import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ProgressionRulesTest {

    private static QuestPack samplePack() {
        List<Stage> stages = new ArrayList<>();
        for (int s = 1; s <= 2; s++) {
            List<Quest> quests = new ArrayList<>();
            for (int q = 1; q <= 5; q++) {
                String id = String.format("%02d-%02d", s, q);
                quests.add(new Quest(id, s, q, id, List.of(), Material.PAPER, QuestType.EAT, 1,
                        QuestFilter.EMPTY, List.of(), List.of()));
            }
            stages.add(new Stage(s, "S" + s, List.of(), Material.CHEST, 3, quests, List.of(), List.of()));
        }
        return new QuestPack(stages);
    }

    @Test
    void strictModeRequiresPreviousQuestAndFullStage() {
        MainConfig strict = MainConfig.fromYaml(YamlConfiguration.loadConfiguration(new StringReader(
                "progression:\n  strict-sequential-quests: true\n  strict-sequential-stages: true\n"
        )));
        QuestPack pack = samplePack();
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID(), "Alex", "s1");

        assertTrue(ProgressionRules.isQuestUnlocked(pack.quest("01-01"), pack.stage(1), profile, pack, strict));
        assertFalse(ProgressionRules.isQuestUnlocked(pack.quest("01-02"), pack.stage(1), profile, pack, strict));
        assertFalse(ProgressionRules.isStageUnlocked(pack.stage(2), profile, pack, strict));

        profile.markCompleted("01-01", 1, 1L);
        assertTrue(ProgressionRules.isQuestUnlocked(pack.quest("01-02"), pack.stage(1), profile, pack, strict));

        profile.markCompleted("01-02", 1, 2L);
        profile.markCompleted("01-03", 1, 3L);
        assertFalse(ProgressionRules.isStageUnlocked(pack.stage(2), profile, pack, strict));

        profile.markCompleted("01-04", 1, 4L);
        profile.markCompleted("01-05", 1, 5L);
        assertTrue(ProgressionRules.isStageUnlocked(pack.stage(2), profile, pack, strict));
    }

    @Test
    void thresholdModeAllowsParallelQuestsAndEarlyStageUnlock() {
        MainConfig flex = MainConfig.fromYaml(YamlConfiguration.loadConfiguration(new StringReader(
                "progression:\n  strict-sequential-quests: false\n  strict-sequential-stages: false\n"
        )));
        QuestPack pack = samplePack();
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID(), "Alex", "s1");

        assertTrue(ProgressionRules.isQuestUnlocked(pack.quest("01-05"), pack.stage(1), profile, pack, flex));
        profile.markCompleted("01-01", 1, 1L);
        profile.markCompleted("01-02", 1, 2L);
        assertFalse(ProgressionRules.isStageUnlocked(pack.stage(2), profile, pack, flex));
        profile.markCompleted("01-03", 1, 3L);
        assertTrue(ProgressionRules.isStageUnlocked(pack.stage(2), profile, pack, flex));
        assertEquals(2, ProgressionRules.currentStageNumber(profile, pack, flex));
    }
}
