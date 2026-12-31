package ru.javaroot.jquests.model;

import org.bukkit.Material;

public record PendingReward(
        long id,
        String season,
        String rewardId,
        Material material,
        int amount,
        RewardMeta meta,
        long createdAt
) {
}
