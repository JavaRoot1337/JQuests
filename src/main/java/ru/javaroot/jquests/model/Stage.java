package ru.javaroot.jquests.model;

import org.bukkit.Material;

import java.util.List;

public record Stage(
        int number,
        String title,
        List<String> description,
        Material icon,
        int unlockRequired,
        List<Quest> quests,
        List<RewardEntry> bonusRewards,
        List<String> bonusActions
) {
    public String bonusRewardId() {
        return String.format("%02d-50-of-50", number);
    }
}
