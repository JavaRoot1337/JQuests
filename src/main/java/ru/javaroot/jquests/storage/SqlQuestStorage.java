package ru.javaroot.jquests.storage;

import com.zaxxer.hikari.HikariDataSource;
import org.bukkit.Material;
import ru.javaroot.jquests.model.LeaderboardEntry;
import ru.javaroot.jquests.model.PendingReward;
import ru.javaroot.jquests.model.PlayerProfile;
import ru.javaroot.jquests.model.RewardEntry;
import ru.javaroot.jquests.model.RewardMeta;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class SqlQuestStorage implements QuestStorage {

    private final HikariDataSource dataSource;
    private final boolean mysql;
    private final String engineName;
    private final Logger logger;

    public SqlQuestStorage(HikariDataSource dataSource, boolean mysql, String engineName, Logger logger) {
        this.dataSource = dataSource;
        this.mysql = mysql;
        this.engineName = engineName;
        this.logger = logger;
    }

    @Override
    public void initSchema() {
        try (Connection conn = dataSource.getConnection(); Statement st = conn.createStatement()) {
            for (String ddl : SqlSchema.statements(mysql)) {
                st.execute(ddl);
            }
            for (String idx : SqlSchema.indexes(mysql)) {
                st.execute(idx);
            }
            String versionSql = mysql
                    ? "INSERT IGNORE INTO jq_schema_version (version) VALUES (1)"
                    : "INSERT OR IGNORE INTO jq_schema_version (version) VALUES (1)";
            st.execute(versionSql);
        } catch (SQLException ex) {
            throw new IllegalStateException("Не удалось инициализировать схему БД (" + engineName + ")", ex);
        }
    }

    @Override
    public String engineName() {
        return engineName;
    }

    @Override
    public PlayerProfile loadProfile(UUID uuid, String name, String season) {
        PlayerProfile profile = new PlayerProfile(uuid, name, season);
        String idStr = uuid.toString();
        try (Connection conn = dataSource.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT name, pinned_quest_id, bossbar_enabled, actionbar_enabled, sounds_enabled, " +
                            "auto_track_enabled, updated_at FROM jq_players WHERE uuid = ? AND season = ?")) {
                ps.setString(1, idStr);
                ps.setString(2, season);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        if (name == null || name.isBlank()) {
                            profile.setName(rs.getString("name"));
                        }
                        profile.setPinnedQuestId(rs.getString("pinned_quest_id"));
                        profile.setBossbarEnabled(rs.getInt("bossbar_enabled") != 0);
                        profile.setActionbarEnabled(rs.getInt("actionbar_enabled") != 0);
                        profile.setSoundsEnabled(rs.getInt("sounds_enabled") != 0);
                        profile.setAutoTrackEnabled(rs.getInt("auto_track_enabled") != 0);
                        profile.setUpdatedAt(rs.getLong("updated_at"));
                    }
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT quest_id, progress, completed, completed_at FROM jq_progress WHERE uuid = ? AND season = ?")) {
                ps.setString(1, idStr);
                ps.setString(2, season);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        profile.setProgressRaw(
                                rs.getString("quest_id"),
                                rs.getLong("progress"),
                                rs.getInt("completed") != 0,
                                rs.getLong("completed_at")
                        );
                    }
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT reward_id FROM jq_claimed_rewards WHERE season = ? AND uuid = ?")) {
                ps.setString(1, season);
                ps.setString(2, idStr);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        profile.addClaimedReward(rs.getString("reward_id"));
                    }
                }
            }
            profile.consumeProfileDirty();
            profile.consumeDirtyQuests();
            profile.markLoaded();
        } catch (SQLException ex) {
            logger.log(Level.WARNING, "Не удалось загрузить профиль " + idStr, ex);
        }
        return profile;
    }

    @Override
    public void saveProfile(PlayerProfile profile) {
        boolean saveMeta = profile.consumeProfileDirty();
        Set<String> dirtyQuests = profile.consumeDirtyQuests();
        if (!saveMeta && dirtyQuests.isEmpty()) {
            return;
        }
        String idStr = profile.uuid().toString();
        String playerUpsert = mysql
                ? "INSERT INTO jq_players (uuid, name, season, pinned_quest_id, bossbar_enabled, actionbar_enabled, " +
                "sounds_enabled, auto_track_enabled, completed_count, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?) " +
                "ON DUPLICATE KEY UPDATE name=VALUES(name), pinned_quest_id=VALUES(pinned_quest_id), " +
                "bossbar_enabled=VALUES(bossbar_enabled), actionbar_enabled=VALUES(actionbar_enabled), " +
                "sounds_enabled=VALUES(sounds_enabled), auto_track_enabled=VALUES(auto_track_enabled), " +
                "completed_count=VALUES(completed_count), updated_at=VALUES(updated_at)"
                : "INSERT INTO jq_players (uuid, name, season, pinned_quest_id, bossbar_enabled, actionbar_enabled, " +
                "sounds_enabled, auto_track_enabled, completed_count, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?) " +
                "ON CONFLICT(uuid, season) DO UPDATE SET name=excluded.name, pinned_quest_id=excluded.pinned_quest_id, " +
                "bossbar_enabled=excluded.bossbar_enabled, actionbar_enabled=excluded.actionbar_enabled, " +
                "sounds_enabled=excluded.sounds_enabled, auto_track_enabled=excluded.auto_track_enabled, " +
                "completed_count=excluded.completed_count, updated_at=excluded.updated_at";
        String progressUpsert = mysql
                ? "INSERT INTO jq_progress (uuid, season, quest_id, progress, completed, completed_at) VALUES (?, ?, ?, ?, ?, ?) " +
                "ON DUPLICATE KEY UPDATE progress=VALUES(progress), completed=VALUES(completed), completed_at=VALUES(completed_at)"
                : "INSERT INTO jq_progress (uuid, season, quest_id, progress, completed, completed_at) VALUES (?, ?, ?, ?, ?, ?) " +
                "ON CONFLICT(uuid, season, quest_id) DO UPDATE SET progress=excluded.progress, completed=excluded.completed, completed_at=excluded.completed_at";

        try (Connection conn = dataSource.getConnection()) {
            conn.setAutoCommit(false);
            try {
                if (saveMeta) {
                    try (PreparedStatement ps = conn.prepareStatement(playerUpsert)) {
                        ps.setString(1, idStr);
                        ps.setString(2, profile.name() == null ? "Unknown" : profile.name());
                        ps.setString(3, profile.season());
                        ps.setString(4, profile.pinnedQuestId());
                        ps.setInt(5, profile.bossbarEnabled() ? 1 : 0);
                        ps.setInt(6, profile.actionbarEnabled() ? 1 : 0);
                        ps.setInt(7, profile.soundsEnabled() ? 1 : 0);
                        ps.setInt(8, profile.autoTrackEnabled() ? 1 : 0);
                        ps.setInt(9, profile.completedCount());
                        ps.setLong(10, profile.updatedAt());
                        ps.executeUpdate();
                    }
                }
                if (!dirtyQuests.isEmpty()) {
                    try (PreparedStatement ps = conn.prepareStatement(progressUpsert)) {
                        for (String qid : dirtyQuests) {
                            ps.setString(1, idStr);
                            ps.setString(2, profile.season());
                            ps.setString(3, qid);
                            ps.setLong(4, profile.getProgress(qid));
                            ps.setInt(5, profile.isCompleted(qid) ? 1 : 0);
                            ps.setLong(6, profile.completedTime(qid));
                            ps.addBatch();
                        }
                        ps.executeBatch();
                    }
                }
                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                if (saveMeta) {
                    profile.markDirty();
                }
                profile.restoreDirtyQuests(dirtyQuests);
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException ex) {
            logger.log(Level.WARNING, "Не удалось сохранить профиль " + idStr, ex);
        }
    }

    @Override
    public boolean tryClaimReward(String season, UUID uuid, String rewardId, long now) {
        String sql = mysql
                ? "INSERT IGNORE INTO jq_claimed_rewards (season, uuid, reward_id, claimed_at) VALUES (?, ?, ?, ?)"
                : "INSERT OR IGNORE INTO jq_claimed_rewards (season, uuid, reward_id, claimed_at) VALUES (?, ?, ?, ?)";
        try (Connection conn = dataSource.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, season);
            ps.setString(2, uuid.toString());
            ps.setString(3, rewardId);
            ps.setLong(4, now);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            logger.log(Level.WARNING, "Не удалось отметить награду " + rewardId + " для " + uuid, ex);
            return false;
        }
    }

    @Override
    public long enqueuePendingReward(String season, UUID uuid, String rewardId, RewardEntry entry, long now) {
        String sql = "INSERT INTO jq_pending_rewards (season, uuid, reward_id, material, amount, meta_json, created_at) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, season);
            ps.setString(2, uuid.toString());
            ps.setString(3, rewardId);
            ps.setString(4, entry.material().name());
            ps.setInt(5, entry.amount());
            ps.setString(6, entry.meta().toJson());
            ps.setLong(7, now);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                return rs.next() ? rs.getLong(1) : -1L;
            }
        } catch (SQLException ex) {
            logger.log(Level.WARNING, "Не удалось добавить награду в очередь для " + uuid, ex);
            return -1L;
        }
    }

    @Override
    public List<PendingReward> loadPendingRewards(String season, UUID uuid) {
        List<PendingReward> list = new ArrayList<>();
        String sql = "SELECT id, reward_id, material, amount, meta_json, created_at FROM jq_pending_rewards " +
                "WHERE season = ? AND uuid = ? ORDER BY id ASC";
        try (Connection conn = dataSource.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, season);
            ps.setString(2, uuid.toString());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Material mat = Material.matchMaterial(rs.getString("material"));
                    if (mat == null) {
                        continue;
                    }
                    list.add(new PendingReward(
                            rs.getLong("id"),
                            season,
                            rs.getString("reward_id"),
                            mat,
                            rs.getInt("amount"),
                            RewardMeta.fromJson(rs.getString("meta_json")),
                            rs.getLong("created_at")
                    ));
                }
            }
        } catch (SQLException ex) {
            logger.log(Level.WARNING, "Не удалось загрузить очередь наград для " + uuid, ex);
        }
        return list;
    }

    @Override
    public void updatePendingRewardAmount(long id, int newAmount) {
        String sql = "UPDATE jq_pending_rewards SET amount = ? WHERE id = ?";
        try (Connection conn = dataSource.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, newAmount);
            ps.setLong(2, id);
            ps.executeUpdate();
        } catch (SQLException ex) {
            logger.log(Level.WARNING, "Не удалось обновить остаток награды " + id, ex);
        }
    }

    @Override
    public void deletePendingReward(long id) {
        String sql = "DELETE FROM jq_pending_rewards WHERE id = ?";
        try (Connection conn = dataSource.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException ex) {
            logger.log(Level.WARNING, "Не удалось удалить награду из очереди " + id, ex);
        }
    }

    @Override
    public int countPendingRewards(String season, UUID uuid) {
        String sql = "SELECT COUNT(*) FROM jq_pending_rewards WHERE season = ? AND uuid = ?";
        try (Connection conn = dataSource.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, season);
            ps.setString(2, uuid.toString());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException ex) {
            logger.log(Level.WARNING, "Не удалось посчитать очередь наград для " + uuid, ex);
            return 0;
        }
    }

    @Override
    public Set<String> loadAbuseKeys(String season, UUID uuid, String scope, long now) {
        Set<String> keys = new HashSet<>();
        String sql = "SELECT entry_key FROM jq_abuse_keys WHERE season = ? AND uuid = ? AND scope = ? " +
                "AND (expires_at = 0 OR expires_at > ?)";
        try (Connection conn = dataSource.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, season);
            ps.setString(2, uuid.toString());
            ps.setString(3, scope);
            ps.setLong(4, now);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    keys.add(rs.getString("entry_key"));
                }
            }
        } catch (SQLException ex) {
            logger.log(Level.WARNING, "Не удалось загрузить анти-абуз ключи " + scope, ex);
        }
        return keys;
    }

    @Override
    public void saveAbuseKey(String season, UUID uuid, String scope, String entryKey, long expiresAt) {
        String sql = mysql
                ? "INSERT INTO jq_abuse_keys (season, uuid, scope, entry_key, expires_at) VALUES (?, ?, ?, ?, ?) " +
                "ON DUPLICATE KEY UPDATE expires_at=VALUES(expires_at)"
                : "INSERT INTO jq_abuse_keys (season, uuid, scope, entry_key, expires_at) VALUES (?, ?, ?, ?, ?) " +
                "ON CONFLICT(season, uuid, scope, entry_key) DO UPDATE SET expires_at=excluded.expires_at";
        try (Connection conn = dataSource.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, season);
            ps.setString(2, uuid.toString());
            ps.setString(3, scope);
            ps.setString(4, entryKey);
            ps.setLong(5, expiresAt);
            ps.executeUpdate();
        } catch (SQLException ex) {
            logger.log(Level.WARNING, "Не удалось сохранить анти-абуз ключ " + scope, ex);
        }
    }

    @Override
    public void clearAbuseScope(String season, UUID uuid, String scope) {
        String sql = "DELETE FROM jq_abuse_keys WHERE season = ? AND uuid = ? AND scope = ?";
        try (Connection conn = dataSource.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, season);
            ps.setString(2, uuid.toString());
            ps.setString(3, scope);
            ps.executeUpdate();
        } catch (SQLException ex) {
            logger.log(Level.WARNING, "Не удалось очистить анти-абуз scope " + scope, ex);
        }
    }

    @Override
    public void cleanupExpiredAbuseKeys(long now) {
        String sql = "DELETE FROM jq_abuse_keys WHERE expires_at > 0 AND expires_at <= ?";
        try (Connection conn = dataSource.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, now);
            ps.executeUpdate();
        } catch (SQLException ex) {
            logger.log(Level.WARNING, "Не удалось очистить просроченные анти-абуз ключи", ex);
        }
    }

    @Override
    public void markBlockPlaced(UUID worldId, int x, int y, int z, long now) {
        String sql = mysql
                ? "INSERT INTO jq_placed_blocks (world_uuid, x, y, z, placed_at) VALUES (?, ?, ?, ?, ?) " +
                "ON DUPLICATE KEY UPDATE placed_at=VALUES(placed_at)"
                : "INSERT INTO jq_placed_blocks (world_uuid, x, y, z, placed_at) VALUES (?, ?, ?, ?, ?) " +
                "ON CONFLICT(world_uuid, x, y, z) DO UPDATE SET placed_at=excluded.placed_at";
        try (Connection conn = dataSource.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, worldId.toString());
            ps.setInt(2, x);
            ps.setInt(3, y);
            ps.setInt(4, z);
            ps.setLong(5, now);
            ps.executeUpdate();
        } catch (SQLException ex) {
            logger.log(Level.WARNING, "Не удалось записать поставленный блок", ex);
        }
    }

    @Override
    public boolean consumePlacedBlock(UUID worldId, int x, int y, int z) {
        String sql = "DELETE FROM jq_placed_blocks WHERE world_uuid = ? AND x = ? AND y = ? AND z = ?";
        try (Connection conn = dataSource.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, worldId.toString());
            ps.setInt(2, x);
            ps.setInt(3, y);
            ps.setInt(4, z);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            logger.log(Level.WARNING, "Не удалось удалить поставленный блок", ex);
            return false;
        }
    }

    @Override
    public boolean isBlockPlaced(UUID worldId, int x, int y, int z) {
        String sql = "SELECT 1 FROM jq_placed_blocks WHERE world_uuid = ? AND x = ? AND y = ? AND z = ?";
        try (Connection conn = dataSource.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, worldId.toString());
            ps.setInt(2, x);
            ps.setInt(3, y);
            ps.setInt(4, z);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException ex) {
            logger.log(Level.WARNING, "Не удалось проверить поставленный блок", ex);
            return false;
        }
    }

    @Override
    public Set<String> loadPlacedBlocks() {
        Set<String> keys = new HashSet<>();
        String sql = "SELECT world_uuid, x, y, z FROM jq_placed_blocks";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                keys.add(rs.getString("world_uuid") + ":" + rs.getInt("x") + ","
                        + rs.getInt("y") + "," + rs.getInt("z"));
            }
        } catch (SQLException ex) {
            logger.log(Level.WARNING, "Не удалось загрузить поставленные блоки", ex);
        }
        return keys;
    }

    @Override
    public void clearSeasonProgress(String season, UUID uuid) {
        String idStr = uuid.toString();
        try (Connection conn = dataSource.getConnection()) {
            conn.setAutoCommit(false);
            try {
                for (String sql : List.of(
                        "DELETE FROM jq_progress WHERE season = ? AND uuid = ?",
                        "DELETE FROM jq_claimed_rewards WHERE season = ? AND uuid = ?",
                        "DELETE FROM jq_abuse_keys WHERE season = ? AND uuid = ?"
                )) {
                    try (PreparedStatement ps = conn.prepareStatement(sql)) {
                        ps.setString(1, season);
                        ps.setString(2, idStr);
                        ps.executeUpdate();
                    }
                }
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE jq_players SET completed_count = 0, pinned_quest_id = NULL, updated_at = ? " +
                                "WHERE season = ? AND uuid = ?")) {
                    ps.setLong(1, System.currentTimeMillis());
                    ps.setString(2, season);
                    ps.setString(3, idStr);
                    ps.executeUpdate();
                }
                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException ex) {
            logger.log(Level.WARNING, "Не удалось сбросить сезон для " + idStr, ex);
        }
    }

    @Override
    public void clearQuestProgress(String season, UUID uuid, String questId) {
        String idStr = uuid.toString();
        try (Connection conn = dataSource.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(
                        "DELETE FROM jq_progress WHERE season = ? AND uuid = ? AND quest_id = ?")) {
                    ps.setString(1, season);
                    ps.setString(2, idStr);
                    ps.setString(3, questId);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement(
                        "DELETE FROM jq_claimed_rewards WHERE season = ? AND uuid = ? AND reward_id = ?")) {
                    ps.setString(1, season);
                    ps.setString(2, idStr);
                    ps.setString(3, questId);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement(
                        "DELETE FROM jq_abuse_keys WHERE season = ? AND uuid = ? AND scope = ?")) {
                    ps.setString(1, season);
                    ps.setString(2, idStr);
                    ps.setString(3, questId);
                    ps.executeUpdate();
                }
                int completedCount = 0;
                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT COUNT(*) FROM jq_progress WHERE season = ? AND uuid = ? AND completed = 1")) {
                    ps.setString(1, season);
                    ps.setString(2, idStr);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            completedCount = rs.getInt(1);
                        }
                    }
                }
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE jq_players SET completed_count = ?, " +
                                "pinned_quest_id = CASE WHEN pinned_quest_id = ? THEN NULL ELSE pinned_quest_id END, " +
                                "updated_at = ? WHERE season = ? AND uuid = ?")) {
                    ps.setInt(1, completedCount);
                    ps.setString(2, questId);
                    ps.setLong(3, System.currentTimeMillis());
                    ps.setString(4, season);
                    ps.setString(5, idStr);
                    ps.executeUpdate();
                }
                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException ex) {
            logger.log(Level.WARNING, "Не удалось сбросить квест " + questId + " для " + idStr, ex);
        }
    }

    @Override
    public List<LeaderboardEntry> loadTop(String season, int limit) {
        List<LeaderboardEntry> entries = new ArrayList<>();
        String sql = "SELECT name, completed_count, updated_at FROM jq_players WHERE season = ? " +
                "ORDER BY completed_count DESC, updated_at ASC LIMIT ?";
        try (Connection conn = dataSource.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, season);
            ps.setInt(2, Math.max(1, limit));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    entries.add(new LeaderboardEntry(
                            rs.getString("name"),
                            rs.getInt("completed_count"),
                            rs.getLong("updated_at")
                    ));
                }
            }
        } catch (SQLException ex) {
            logger.log(Level.WARNING, "Не удалось загрузить топ сезона " + season, ex);
        }
        return entries;
    }

    @Override
    public void close() {
        dataSource.close();
    }
}
