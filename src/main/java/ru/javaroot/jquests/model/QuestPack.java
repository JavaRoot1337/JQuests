package ru.javaroot.jquests.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class QuestPack {

    private final List<Stage> stages;
    private final Map<Integer, Stage> stagesByNumber;
    private final Map<String, Quest> questsById;
    private final Map<QuestType, List<Quest>> questsByType;
    private final int totalQuests;

    public QuestPack(List<Stage> stages) {
        this.stages = List.copyOf(stages);
        Map<Integer, Stage> byNum = new LinkedHashMap<>();
        Map<String, Quest> byId = new LinkedHashMap<>();
        EnumMap<QuestType, List<Quest>> byType = new EnumMap<>(QuestType.class);
        int count = 0;
        for (Stage stage : this.stages) {
            byNum.put(stage.number(), stage);
            for (Quest quest : stage.quests()) {
                byId.put(quest.id(), quest);
                byType.computeIfAbsent(quest.type(), ignored -> new ArrayList<>()).add(quest);
                count++;
            }
        }
        this.stagesByNumber = Collections.unmodifiableMap(byNum);
        this.questsById = Collections.unmodifiableMap(byId);
        EnumMap<QuestType, List<Quest>> immutableByType = new EnumMap<>(QuestType.class);
        for (Map.Entry<QuestType, List<Quest>> entry : byType.entrySet()) {
            immutableByType.put(entry.getKey(), List.copyOf(entry.getValue()));
        }
        this.questsByType = Collections.unmodifiableMap(immutableByType);
        this.totalQuests = count;
    }

    public List<Stage> stages() {
        return stages;
    }

    public Stage stage(int number) {
        return stagesByNumber.get(number);
    }

    public Quest quest(String id) {
        return questsById.get(id);
    }

    public List<Quest> questsOfType(QuestType type) {
        return questsByType.getOrDefault(type, List.of());
    }

    public int totalQuests() {
        return totalQuests;
    }

    public int totalStages() {
        return stages.size();
    }

    public static QuestPack empty() {
        return new QuestPack(List.of());
    }
}
