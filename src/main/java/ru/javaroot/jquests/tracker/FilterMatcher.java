package ru.javaroot.jquests.tracker;

import org.bukkit.DyeColor;
import org.bukkit.Material;
import org.bukkit.TreeType;
import org.bukkit.World;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Villager;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionType;
import ru.javaroot.jquests.model.QuestFilter;

import java.util.Locale;

public final class FilterMatcher {

    private FilterMatcher() {
    }

    public static boolean matchesMaterial(QuestFilter filter, Material material) {
        if (material == null) {
            return false;
        }
        if (filter.anyMatch()) {
            return true;
        }
        return !filter.materials().isEmpty() && filter.materials().contains(material);
    }

    public static boolean matchesEntity(QuestFilter filter, EntityType entityType) {
        if (entityType == null) {
            return false;
        }
        if (filter.anyMatch()) {
            return true;
        }
        return !filter.entities().isEmpty() && filter.entities().contains(entityType);
    }

    public static boolean matchesPotion(QuestFilter filter, ItemStack item, boolean requireDrinkableOverride) {
        if (item == null || !(item.getItemMeta() instanceof PotionMeta meta)) {
            return false;
        }
        return matchesPotionType(filter, item.getType(), meta.getBasePotionType(), requireDrinkableOverride);
    }

    public static boolean matchesPotionType(QuestFilter filter, Material type, PotionType base,
                                            boolean requireDrinkableOverride) {
        if ((filter.requireDrinkable() || requireDrinkableOverride) && type != Material.POTION) {
            return false;
        }
        if (filter.anyMatch() || filter.potionTypes().isEmpty()) {
            return filter.anyMatch();
        }
        if (base == null) {
            return false;
        }
        String name = base.name().toUpperCase(Locale.ROOT);
        for (String expected : filter.potionTypes()) {
            if (filter.requireLong()) {
                if (expected.startsWith("LONG_")) {
                    if (name.equals(expected)) {
                        return true;
                    }
                } else if (name.equals("LONG_" + expected)) {
                    return true;
                }
                continue;
            }
            if (filter.requireStrong()) {
                if (expected.startsWith("STRONG_")) {
                    if (name.equals(expected)) {
                        return true;
                    }
                } else if (name.equals("STRONG_" + expected)) {
                    return true;
                }
                continue;
            }
            if (name.equals(expected)
                    || name.equals("LONG_" + expected)
                    || name.equals("STRONG_" + expected)) {
                return true;
            }
        }
        return false;
    }

    public static boolean matchesTree(QuestFilter filter, TreeType type) {
        if (type == null) {
            return false;
        }
        return filter.anyMatch() || (!filter.treeTypes().isEmpty() && filter.treeTypes().contains(type));
    }

    public static boolean matchesDye(QuestFilter filter, DyeColor color) {
        if (color == null) {
            return false;
        }
        return filter.anyMatch() || (!filter.dyeColors().isEmpty() && filter.dyeColors().contains(color));
    }

    public static boolean matchesProfession(QuestFilter filter, Villager.Profession profession) {
        if (profession == null) {
            return false;
        }
        if (filter.anyMatch()) {
            return true;
        }
        String key = profession.key().value().toUpperCase(Locale.ROOT);
        return filter.professions().contains(key);
    }

    public static boolean matchesPattern(QuestFilter filter, String patternKey) {
        if (filter.anyMatch()) {
            return true;
        }
        if (patternKey == null || filter.bannerPatterns().isEmpty()) {
            return false;
        }
        return filter.bannerPatterns().contains(patternKey.toUpperCase(Locale.ROOT));
    }

    public static boolean matchesTrimMaterial(QuestFilter filter, String trimKey) {
        if (filter.anyMatch()) {
            return true;
        }
        if (trimKey == null || filter.trimMaterials().isEmpty()) {
            return false;
        }
        return filter.trimMaterials().contains(trimKey.toUpperCase(Locale.ROOT));
    }

    public static boolean matchesEnvironment(QuestFilter filter, World.Environment env) {
        if (env == null) {
            return false;
        }
        if (filter.requireOverworld() && env != World.Environment.NORMAL) {
            return false;
        }
        if (filter.anyMatch() || filter.worlds().isEmpty()) {
            return true;
        }
        return filter.worlds().contains(env.name().toUpperCase(Locale.ROOT));
    }

    public static boolean matchesBiomeScope(QuestFilter filter, World.Environment env, boolean isSurface) {
        String scope = filter.biomeScope();
        return switch (scope) {
            case "OVERWORLD_SURFACE" -> env == World.Environment.NORMAL && isSurface;
            case "OVERWORLD" -> env == World.Environment.NORMAL;
            case "OVERWORLD_OR_NETHER" -> env == World.Environment.NORMAL || env == World.Environment.NETHER;
            default -> true;
        };
    }

    public static boolean matchesPortalDirection(QuestFilter filter, World.Environment from, World.Environment to) {
        String dir = filter.portalDirection();
        return switch (dir) {
            case "TO_NETHER" -> to == World.Environment.NETHER;
            case "FROM_NETHER" -> from == World.Environment.NETHER && to == World.Environment.NORMAL;
            case "ANY_NETHER" -> (from == World.Environment.NORMAL && to == World.Environment.NETHER)
                    || (from == World.Environment.NETHER && to == World.Environment.NORMAL);
            default -> from != to;
        };
    }

    public static boolean matchesVehicle(QuestFilter filter, boolean isBoat, boolean isMinecart) {
        return switch (filter.vehicleType()) {
            case "BOAT" -> isBoat;
            case "MINECART" -> isMinecart;
            default -> isBoat || isMinecart;
        };
    }
}
