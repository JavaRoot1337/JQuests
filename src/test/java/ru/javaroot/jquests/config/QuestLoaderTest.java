package ru.javaroot.jquests.config;

import org.bukkit.Material;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.javaroot.jquests.model.Quest;
import ru.javaroot.jquests.model.QuestPack;
import ru.javaroot.jquests.model.RewardEntry;
import ru.javaroot.jquests.model.Stage;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class QuestLoaderTest {

    @Test
    void loadsAllFourteenStarterStagesWithoutWarnings(@TempDir Path dir) throws IOException {
        Path questsDir = dir.resolve("quests");
        Files.createDirectories(questsDir);
        for (int i = 1; i <= 14; i++) {
            String rel = "quests/quests_" + i + ".yml";
            try (InputStream in = getClass().getClassLoader().getResourceAsStream(rel)) {
                assertNotNull(in, "Missing resource " + rel);
                Files.copy(in, questsDir.resolve("quests_" + i + ".yml"));
            }
        }
        Logger logger = Logger.getLogger("QuestLoaderTest");
        logger.setUseParentHandlers(false);
        List<String> warnings = new ArrayList<>();
        logger.addHandler(new Handler() {
            @Override
            public void publish(LogRecord record) {
                warnings.add(record.getMessage());
            }

            @Override
            public void flush() {
            }

            @Override
            public void close() {
            }
        });

        QuestPack pack = new QuestLoader(logger).loadDirectory(questsDir);
        assertTrue(warnings.isEmpty(), "Unexpected loader warnings: " + warnings);
        assertEquals(14, pack.totalStages());
        assertEquals(700, pack.totalQuests());

        int rewardRows = 0;
        boolean foundElytraBonus = false;
        boolean foundMendingBonus = false;
        boolean foundFireworkMeta = false;
        for (Stage stage : pack.stages()) {
            assertEquals(50, stage.quests().size());
            assertFalse(stage.bonusRewards().isEmpty());
            rewardRows += stage.bonusRewards().size();
            for (RewardEntry b : stage.bonusRewards()) {
                if (b.material() == Material.ELYTRA) {
                    foundElytraBonus = true;
                }
                if (b.material() == Material.ENCHANTED_BOOK && b.meta().storedEnchants().containsKey("MENDING")) {
                    foundMendingBonus = true;
                }
            }
            for (Quest quest : stage.quests()) {
                assertFalse(quest.rewards().isEmpty());
                rewardRows += quest.rewards().size();
                for (RewardEntry r : quest.rewards()) {
                    if (r.material() == Material.FIREWORK_ROCKET && r.meta().fireworkPower() == 1 && r.meta().noExplosion()) {
                        foundFireworkMeta = true;
                    }
                }
            }
        }
        assertEquals(3081, rewardRows);
        assertTrue(foundElytraBonus);
        assertTrue(foundMendingBonus);
        assertTrue(foundFireworkMeta);
    }
}
