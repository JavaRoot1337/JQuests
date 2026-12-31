package ru.javaroot.jquests.storage;

import java.util.List;

final class SqlSchema {

    private SqlSchema() {
    }

    static List<String> statements(boolean mysql) {
        String pendingPk = mysql
                ? "id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY"
                : "id INTEGER PRIMARY KEY AUTOINCREMENT";
        return List.of(
                "CREATE TABLE IF NOT EXISTS jq_schema_version (" +
                        "version INT NOT NULL PRIMARY KEY" +
                        ")",
                "CREATE TABLE IF NOT EXISTS jq_players (" +
                        "uuid CHAR(36) NOT NULL," +
                        "name VARCHAR(32) NOT NULL," +
                        "season VARCHAR(32) NOT NULL," +
                        "pinned_quest_id VARCHAR(64) NULL," +
                        "bossbar_enabled INT NOT NULL DEFAULT 1," +
                        "actionbar_enabled INT NOT NULL DEFAULT 1," +
                        "sounds_enabled INT NOT NULL DEFAULT 1," +
                        "auto_track_enabled INT NOT NULL DEFAULT 1," +
                        "completed_count INT NOT NULL DEFAULT 0," +
                        "updated_at BIGINT NOT NULL," +
                        "PRIMARY KEY (uuid, season)" +
                        ")",
                "CREATE TABLE IF NOT EXISTS jq_progress (" +
                        "uuid CHAR(36) NOT NULL," +
                        "season VARCHAR(32) NOT NULL," +
                        "quest_id VARCHAR(64) NOT NULL," +
                        "progress BIGINT NOT NULL DEFAULT 0," +
                        "completed INT NOT NULL DEFAULT 0," +
                        "completed_at BIGINT NOT NULL DEFAULT 0," +
                        "PRIMARY KEY (uuid, season, quest_id)" +
                        ")",
                "CREATE TABLE IF NOT EXISTS jq_claimed_rewards (" +
                        "season VARCHAR(32) NOT NULL," +
                        "uuid CHAR(36) NOT NULL," +
                        "reward_id VARCHAR(80) NOT NULL," +
                        "claimed_at BIGINT NOT NULL," +
                        "PRIMARY KEY (season, uuid, reward_id)" +
                        ")",
                "CREATE TABLE IF NOT EXISTS jq_pending_rewards (" +
                        pendingPk + "," +
                        "season VARCHAR(32) NOT NULL," +
                        "uuid CHAR(36) NOT NULL," +
                        "reward_id VARCHAR(80) NOT NULL," +
                        "material VARCHAR(64) NOT NULL," +
                        "amount INT NOT NULL," +
                        "meta_json TEXT NOT NULL," +
                        "created_at BIGINT NOT NULL" +
                        ")",
                "CREATE TABLE IF NOT EXISTS jq_abuse_keys (" +
                        "season VARCHAR(32) NOT NULL," +
                        "uuid CHAR(36) NOT NULL," +
                        "scope VARCHAR(64) NOT NULL," +
                        "entry_key VARCHAR(128) NOT NULL," +
                        "expires_at BIGINT NOT NULL," +
                        "PRIMARY KEY (season, uuid, scope, entry_key)" +
                        ")",
                "CREATE TABLE IF NOT EXISTS jq_placed_blocks (" +
                        "world_uuid CHAR(36) NOT NULL," +
                        "x INT NOT NULL," +
                        "y INT NOT NULL," +
                        "z INT NOT NULL," +
                        "placed_at BIGINT NOT NULL," +
                        "PRIMARY KEY (world_uuid, x, y, z)" +
                        ")"
        );
    }

    static List<String> indexes(boolean mysql) {
        if (mysql) {
            return List.of();
        }
        return List.of(
                "CREATE INDEX IF NOT EXISTS idx_jq_players_top ON jq_players (season, completed_count DESC, updated_at ASC)",
                "CREATE INDEX IF NOT EXISTS idx_jq_pending_owner ON jq_pending_rewards (season, uuid)"
        );
    }
}
