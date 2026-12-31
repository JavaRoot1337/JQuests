package ru.javaroot.jquests.config;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class ConfigMigratorTest {

    @Test
    void addsMissingKeysAndPreservesUserValues(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("message.yml");
        Files.writeString(file, """
                general:
                  no-permission: "&cСвой текст"
                """, StandardCharsets.UTF_8);

        String defaults = """
                general:
                  no-permission: "&cДефолт"
                  players-only: "&cТолько игроки"
                types:
                  EAT: "Еда"
                """;
        ByteArrayInputStream stream = new ByteArrayInputStream(defaults.getBytes(StandardCharsets.UTF_8));
        int added = ConfigMigrator.migrate(file, stream, Logger.getLogger("ConfigMigratorTest"), "message.yml");

        assertEquals(2, added);
        YamlConfiguration updated = YamlConfiguration.loadConfiguration(file.toFile());
        assertEquals("&cСвой текст", updated.getString("general.no-permission"));
        assertEquals("&cТолько игроки", updated.getString("general.players-only"));
        assertEquals("Еда", updated.getString("types.EAT"));

        int secondPass = ConfigMigrator.migrate(
                file,
                new ByteArrayInputStream(defaults.getBytes(StandardCharsets.UTF_8)),
                Logger.getLogger("ConfigMigratorTest"),
                "message.yml"
        );
        assertEquals(0, secondPass);
    }
}
