package ru.javaroot.jquests.model;

import org.bukkit.Material;

import java.util.List;

public record Quest(
        String id,
        int stageNumber,
        int order,
        String title,
        List<String> description,
        Material icon,
        QuestType type,
        long target,
        QuestFilter filter,
        List<RewardEntry> rewards,
        List<String> actions
) {
}
