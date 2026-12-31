package ru.javaroot.jquests.model;

import org.bukkit.Material;

public record RewardEntry(
        Material material,
        int amount,
        RewardMeta meta
) {
    public RewardEntry {
        if (meta == null) {
            meta = RewardMeta.EMPTY;
        }
    }
}
