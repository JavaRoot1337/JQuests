package ru.javaroot.jquests.config;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import ru.javaroot.jquests.platform.TextFormatter;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class MessageBundleTest {

    @Test
    void bundledMessagesHaveNoPrefixNoMiniMessageAndNoEmDash() {
        InputStream stream = getClass().getClassLoader().getResourceAsStream("message.yml");
        assertNotNull(stream);
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new InputStreamReader(stream, StandardCharsets.UTF_8));
        assertFalse(yaml.contains("prefix"));
        for (String key : yaml.getKeys(true)) {
            if (yaml.isString(key)) {
                String value = yaml.getString(key, "");
                assertFalse(value.contains("%prefix%"), "Found %prefix% in " + key);
                assertFalse(value.contains("—"), "Found em-dash in " + key);
                assertFalse(value.contains("<white>") || value.contains("<gray>") || value.contains("<#"),
                        "Found MiniMessage tag in " + key + ": " + value);
            }
        }
        MessageBundle bundle = new MessageBundle(yaml);
        assertEquals("&#E6B4501-01 &fTest &8| &#6DD17A5&7/&f10 &8(50%)",
                bundle.formatted("bossbar.title", Map.of(
                        "stage", "1", "order", "01", "title", "Test",
                        "progress", "5", "target", "10", "percent", "50"
                )));
        assertFalse(TextFormatter.stripColors("&#E6B450Привет").contains("#"));
    }
}
