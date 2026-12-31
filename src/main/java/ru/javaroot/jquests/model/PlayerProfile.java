package ru.javaroot.jquests.model;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

public final class PlayerProfile {

    private final UUID uuid;
    private final String season;
    private volatile String name;
    private volatile String pinnedQuestId;
    private volatile boolean bossbarEnabled = true;
    private volatile boolean actionbarEnabled = true;
    private volatile boolean soundsEnabled = true;
    private volatile boolean autoTrackEnabled = true;
    private volatile long updatedAt;
    private final ConcurrentHashMap<String, Long> progress = new ConcurrentHashMap<>();
    private final Set<String> completedQuests = ConcurrentHashMap.newKeySet();
    private final ConcurrentHashMap<String, Long> completedAt = new ConcurrentHashMap<>();
    private final Set<String> claimedRewards = ConcurrentHashMap.newKeySet();
    private final Set<String> dirtyQuests = ConcurrentHashMap.newKeySet();
    private final AtomicBoolean dirtyProfile = new AtomicBoolean(false);
    private final AtomicBoolean loaded = new AtomicBoolean(false);

    public PlayerProfile(UUID uuid, String name, String season) {
        this.uuid = uuid;
        this.name = name;
        this.season = season;
        this.updatedAt = System.currentTimeMillis();
    }

    public UUID uuid() {
        return uuid;
    }

    public String season() {
        return season;
    }

    public String name() {
        return name;
    }

    public void setName(String name) {
        if (name != null && !name.equals(this.name)) {
            this.name = name;
            markDirty();
        }
    }

    public String pinnedQuestId() {
        return pinnedQuestId;
    }

    public void setPinnedQuestId(String pinnedQuestId) {
        this.pinnedQuestId = pinnedQuestId;
        markDirty();
    }

    public boolean bossbarEnabled() {
        return bossbarEnabled;
    }

    public void setBossbarEnabled(boolean enabled) {
        this.bossbarEnabled = enabled;
        markDirty();
    }

    public boolean actionbarEnabled() {
        return actionbarEnabled;
    }

    public void setActionbarEnabled(boolean enabled) {
        this.actionbarEnabled = enabled;
        markDirty();
    }

    public boolean soundsEnabled() {
        return soundsEnabled;
    }

    public void setSoundsEnabled(boolean enabled) {
        this.soundsEnabled = enabled;
        markDirty();
    }

    public boolean autoTrackEnabled() {
        return autoTrackEnabled;
    }

    public void setAutoTrackEnabled(boolean enabled) {
        this.autoTrackEnabled = enabled;
        markDirty();
    }

    public long updatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(long updatedAt) {
        this.updatedAt = updatedAt;
    }

    public boolean isLoaded() {
        return loaded.get();
    }

    public void markLoaded() {
        loaded.set(true);
    }

    public long getProgress(String questId) {
        return progress.getOrDefault(questId, 0L);
    }

    public void setProgressRaw(String questId, long value, boolean completed, long doneAt) {
        progress.put(questId, Math.max(0L, value));
        if (completed) {
            completedQuests.add(questId);
            completedAt.put(questId, doneAt);
        }
    }

    public void setProgress(String questId, long value) {
        progress.put(questId, Math.max(0L, value));
        dirtyQuests.add(questId);
        markDirty();
    }

    public void reopenProgress(String questId, long value) {
        progress.put(questId, Math.max(0L, value));
        completedQuests.remove(questId);
        completedAt.remove(questId);
        dirtyQuests.add(questId);
        markDirty();
    }

    public boolean isCompleted(String questId) {
        return completedQuests.contains(questId);
    }

    public long completedTime(String questId) {
        return completedAt.getOrDefault(questId, 0L);
    }

    public boolean markCompleted(String questId, long target, long now) {
        boolean added = completedQuests.add(questId);
        if (added) {
            progress.put(questId, target);
            completedAt.put(questId, now);
            dirtyQuests.add(questId);
            markDirty();
        }
        return added;
    }

    public void resetQuest(String questId) {
        progress.remove(questId);
        completedQuests.remove(questId);
        completedAt.remove(questId);
        claimedRewards.remove(questId);
        if (questId != null && questId.equals(pinnedQuestId)) {
            pinnedQuestId = null;
        }
        dirtyQuests.add(questId);
        markDirty();
    }

    public void resetAll() {
        progress.clear();
        completedQuests.clear();
        completedAt.clear();
        claimedRewards.clear();
        dirtyQuests.clear();
        pinnedQuestId = null;
        markDirty();
    }

    public int completedCount() {
        return completedQuests.size();
    }

    public Set<String> completedQuests() {
        return completedQuests;
    }

    public int completedInStage(Stage stage) {
        int count = 0;
        for (Quest quest : stage.quests()) {
            if (completedQuests.contains(quest.id())) {
                count++;
            }
        }
        return count;
    }

    public boolean hasClaimedReward(String rewardId) {
        return claimedRewards.contains(rewardId);
    }

    public void addClaimedReward(String rewardId) {
        claimedRewards.add(rewardId);
    }

    public Set<String> claimedRewards() {
        return claimedRewards;
    }

    public boolean isDirty() {
        return dirtyProfile.get() || !dirtyQuests.isEmpty();
    }

    public void markDirty() {
        updatedAt = System.currentTimeMillis();
        dirtyProfile.set(true);
    }

    public boolean consumeProfileDirty() {
        return dirtyProfile.getAndSet(false);
    }

    public Set<String> consumeDirtyQuests() {
        Set<String> snapshot = ConcurrentHashMap.newKeySet();
        snapshot.addAll(dirtyQuests);
        dirtyQuests.removeAll(snapshot);
        return snapshot;
    }

    public void restoreDirtyQuests(Set<String> questIds) {
        if (questIds != null && !questIds.isEmpty()) {
            dirtyQuests.addAll(questIds);
        }
    }
}
