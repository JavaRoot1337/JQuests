package ru.javaroot.jquests.config;

import org.bukkit.Bukkit;
import org.bukkit.DyeColor;
import org.bukkit.Material;
import org.bukkit.TreeType;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.EntityType;
import org.bukkit.potion.PotionType;
import ru.javaroot.jquests.model.Quest;
import ru.javaroot.jquests.model.QuestFilter;
import ru.javaroot.jquests.model.QuestPack;
import ru.javaroot.jquests.model.QuestType;
import ru.javaroot.jquests.model.RewardEntry;
import ru.javaroot.jquests.model.RewardMeta;
import ru.javaroot.jquests.model.Stage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

public final class QuestLoader {

    private static final Pattern STAGE_FILE = Pattern.compile("^quests_(\\d+)\\.yml$");

    private final Logger logger;

    public QuestLoader(Logger logger) {
        this.logger = logger;
    }

    public QuestPack loadDirectory(Path questsDir) {
        if (!Files.isDirectory(questsDir)) {
            return QuestPack.empty();
        }
        List<StageFile> files = new ArrayList<>();
        try (Stream<Path> stream = Files.list(questsDir)) {
            stream.forEach(path -> {
                String name = path.getFileName().toString();
                Matcher matcher = STAGE_FILE.matcher(name);
                if (matcher.matches() && Files.isRegularFile(path)) {
                    files.add(new StageFile(Integer.parseInt(matcher.group(1)), path));
                }
            });
        } catch (IOException ex) {
            logger.log(Level.WARNING, "Не удалось прочитать папку квестов " + questsDir, ex);
            return QuestPack.empty();
        }
        files.sort(Comparator.comparingInt(StageFile::number));
        List<Stage> stages = new ArrayList<>(files.size());
        for (StageFile sf : files) {
            YamlConfiguration yaml = YamlConfiguration.loadConfiguration(sf.path().toFile());
            Stage stage = parseStage(yaml, sf.number(), sf.path().getFileName().toString());
            if (stage != null) {
                stages.add(stage);
            }
        }
        return new QuestPack(stages);
    }

    public Stage parseStage(YamlConfiguration yaml, int fallbackNumber, String sourceName) {
        int number = yaml.getInt("stage", fallbackNumber);
        String title = yaml.getString("title", "Этап " + number);
        List<String> description = yaml.getStringList("description");
        Material icon = parseMaterial(yaml.getString("icon"), Material.CHEST, sourceName);
        int unlockRequired = Math.max(1, yaml.getInt("unlock-required", 32));
        List<RewardEntry> bonusRewards = parseRewards(yaml.getMapList("bonus-rewards"), sourceName + ":bonus");
        List<String> bonusActions = yaml.getStringList("bonus-actions");

        ConfigurationSection questsSection = yaml.getConfigurationSection("quests");
        List<Quest> quests = new ArrayList<>();
        if (questsSection != null) {
            for (String qid : questsSection.getKeys(false)) {
                ConfigurationSection qSec = questsSection.getConfigurationSection(qid);
                if (qSec == null) {
                    continue;
                }
                Quest quest = parseQuest(qid, number, qSec, sourceName);
                if (quest != null) {
                    quests.add(quest);
                }
            }
        }
        quests.sort(Comparator.comparingInt(Quest::order).thenComparing(Quest::id));
        return new Stage(number, title, List.copyOf(description), icon, unlockRequired,
                List.copyOf(quests), List.copyOf(bonusRewards), List.copyOf(bonusActions));
    }

