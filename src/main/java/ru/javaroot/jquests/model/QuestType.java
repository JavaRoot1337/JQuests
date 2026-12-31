package ru.javaroot.jquests.model;

import java.util.Locale;

public enum QuestType {
    EAT,
    DRINK,
    CRAFT,
    SMELT,
    SMOKE,
    CAMPFIRE_COOK,
    BREW,
    ENCHANT,
    RENAME,
    DISENCHANT,
    STONECUT,
    LOOM,
    TRIM,
    COPY_MAP,
    SIGN_BOOK,
    MINE,
    PLACE,
    PLANT,
    HARVEST,
    GROW_TREE,
    TILL,
    STRIP,
    WAX,
    SCRAPE,
    BUCKET_FILL,
    FISH_RELEASE,
    IGNITE,
    EXTINGUISH,
    FISH,
    KILL,
    BLOCK_SHIELD,
    TARGET,
    REFLECT,
    TOTEM,
    TAME,
    BREED,
    SHEAR,
    DYE,
    MILK,
    HONEY,
    CURE,
    TRADE,
    BARTER,
    TURN_IN,
    SLEEP,
    PORTAL,
    BIOME,
    RIDE,
    GLIDE,
    JUKEBOX;

    public static QuestType parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }
}
