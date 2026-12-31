package ru.javaroot.jquests.config;

import org.bukkit.Material;
import ru.javaroot.jquests.model.Quest;
import ru.javaroot.jquests.model.QuestFilter;
import ru.javaroot.jquests.model.QuestType;
import ru.javaroot.jquests.model.Stage;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class TestStageFactory {

    public static final int TEST_STAGE_NUMBER = 999;

    private static final Map<QuestType, Material> ICONS = new EnumMap<>(QuestType.class);

    static {
        ICONS.put(QuestType.EAT, Material.COOKED_BEEF);
        ICONS.put(QuestType.DRINK, Material.POTION);
        ICONS.put(QuestType.CRAFT, Material.CRAFTING_TABLE);
        ICONS.put(QuestType.SMELT, Material.FURNACE);
        ICONS.put(QuestType.SMOKE, Material.SMOKER);
        ICONS.put(QuestType.CAMPFIRE_COOK, Material.CAMPFIRE);
        ICONS.put(QuestType.BREW, Material.BREWING_STAND);
        ICONS.put(QuestType.ENCHANT, Material.ENCHANTING_TABLE);
        ICONS.put(QuestType.RENAME, Material.ANVIL);
        ICONS.put(QuestType.DISENCHANT, Material.GRINDSTONE);
        ICONS.put(QuestType.STONECUT, Material.STONECUTTER);
        ICONS.put(QuestType.LOOM, Material.LOOM);
        ICONS.put(QuestType.TRIM, Material.SMITHING_TABLE);
        ICONS.put(QuestType.COPY_MAP, Material.CARTOGRAPHY_TABLE);
        ICONS.put(QuestType.SIGN_BOOK, Material.WRITABLE_BOOK);
        ICONS.put(QuestType.MINE, Material.IRON_PICKAXE);
        ICONS.put(QuestType.PLACE, Material.OAK_PLANKS);
        ICONS.put(QuestType.PLANT, Material.WHEAT_SEEDS);
        ICONS.put(QuestType.HARVEST, Material.WHEAT);
        ICONS.put(QuestType.GROW_TREE, Material.BONE_MEAL);
        ICONS.put(QuestType.TILL, Material.IRON_HOE);
        ICONS.put(QuestType.STRIP, Material.IRON_AXE);
        ICONS.put(QuestType.WAX, Material.HONEYCOMB);
        ICONS.put(QuestType.SCRAPE, Material.OXIDIZED_COPPER);
        ICONS.put(QuestType.BUCKET_FILL, Material.BUCKET);
        ICONS.put(QuestType.FISH_RELEASE, Material.COD_BUCKET);
        ICONS.put(QuestType.IGNITE, Material.FLINT_AND_STEEL);
        ICONS.put(QuestType.EXTINGUISH, Material.IRON_SHOVEL);
        ICONS.put(QuestType.FISH, Material.FISHING_ROD);
        ICONS.put(QuestType.KILL, Material.IRON_SWORD);
        ICONS.put(QuestType.BLOCK_SHIELD, Material.SHIELD);
        ICONS.put(QuestType.TARGET, Material.TARGET);
        ICONS.put(QuestType.REFLECT, Material.FIRE_CHARGE);
        ICONS.put(QuestType.TOTEM, Material.TOTEM_OF_UNDYING);
        ICONS.put(QuestType.TAME, Material.BONE);
        ICONS.put(QuestType.BREED, Material.CARROT);
        ICONS.put(QuestType.SHEAR, Material.SHEARS);
        ICONS.put(QuestType.DYE, Material.RED_DYE);
        ICONS.put(QuestType.MILK, Material.MILK_BUCKET);
        ICONS.put(QuestType.HONEY, Material.HONEY_BOTTLE);
        ICONS.put(QuestType.CURE, Material.GOLDEN_APPLE);
        ICONS.put(QuestType.TRADE, Material.EMERALD);
        ICONS.put(QuestType.BARTER, Material.GOLD_INGOT);
        ICONS.put(QuestType.TURN_IN, Material.CHEST);
        ICONS.put(QuestType.SLEEP, Material.RED_BED);
        ICONS.put(QuestType.PORTAL, Material.OBSIDIAN);
        ICONS.put(QuestType.BIOME, Material.COMPASS);
        ICONS.put(QuestType.RIDE, Material.MINECART);
        ICONS.put(QuestType.GLIDE, Material.ELYTRA);
        ICONS.put(QuestType.JUKEBOX, Material.JUKEBOX);
    }

    private TestStageFactory() {
    }

    public static Stage create() {
        List<Quest> quests = new ArrayList<>();
        QuestType[] types = QuestType.values();
        for (int i = 0; i < types.length; i++) {
            QuestType type = types[i];
            String id = String.format("test-%02d", i + 1);
            QuestFilter filter = new QuestFilter(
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
                    Set.of(),
                    "ANY",
                    "ANY",
                    "ANY",
                    0,
                    0,
                    false,
                    false,
                    true,
                    "любое действие (" + type.name() + ")"
            );
            quests.add(new Quest(
                    id,
                    TEST_STAGE_NUMBER,
                    i + 1,
                    type.name(),
                    List.of(),
                    ICONS.getOrDefault(type, Material.PAPER),
                    type,
                    1L,
                    filter,
                    List.of(),
                    List.of()
            ));
        }
        return new Stage(
                TEST_STAGE_NUMBER,
                "Тест всех механик",
                List.of("&7По 1 действию на каждую механику, без наград."),
                Material.COMMAND_BLOCK,
                1,
                List.copyOf(quests),
                List.of(),
                List.of()
        );
    }
}
