package ru.javaroot.jquests.config;

import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class ConfigMigrator {

    private ConfigMigrator() {
    }

    public static int migrate(Path filePath, InputStream defaultStream, Logger logger, String label) {
        if (defaultStream == null || !Files.isRegularFile(filePath)) {
            return 0;
        }
        YamlConfiguration defaults = YamlConfiguration.loadConfiguration(
                new InputStreamReader(defaultStream, StandardCharsets.UTF_8)
        );
        YamlConfiguration current = YamlConfiguration.loadConfiguration(filePath.toFile());
        int added = mergeMissing(current, defaults);
        if (added > 0) {
            try {
                current.save(filePath.toFile());
                if (logger != null) {
                    logger.info("Автомиграция " + label + ": добавлено ключей " + added);
                }
            } catch (IOException ex) {
                if (logger != null) {
                    logger.log(Level.WARNING, "Не удалось сохранить обновлённый " + label, ex);
                }
            }
        }
        return added;
    }

    public static int mergeMissing(YamlConfiguration target, YamlConfiguration defaults) {
        int added = 0;
        for (String key : defaults.getKeys(true)) {
            if (defaults.isConfigurationSection(key)) {
                continue;
            }
            if (!target.contains(key)) {
                target.set(key, defaults.get(key));
                List<String> comments = defaults.getComments(key);
                if (!comments.isEmpty()) {
                    target.setComments(key, comments);
                }
                added++;
            }
        }
        return added;
    }
}
