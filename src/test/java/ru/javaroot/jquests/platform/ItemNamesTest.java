package ru.javaroot.jquests.platform;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import ru.javaroot.jquests.config.MessageBundle;
import ru.javaroot.jquests.config.TestStageFactory;
import ru.javaroot.jquests.model.Quest;
import ru.javaroot.jquests.model.QuestType;
import ru.javaroot.jquests.model.Stage;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class ItemNamesTest {

    @Test
    void messageBundleContainsCyrillicNamesForAllQuestTypes() {
        InputStream stream = getClass().getClassLoader().getResourceAsStream("message.yml");
        assertNotNull(stream);
        MessageBundle messages = new MessageBundle(
                YamlConfiguration.loadConfiguration(new InputStreamReader(stream, StandardCharsets.UTF_8))
        );
        for (QuestType type : QuestType.values()) {
            String label = ItemNames.questType(type, messages);
            assertTrue(label.chars().anyMatch(c -> c >= 0x0400 && c <= 0x04FF),
                    "Missing Cyrillic label in message.yml for types." + type.name() + ": " + label);
        }
    }

    @Test
    void testStageContainsAllMechanicsWithTargetOneAndNoRewards() {
        Stage stage = TestStageFactory.create();
        assertEquals(QuestType.values().length, stage.quests().size());
        assertTrue(stage.bonusRewards().isEmpty());
        for (Quest quest : stage.quests()) {
            assertEquals(1L, quest.target());
            assertTrue(quest.rewards().isEmpty());
            assertTrue(quest.filter().anyMatch());
        }
    }
}
