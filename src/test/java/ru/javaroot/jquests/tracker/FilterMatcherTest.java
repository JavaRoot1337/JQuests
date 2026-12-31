package ru.javaroot.jquests.tracker;

import org.bukkit.DyeColor;
import org.bukkit.Material;
import org.bukkit.TreeType;
import org.bukkit.World;
import org.bukkit.entity.EntityType;
import org.bukkit.potion.PotionType;
import org.junit.jupiter.api.Test;
import ru.javaroot.jquests.model.QuestFilter;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class FilterMatcherTest {

    @Test
    void matchesMaterialsEntitiesTreesAndDyes() {
        QuestFilter matFilter = new QuestFilter(Set.of(Material.COAL_ORE), Set.of(), false, false, false,
                Set.of(EntityType.ZOMBIE), Set.of("FARMER"), Set.of(TreeType.BIRCH), Set.of(DyeColor.RED),
                Set.of("STRIPE_TOP"), Set.of("COPPER"), Set.of("NORMAL"), "OVERWORLD_SURFACE",
                "TO_NETHER", "BOAT", 6, 1, true, true, false, "test");

        assertTrue(FilterMatcher.matchesMaterial(matFilter, Material.COAL_ORE));
        assertFalse(FilterMatcher.matchesMaterial(matFilter, Material.IRON_ORE));
        assertTrue(FilterMatcher.matchesEntity(matFilter, EntityType.ZOMBIE));
        assertFalse(FilterMatcher.matchesEntity(matFilter, EntityType.SKELETON));
        assertTrue(FilterMatcher.matchesTree(matFilter, TreeType.BIRCH));
        assertFalse(FilterMatcher.matchesTree(matFilter, TreeType.TREE));
        assertTrue(FilterMatcher.matchesDye(matFilter, DyeColor.RED));
        assertFalse(FilterMatcher.matchesDye(matFilter, DyeColor.BLUE));
        assertTrue(FilterMatcher.matchesPattern(matFilter, "stripe_top"));
        assertTrue(FilterMatcher.matchesTrimMaterial(matFilter, "copper"));
        assertTrue(FilterMatcher.matchesBiomeScope(matFilter, World.Environment.NORMAL, true));
        assertFalse(FilterMatcher.matchesBiomeScope(matFilter, World.Environment.NORMAL, false));
        assertTrue(FilterMatcher.matchesPortalDirection(matFilter, World.Environment.NORMAL, World.Environment.NETHER));
        assertFalse(FilterMatcher.matchesPortalDirection(matFilter, World.Environment.NETHER, World.Environment.NORMAL));
        assertTrue(FilterMatcher.matchesVehicle(matFilter, true, false));
        assertFalse(FilterMatcher.matchesVehicle(matFilter, false, true));
    }

    @Test
    void craftAmountMathBoundsShiftYield() {
        assertEquals(0, CraftAmountMath.shiftCraftYield(0, 10, 64));
        assertEquals(0, CraftAmountMath.shiftCraftYield(4, 0, 64));
        assertEquals(0, CraftAmountMath.shiftCraftYield(4, 10, 0));
        assertEquals(40, CraftAmountMath.shiftCraftYield(4, 10, 64));
        assertEquals(32, CraftAmountMath.shiftCraftYield(4, 20, 32));
    }

    @Test
    void matchesPotionModifiersForBaseAndPrefixedNames() {
        QuestFilter baseFilter = potionFilter(Set.of("SWIFTNESS"), false, false);
        assertTrue(FilterMatcher.matchesPotionType(baseFilter, Material.POTION, PotionType.SWIFTNESS, true));
        assertTrue(FilterMatcher.matchesPotionType(baseFilter, Material.POTION, PotionType.LONG_SWIFTNESS, true));
        assertFalse(FilterMatcher.matchesPotionType(baseFilter, Material.SPLASH_POTION, PotionType.SWIFTNESS, true));

        QuestFilter longBaseFilter = potionFilter(Set.of("SWIFTNESS"), true, false);
        assertTrue(FilterMatcher.matchesPotionType(longBaseFilter, Material.POTION, PotionType.LONG_SWIFTNESS, true));
        assertFalse(FilterMatcher.matchesPotionType(longBaseFilter, Material.POTION, PotionType.SWIFTNESS, true));

        QuestFilter longPrefixed = potionFilter(Set.of("LONG_SWIFTNESS"), true, false);
        assertTrue(FilterMatcher.matchesPotionType(longPrefixed, Material.POTION, PotionType.LONG_SWIFTNESS, true));

        QuestFilter strongBaseFilter = potionFilter(Set.of("HEALING"), false, true);
        assertTrue(FilterMatcher.matchesPotionType(strongBaseFilter, Material.POTION, PotionType.STRONG_HEALING, false));
        assertFalse(FilterMatcher.matchesPotionType(strongBaseFilter, Material.POTION, PotionType.SWIFTNESS, false));
    }

    private static QuestFilter potionFilter(Set<String> potions, boolean requireLong, boolean requireStrong) {
        return new QuestFilter(Set.of(), potions, true, requireLong, requireStrong,
                Set.of(), Set.of(), Set.of(), Set.of(), Set.of(), Set.of(), Set.of(),
                "ANY", "ANY", "ANY", 0, 0, false, false, false, "potion");
    }
}
