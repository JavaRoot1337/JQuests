package ru.javaroot.jquests.storage;

import org.bukkit.Material;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.javaroot.jquests.model.LeaderboardEntry;
import ru.javaroot.jquests.model.PendingReward;
import ru.javaroot.jquests.model.PlayerProfile;
import ru.javaroot.jquests.model.RewardEntry;
import ru.javaroot.jquests.model.RewardMeta;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class SqlQuestStorageTest {

    @Test
    void persistsProfilesRewardsPendingQueueAndAntiAbuseAcrossReopen(@TempDir Path dir) {
        Path dbFile = dir.resolve("test.db");
        Logger logger = Logger.getLogger("SqlQuestStorageTest");
        UUID playerA = UUID.randomUUID();
        UUID playerB = UUID.randomUUID();
        UUID worldId = UUID.randomUUID();

        try (SqlQuestStorage storage = StorageFactory.createSqlite(dbFile, logger)) {
            storage.initSchema();

            PlayerProfile a = storage.loadProfile(playerA, "Alex", "s1");
            a.setPinnedQuestId("01-02");
            a.setBossbarEnabled(false);
            a.setProgress("01-02", 12L);
            a.markCompleted("01-01", 50L, 1000L);
            storage.saveProfile(a);

            PlayerProfile b = storage.loadProfile(playerB, "Steve", "s1");
            b.markCompleted("01-01", 50L, 900L);
            b.markCompleted("01-02", 20L, 950L);
            storage.saveProfile(b);

            assertTrue(storage.tryClaimReward("s1", playerA, "01-01", 1000L));
            assertFalse(storage.tryClaimReward("s1", playerA, "01-01", 1001L));

            RewardEntry entry = new RewardEntry(Material.FIREWORK_ROCKET, 96, new RewardMeta(1, true, Map.of(), ""));
            long pendingId = storage.enqueuePendingReward("s1", playerA, "05-27", entry, 2000L);
            assertTrue(pendingId > 0);
            storage.updatePendingRewardAmount(pendingId, 32);

            storage.markBlockPlaced(worldId, 10, 64, -5, 1000L);
            assertTrue(storage.isBlockPlaced(worldId, 10, 64, -5));
            assertTrue(storage.loadPlacedBlocks().contains(worldId + ":10,64,-5"));

            storage.saveAbuseKey("s1", playerA, "01-47", "minecraft:plains", 0L);
            storage.saveAbuseKey("s1", playerA, "01-47", "expired", 10L);
            storage.cleanupExpiredAbuseKeys(500L);
        }

        try (SqlQuestStorage reopened = StorageFactory.createSqlite(dbFile, logger)) {
            reopened.initSchema();

            PlayerProfile a = reopened.loadProfile(playerA, "Alex", "s1");
            assertEquals("01-02", a.pinnedQuestId());
            assertFalse(a.bossbarEnabled());
            assertEquals(12L, a.getProgress("01-02"));
            assertTrue(a.isCompleted("01-01"));
            assertTrue(a.hasClaimedReward("01-01"));

            a.restoreDirtyQuests(Set.of("01-02"));
            assertTrue(a.isDirty());

            List<PendingReward> pending = reopened.loadPendingRewards("s1", playerA);
            assertEquals(1, pending.size());
            assertEquals(32, pending.get(0).amount());
            assertEquals(1, pending.get(0).meta().fireworkPower());
            assertTrue(pending.get(0).meta().noExplosion());
            reopened.deletePendingReward(pending.get(0).id());
            assertEquals(0, reopened.countPendingRewards("s1", playerA));

            assertTrue(reopened.consumePlacedBlock(worldId, 10, 64, -5));
            assertFalse(reopened.consumePlacedBlock(worldId, 10, 64, -5));

            Set<String> biomes = reopened.loadAbuseKeys("s1", playerA, "01-47", 500L);
            assertEquals(Set.of("minecraft:plains"), biomes);

            List<LeaderboardEntry> top = reopened.loadTop("s1", 10);
            assertEquals(2, top.size());
            assertEquals("Steve", top.get(0).name());
            assertEquals(2, top.get(0).completedCount());
            assertEquals("Alex", top.get(1).name());

            reopened.clearQuestProgress("s1", playerB, "01-02");
            List<LeaderboardEntry> topAfterQuestReset = reopened.loadTop("s1", 10);
            LeaderboardEntry steve = topAfterQuestReset.stream()
                    .filter(e -> e.name().equals("Steve")).findFirst().orElseThrow();
            assertEquals(1, steve.completedCount());

            reopened.clearSeasonProgress("s1", playerA);
            PlayerProfile cleared = reopened.loadProfile(playerA, "Alex", "s1");
            assertEquals(0, cleared.completedCount());
            assertNull(cleared.pinnedQuestId());
            assertFalse(cleared.hasClaimedReward("01-01"));
            LeaderboardEntry alex = reopened.loadTop("s1", 10).stream()
                    .filter(e -> e.name().equals("Alex")).findFirst().orElseThrow();
            assertEquals(0, alex.completedCount());
        }
    }
}
