package ru.javaroot.jquests.storage;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import ru.javaroot.jquests.config.MainConfig;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Logger;

public final class StorageFactory {

    private StorageFactory() {
    }

    public static QuestStorage create(MainConfig config, Path dataDir, Logger logger) {
        if (config.storageType().equals("mysql") || config.storageType().equals("mariadb")) {
            HikariConfig hikari = new HikariConfig();
            hikari.setPoolName("jquests-mysql");
            hikari.setJdbcUrl("jdbc:mysql://" + config.mysqlHost() + ":" + config.mysqlPort() + "/"
                    + config.mysqlDatabase() + "?" + config.mysqlParams());
            hikari.setUsername(config.mysqlUsername());
            hikari.setPassword(config.mysqlPassword());
            hikari.setMaximumPoolSize(config.mysqlPoolSize());
            hikari.setMaxLifetime(config.mysqlMaxLifetimeMs());
            hikari.addDataSourceProperty("cachePrepStmts", "true");
            hikari.addDataSourceProperty("prepStmtCacheSize", "250");
            hikari.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");
            return new SqlQuestStorage(new HikariDataSource(hikari), true, "MySQL", logger);
        }
        try {
            Files.createDirectories(dataDir);
        } catch (IOException ex) {
            throw new IllegalStateException("Не удалось создать папку данных " + dataDir, ex);
        }
        Path dbFile = dataDir.resolve(config.sqliteFile());
        return createSqlite(dbFile, logger);
    }

    public static SqlQuestStorage createSqlite(Path dbFile, Logger logger) {
        HikariConfig hikari = new HikariConfig();
        hikari.setPoolName("jquests-sqlite");
        hikari.setJdbcUrl("jdbc:sqlite:" + dbFile.toAbsolutePath());
        hikari.setDriverClassName("org.sqlite.JDBC");
        hikari.setMaximumPoolSize(1);
        hikari.setConnectionInitSql("PRAGMA journal_mode=WAL; PRAGMA busy_timeout=5000; PRAGMA synchronous=NORMAL;");
        return new SqlQuestStorage(new HikariDataSource(hikari), false, "SQLite WAL", logger);
    }
}
