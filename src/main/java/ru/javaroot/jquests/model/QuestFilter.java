package ru.javaroot.jquests.model;

import org.bukkit.DyeColor;
import org.bukkit.Material;
import org.bukkit.TreeType;
import org.bukkit.entity.EntityType;

import java.util.Collections;
import java.util.Set;

public record QuestFilter(
        Set<Material> materials,
        Set<String> potionTypes,
        boolean requireDrinkable,
        boolean requireLong,
        boolean requireStrong,
        Set<EntityType> entities,
        Set<String> professions,
        Set<TreeType> treeTypes,
        Set<DyeColor> dyeColors,
        Set<String> bannerPatterns,
        Set<String> trimMaterials,
        Set<String> worlds,
        String biomeScope,
        String portalDirection,
        String vehicleType,
        int minDistance,
        int minPages,
        boolean requireOverworld,
        boolean requireSurface,
        boolean anyMatch,
        String rawLabel
) {
    public static final QuestFilter EMPTY = new QuestFilter(
            Collections.emptySet(),
            Collections.emptySet(),
            false,
            false,
            false,
            Collections.emptySet(),
            Collections.emptySet(),
            Collections.emptySet(),
            Collections.emptySet(),
            Collections.emptySet(),
            Collections.emptySet(),
            Collections.emptySet(),
            "ANY",
            "ANY",
            "ANY",
            0,
            0,
            false,
            false,
            true,
            ""
    );
}
