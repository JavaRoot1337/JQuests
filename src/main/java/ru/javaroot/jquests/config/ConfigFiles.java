package ru.javaroot.jquests.config;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class ConfigFiles {

    private final JavaPlugin core;
    private final Logger logger;

    public ConfigFiles(JavaPlugin core, Logger logger) {
        this.core = core;
        this.logger = logger;
    }

    public void ensureDefaults(int starterStages) {
        Path dataDir = core.getDataFolder().toPath();
        try {
            Files.createDirectories(dataDir.resolve("quests"));
        } catch (IOException ex) {
            logger.log(Level.SEVERE, "Не удалось создать папку плагина", ex);
        }
        ensureAndMigrate(dataDir, "config.yml");
        ensureAndMigrate(dataDir, "message.yml");
        for (int i = 1; i <= starterStages; i++) {
            copyIfMissing(dataDir, "quests/quests_" + i + ".yml");
        }
    }

    public void migrateConfigs() {
        Path dataDir = core.getDataFolder().toPath();
        migrateIfPresent(dataDir, "config.yml");
        migrateIfPresent(dataDir, "message.yml");
    }

    public void saveSeason(String newSeason) {
        File cfgFile = new File(core.getDataFolder(), "config.yml");
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(cfgFile);
        yaml.set("season", newSeason);
        try {
            yaml.save(cfgFile);
        } catch (IOException ex) {
            logger.log(Level.WARNING, "Не удалось сохранить сезон в config.yml", ex);
        }
    }

    private void ensureAndMigrate(Path dataDir, String resourcePath) {
        if (!Files.exists(dataDir.resolve(resourcePath))) {
            core.saveResource(resourcePath, false);
            return;
        }
        migrateIfPresent(dataDir, resourcePath);
    }

    private void migrateIfPresent(Path dataDir, String resourcePath) {
        Path target = dataDir.resolve(resourcePath);
        if (!Files.exists(target)) {
            return;
        }
        try (InputStream stream = core.getResource(resourcePath)) {
            ConfigMigrator.migrate(target, stream, logger, resourcePath);
        } catch (IOException ex) {
            logger.log(Level.WARNING, "Не удалось прочитать шаблон " + resourcePath, ex);
        }
    }

    private void copyIfMissing(Path dataDir, String resourcePath) {
        if (!Files.exists(dataDir.resolve(resourcePath))) {
            core.saveResource(resourcePath, false);
        }
    }
}
