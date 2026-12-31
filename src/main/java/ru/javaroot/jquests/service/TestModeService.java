package ru.javaroot.jquests.service;

import ru.javaroot.jquests.config.TestStageFactory;
import ru.javaroot.jquests.model.Quest;
import ru.javaroot.jquests.model.QuestType;
import ru.javaroot.jquests.model.Stage;

import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class TestModeService {

    private final Stage testStage;
    private final Map<QuestType, Quest> byType = new EnumMap<>(QuestType.class);
    private final ConcurrentHashMap<UUID, Set<String>> completedByPlayer = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<UUID, String> activeQuestByPlayer = new ConcurrentHashMap<>();

    public TestModeService() {
        this.testStage = TestStageFactory.create();
        for (Quest quest : testStage.quests()) {
            byType.put(quest.type(), quest);
        }
    }

    public Stage stage() {
        return testStage;
    }

    public Quest questOfType(QuestType type) {
        return byType.get(type);
    }

    public void enable(UUID uuid) {
        completedByPlayer.computeIfAbsent(uuid, ignored -> ConcurrentHashMap.newKeySet());
    }

    public void setActiveQuest(UUID uuid, String questId) {
        completedByPlayer.computeIfAbsent(uuid, ignored -> ConcurrentHashMap.newKeySet());
        if (questId == null) {
            activeQuestByPlayer.remove(uuid);
        } else {
            activeQuestByPlayer.put(uuid, questId);
        }
    }

    public String activeQuestId(UUID uuid) {
        return activeQuestByPlayer.get(uuid);
    }

    public boolean isActiveQuest(UUID uuid, String questId) {
        return questId != null && questId.equals(activeQuestByPlayer.get(uuid));
    }

    public boolean isActive(UUID uuid) {
        return activeQuestByPlayer.containsKey(uuid);
    }

    public boolean isCompleted(UUID uuid, String questId) {
        Set<String> done = completedByPlayer.get(uuid);
        return done != null && done.contains(questId);
    }

    public boolean markCompleted(UUID uuid, String questId) {
        Set<String> done = completedByPlayer.get(uuid);
        if (done == null) {
            return false;
        }
        boolean added = done.add(questId);
        if (added) {
            activeQuestByPlayer.remove(uuid, questId);
        }
        return added;
    }

    public int completedCount(UUID uuid) {
        Set<String> done = completedByPlayer.get(uuid);
        return done == null ? 0 : done.size();
    }

    public void reset(UUID uuid) {
        Set<String> done = completedByPlayer.get(uuid);
        if (done != null) {
            done.clear();
        }
        activeQuestByPlayer.remove(uuid);
    }

    public void evict(UUID uuid) {
        completedByPlayer.remove(uuid);
        activeQuestByPlayer.remove(uuid);
    }
}