    private Quest parseQuest(String id, int stageNumber, ConfigurationSection sec, String sourceName) {
        QuestType type = QuestType.parse(sec.getString("type"));
        if (type == null) {
            logger.warning("Пропущен квест " + id + " в " + sourceName + ": неизвестный тип " + sec.getString("type"));
            return null;
        }
        int order = Math.max(1, sec.getInt("order", 1));
        String title = sec.getString("title", id);
        List<String> description = sec.getStringList("description");
        Material icon = parseMaterial(sec.getString("icon"), Material.PAPER, sourceName + ":" + id);
        long target = Math.max(1L, sec.getLong("target", 1L));
        QuestFilter filter = parseFilter(sec.getConfigurationSection("filter"), sourceName + ":" + id);
        List<RewardEntry> rewards = parseRewards(sec.getMapList("rewards"), sourceName + ":" + id);
        List<String> actions = sec.getStringList("actions");
        return new Quest(id, stageNumber, order, title, List.copyOf(description), icon, type, target,
                filter, List.copyOf(rewards), List.copyOf(actions));
    }

    private QuestFilter parseFilter(ConfigurationSection sec, String ctx) {
        if (sec == null) {
            return QuestFilter.EMPTY;
        }
        Set<Material> materials = EnumSet.noneOf(Material.class);
        for (String raw : sec.getStringList("items")) {
            Material mat = parseMaterial(raw, null, ctx);
            if (mat != null) {
                materials.add(mat);
            }
        }
        Set<String> potions = toUpperSet(sec.getStringList("potion-types"));
        for (String potion : potions) {
            if (!isValidPotionType(potion)) {
                logger.warning("Неизвестный тип зелья '" + potion + "' в " + ctx);
            }
        }
        boolean requireDrinkable = sec.getBoolean("require-drinkable", false);
        boolean requireLong = sec.getBoolean("require-long", false);
        boolean requireStrong = sec.getBoolean("require-strong", false);

        Set<EntityType> entities = EnumSet.noneOf(EntityType.class);
        for (String raw : sec.getStringList("entities")) {
            EntityType entityType = parseEntityType(raw, ctx);
            if (entityType != null) {
                entities.add(entityType);
            }
        }
        Set<String> professions = toUpperSet(sec.getStringList("professions"));

        Set<TreeType> trees = EnumSet.noneOf(TreeType.class);
        for (String raw : sec.getStringList("tree-types")) {
            TreeType tree = parseTreeType(raw, ctx);
            if (tree != null) {
                trees.add(tree);
            }
        }
        Set<DyeColor> dyes = EnumSet.noneOf(DyeColor.class);
        for (String raw : sec.getStringList("dye-colors")) {
            DyeColor dye = parseDyeColor(raw, ctx);
            if (dye != null) {
                dyes.add(dye);
            }
        }
        Set<String> patterns = toUpperSet(sec.getStringList("banner-patterns"));
        Set<String> trims = toUpperSet(sec.getStringList("trim-materials"));
        Set<String> worlds = toUpperSet(sec.getStringList("worlds"));
        String biomeScope = sec.getString("biome-scope", "ANY").toUpperCase(Locale.ROOT);
        String portalDir = sec.getString("portal-direction", "ANY").toUpperCase(Locale.ROOT);
        String vehicleType = sec.getString("vehicle-type", "ANY").toUpperCase(Locale.ROOT);
        int minDistance = Math.max(0, sec.getInt("min-distance", 0));
        int minPages = Math.max(0, sec.getInt("min-pages", 0));
        boolean requireOverworld = sec.getBoolean("require-overworld", false);
        boolean requireSurface = sec.getBoolean("require-surface", false);
        boolean any = sec.getBoolean("any", false);
        String label = sec.getString("label", "");

        return new QuestFilter(
                materials.isEmpty() ? Collections.emptySet() : Collections.unmodifiableSet(materials),
                potions,
                requireDrinkable,
                requireLong,
                requireStrong,
                entities.isEmpty() ? Collections.emptySet() : Collections.unmodifiableSet(entities),
                professions,
                trees.isEmpty() ? Collections.emptySet() : Collections.unmodifiableSet(trees),
                dyes.isEmpty() ? Collections.emptySet() : Collections.unmodifiableSet(dyes),
                patterns,
                trims,
                worlds,
                biomeScope,
                portalDir,
                vehicleType,
                minDistance,
                minPages,
                requireOverworld,
                requireSurface,
                any,
                label
        );
    }

