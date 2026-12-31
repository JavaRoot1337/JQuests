package ru.javaroot.jquests.storage;

import ru.javaroot.jquests.model.LeaderboardEntry;
import ru.javaroot.jquests.model.PendingReward;
import ru.javaroot.jquests.model.PlayerProfile;
import ru.javaroot.jquests.model.RewardEntry;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public interface QuestStorage extends AutoCloseable {

    void initSchema();

    String engineName();

    PlayerProfile loadProfile(UUID uuid, String name, String season);

    void saveProfile(PlayerProfile profile);

    boolean tryClaimReward(String season, UUID uuid, String rewardId, long now);

    long enqueuePendingReward(String season, UUID uuid, String rewardId, RewardEntry entry, long now);

    List<PendingReward> loadPendingRewards(String season, UUID uuid);

    void updatePendingRewardAmount(long id, int newAmount);

    void deletePendingReward(long id);

    int countPendingRewards(String season, UUID uuid);

    Set<String> loadAbuseKeys(String season, UUID uuid, String scope, long now);

    void saveAbuseKey(String season, UUID uuid, String scope, String entryKey, long expiresAt);

    void clearAbuseScope(String season, UUID uuid, String scope);

    void cleanupExpiredAbuseKeys(long now);

    void markBlockPlaced(UUID worldId, int x, int y, int z, long now);

    boolean consumePlacedBlock(UUID worldId, int x, int y, int z);

    boolean isBlockPlaced(UUID worldId, int x, int y, int z);

    Set<String> loadPlacedBlocks();

    void clearSeasonProgress(String season, UUID uuid);

    void clearQuestProgress(String season, UUID uuid, String questId);

    List<LeaderboardEntry> loadTop(String season, int limit);

    @Override
    void close();
}
