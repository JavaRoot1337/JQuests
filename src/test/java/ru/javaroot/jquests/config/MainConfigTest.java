package ru.javaroot.jquests.config;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class MainConfigTest {

    @Test
    void loadsBundledDefaultConfig() {
        InputStream stream = getClass().getClassLoader().getResourceAsStream("config.yml");
        assertNotNull(stream);
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new InputStreamReader(stream, StandardCharsets.UTF_8));
        MainConfig config = MainConfig.fromYaml(yaml);
        assertEquals("s1", config.season());
        assertEquals("sqlite", config.storageType());
        assertTrue(config.strictSequentialQuests());
        assertTrue(config.strictSequentialStages());
        assertTrue(config.bossbarEnabled());
        assertTrue(config.isWorldAllowed("world"));
        assertFalse(config.stageSlots().isEmpty());
        assertFalse(config.questSlots().isEmpty());
    }

    @Test
    void clampsInvalidValuesToSafeBounds() {
        String raw = """
                season: "   "
                storage:
                  type: "unknown_db"
                  mysql:
                    port: 99999
                    pool-size: 0
                autosave-seconds: -5
                bossbar:
                  color: "INVALID"
                  overlay: "INVALID"
                  auto-hide-seconds: -10
                gui:
                  stages-rows: 99
                  filler-material: "NOT_A_BLOCK"
                """;
        MainConfig config = MainConfig.fromYaml(YamlConfiguration.loadConfiguration(new StringReader(raw)));
        assertEquals("s1", config.season());
        assertEquals("sqlite", config.storageType());
        assertEquals(65535, config.mysqlPort());
        assertEquals(1, config.mysqlPoolSize());
        assertEquals(10, config.autosaveSeconds());
        assertEquals(0, config.bossbarAutoHideSeconds());
        assertEquals(6, config.stagesRows());
        assertNotNull(config.fillerMaterial());
    }
}