    private List<RewardEntry> parseRewards(List<Map<?, ?>> rawList, String ctx) {
        List<RewardEntry> result = new ArrayList<>(rawList.size());
        for (Map<?, ?> map : rawList) {
            Object itemObj = map.get("item");
            if (itemObj == null) {
                continue;
            }
            Material mat = parseMaterial(String.valueOf(itemObj), null, ctx);
            if (mat == null) {
                continue;
            }
            if (Bukkit.getServer() != null && !mat.isItem()) {
                logger.warning("Материал награды не является предметом '" + mat.name() + "' в " + ctx);
                continue;
            }
            int amount = 1;
            Object amtObj = map.get("amount");
            if (amtObj instanceof Number num) {
                amount = Math.max(1, num.intValue());
            }
            RewardMeta meta = RewardMeta.EMPTY;
            Object metaObj = map.get("meta");
            if (metaObj instanceof Map<?, ?> metaMap) {
                int power = 0;
                if (metaMap.get("firework-power") instanceof Number num) {
                    power = num.intValue();
                }
                boolean noExp = Boolean.TRUE.equals(metaMap.get("no-explosion"));
                Map<String, Integer> enchants = new LinkedHashMap<>();
                if (metaMap.get("stored-enchants") instanceof Map<?, ?> enchMap) {
                    for (Map.Entry<?, ?> entry : enchMap.entrySet()) {
                        if (entry.getValue() instanceof Number level) {
                            enchants.put(String.valueOf(entry.getKey()).toUpperCase(Locale.ROOT), level.intValue());
                        }
                    }
                }
                String customName = metaMap.get("custom-name") == null ? "" : String.valueOf(metaMap.get("custom-name"));
                meta = new RewardMeta(power, noExp, enchants.isEmpty() ? Collections.emptyMap() : enchants, customName);
            }
            result.add(new RewardEntry(mat, amount, meta));
        }
        return result;
    }

    private Material parseMaterial(String raw, Material fallback, String ctx) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        String key = raw.trim().toUpperCase(Locale.ROOT);
        if (key.startsWith("MINECRAFT:")) {
            key = key.substring("MINECRAFT:".length());
        }
        Material mat = Material.matchMaterial(key);
        if (mat == null && key.equals("CHAIN")) {
            mat = Material.matchMaterial("IRON_CHAIN");
        }
        if (mat == null && fallback == null) {
            logger.warning("Неизвестный материал '" + raw + "' в " + ctx);
        }
        return mat == null ? fallback : mat;
    }

    private EntityType parseEntityType(String raw, String ctx) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return EntityType.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            logger.warning("Неизвестная сущность '" + raw + "' в " + ctx);
            return null;
        }
    }

    private TreeType parseTreeType(String raw, String ctx) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return TreeType.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            logger.warning("Неизвестный тип дерева '" + raw + "' в " + ctx);
            return null;
        }
    }

    private DyeColor parseDyeColor(String raw, String ctx) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return DyeColor.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            logger.warning("Неизвестный цвет '" + raw + "' в " + ctx);
            return null;
        }
    }

    private static boolean isValidPotionType(String raw) {
        try {
            PotionType.valueOf(raw);
            return true;
        } catch (IllegalArgumentException ignored) {
            return false;
        }
    }

    private static Set<String> toUpperSet(List<String> list) {
        if (list == null || list.isEmpty()) {
            return Collections.emptySet();
        }
        Set<String> out = new LinkedHashSet<>();
        for (String item : list) {
            if (item != null && !item.isBlank()) {
                out.add(item.trim().toUpperCase(Locale.ROOT));
            }
        }
        return Collections.unmodifiableSet(out);
    }

    private record StageFile(int number, Path path) {
    }
}
