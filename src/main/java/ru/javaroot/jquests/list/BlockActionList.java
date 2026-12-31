package ru.javaroot.jquests.list;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.block.data.type.Beehive;
import org.bukkit.block.data.type.Campfire;
import org.bukkit.block.Jukebox;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.world.StructureGrowEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import ru.javaroot.jquests.config.MainConfig;
import ru.javaroot.jquests.model.QuestType;
import ru.javaroot.jquests.platform.TaskRunner;
import ru.javaroot.jquests.service.AbuseGuard;
import ru.javaroot.jquests.service.QuestService;
import ru.javaroot.jquests.tracker.FilterMatcher;

import java.util.UUID;
import java.util.function.Supplier;

public final class BlockActionList implements Listener {

    private final QuestService quests;
    private final AbuseGuard abuseGuard;
    private final TaskRunner tasks;
    private final Supplier<MainConfig> configSupplier;

    public BlockActionList(QuestService quests, AbuseGuard abuseGuard, TaskRunner tasks,
                           Supplier<MainConfig> configSupplier) {
        this.quests = quests;
        this.abuseGuard = abuseGuard;
        this.tasks = tasks;
        this.configSupplier = configSupplier;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        if (!quests.canTrackPlayer(player)) {
            return;
        }
        Block block = event.getBlock();
        Material type = block.getType();
        UUID worldId = block.getWorld().getUID();
        int x = block.getX();
        int y = block.getY();
        int z = block.getZ();

        if (block.getBlockData() instanceof Ageable ageable
                && ageable.getMaximumAge() > 0 && ageable.getAge() >= ageable.getMaximumAge()) {
            quests.handleAction(player, QuestType.HARVEST, 1L,
                    (quest, profile) -> FilterMatcher.matchesMaterial(quest.filter(), type));
        }

        if (isOre(type)) {
            boolean playerPlaced = abuseGuard.consumePlacedBlock(worldId, x, y, z);
            if (!playerPlaced && !block.getDrops(player.getInventory().getItemInMainHand()).isEmpty()) {
                quests.handleAction(player, QuestType.MINE, 1L,
                        (quest, profile) -> FilterMatcher.matchesMaterial(quest.filter(), type));
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        Player player = event.getPlayer();
        if (!quests.canTrackPlayer(player)) {
            return;
        }
        Block block = event.getBlockPlaced();
        Material type = block.getType();
        UUID worldId = block.getWorld().getUID();
        int x = block.getX();
        int y = block.getY();
        int z = block.getZ();

        if (isOre(type)) {
            abuseGuard.markBlockPlaced(worldId, x, y, z);
        }

        String posKey = AbuseGuard.blockKey(worldId, x, y, z);
        String season = configSupplier.get().season();
        boolean unique = configSupplier.get().uniquePositions();

        if (isCropBlock(type)) {
            quests.handleAction(player, QuestType.PLANT, 1L, (quest, profile) -> {
                if (!FilterMatcher.matchesMaterial(quest.filter(), type)) {
                    return false;
                }
                return !unique || abuseGuard.tryClaimUnique(season, player.getUniqueId(), quest.id(), posKey);
            });
        }

        quests.handleAction(player, QuestType.PLACE, 1L, (quest, profile) -> {
            if (!FilterMatcher.matchesMaterial(quest.filter(), type)) {
                return false;
            }
            return !unique || abuseGuard.tryClaimUnique(season, player.getUniqueId(), quest.id(), posKey);
        });
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onStructureGrow(StructureGrowEvent event) {
        if (!event.isFromBonemeal() || event.getPlayer() == null) {
            return;
        }
        Player player = event.getPlayer();
        if (!quests.canTrackPlayer(player)) {
            return;
        }
        Location loc = event.getLocation();
        String posKey = AbuseGuard.blockKey(loc.getWorld().getUID(), loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
        String season = configSupplier.get().season();
        quests.handleAction(player, QuestType.GROW_TREE, 1L, (quest, profile) -> {
            if (!FilterMatcher.matchesTree(quest.filter(), event.getSpecies())) {
                return false;
            }
            return abuseGuard.tryClaimUnique(season, player.getUniqueId(), quest.id(), posKey);
        });
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBucketFill(PlayerBucketFillEvent event) {
        Player player = event.getPlayer();
        if (!quests.canTrackPlayer(player)) {
            return;
        }
        ItemStack result = event.getItemStack();
        if (result == null) {
            return;
        }
        Block block = event.getBlockClicked();
        String posKey = AbuseGuard.blockKey(block.getWorld().getUID(), block.getX(), block.getY(), block.getZ());
        String season = configSupplier.get().season();
        quests.handleAction(player, QuestType.BUCKET_FILL, 1L, (quest, profile) -> {
            if (!FilterMatcher.matchesMaterial(quest.filter(), result.getType())) {
                return false;
            }
            return abuseGuard.tryClaimUnique(season, player.getUniqueId(), quest.id(), posKey);
        });
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        Block block = event.getClickedBlock();
        ItemStack item = event.getItem();
        if (block == null || item == null) {
            return;
        }
        Player player = event.getPlayer();
        if (!quests.canTrackPlayer(player)) {
            return;
        }
        Material oldType = block.getType();
        Material handType = item.getType();
        Location loc = block.getLocation();
        String posKey = AbuseGuard.blockKey(loc.getWorld().getUID(), loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
        String season = configSupplier.get().season();

        if (Tag.ITEMS_HOES.isTagged(handType) && (oldType == Material.DIRT || oldType == Material.GRASS_BLOCK
                || oldType == Material.DIRT_PATH || oldType == Material.COARSE_DIRT || oldType == Material.ROOTED_DIRT)) {
            tasks.runAtLocationDelayed(loc, 1L, () -> {
                if (block.getType() == Material.FARMLAND) {
                    tasks.runAtEntity(player, () -> quests.handleAction(player, QuestType.TILL, 1L, (quest, profile) -> {
                        if (!FilterMatcher.matchesMaterial(quest.filter(), oldType)) {
                            return false;
                        }
                        return abuseGuard.tryClaimUnique(season, player.getUniqueId(), quest.id(), posKey);
                    }));
                }
            });
        } else if (Tag.ITEMS_AXES.isTagged(handType)) {
            String oldName = oldType.name();
            if (!oldName.startsWith("STRIPPED_") && (Tag.LOGS.isTagged(oldType) || oldName.endsWith("_STEM")
                    || oldName.endsWith("_HYPHAE") || oldName.endsWith("_WOOD"))) {
                tasks.runAtLocationDelayed(loc, 1L, () -> {
                    Material nowType = block.getType();
                    if (nowType != oldType && nowType.name().startsWith("STRIPPED_")) {
                        tasks.runAtEntity(player, () -> quests.handleAction(player, QuestType.STRIP, 1L, (quest, profile) -> {
                            if (!FilterMatcher.matchesMaterial(quest.filter(), nowType)) {
                                return false;
                            }
                            return abuseGuard.tryClaimUnique(season, player.getUniqueId(), quest.id(), posKey);
                        }));
                    }
                });
            } else if (!oldName.startsWith("WAXED_") && isOxidizedCopper(oldType)) {
                tasks.runAtLocationDelayed(loc, 1L, () -> {
                    Material nowType = block.getType();
                    if (nowType != oldType && !nowType.name().startsWith("WAXED_")) {
                        tasks.runAtEntity(player, () -> quests.handleAction(player, QuestType.SCRAPE, 1L, (quest, profile) -> {
                            if (!FilterMatcher.matchesMaterial(quest.filter(), oldType)
                                    && !FilterMatcher.matchesMaterial(quest.filter(), nowType)) {
                                return false;
                            }
                            return abuseGuard.tryClaimUnique(season, player.getUniqueId(), quest.id(), posKey);
                        }));
                    }
                });
            }
        } else if (handType == Material.HONEYCOMB && !oldType.name().startsWith("WAXED_") && oldType.name().contains("COPPER")) {
            tasks.runAtLocationDelayed(loc, 1L, () -> {
                Material nowType = block.getType();
                if (nowType != oldType && nowType.name().startsWith("WAXED_")) {
                    tasks.runAtEntity(player, () -> quests.handleAction(player, QuestType.WAX, 1L, (quest, profile) -> {
                        if (!FilterMatcher.matchesMaterial(quest.filter(), oldType)) {
                            return false;
                        }
                        return abuseGuard.tryClaimUnique(season, player.getUniqueId(), quest.id(), posKey);
                    }));
                }
            });
        } else if ((oldType == Material.CAMPFIRE || oldType == Material.SOUL_CAMPFIRE)
                && block.getBlockData() instanceof Campfire beforeCamp) {
            boolean wasLit = beforeCamp.isLit();
            if (!wasLit && handType == Material.FLINT_AND_STEEL) {
                tasks.runAtLocationDelayed(loc, 1L, () -> {
                    if (block.getBlockData() instanceof Campfire afterCamp && afterCamp.isLit()) {
                        tasks.runAtEntity(player, () -> quests.handleAction(player, QuestType.IGNITE, 1L, (quest, profile) -> {
                            if (!FilterMatcher.matchesMaterial(quest.filter(), oldType)) {
                                return false;
                            }
                            return abuseGuard.tryClaimUnique(season, player.getUniqueId(), quest.id(), posKey);
                        }));
                    }
                });
            } else if (wasLit && Tag.ITEMS_SHOVELS.isTagged(handType)) {
                tasks.runAtLocationDelayed(loc, 1L, () -> {
                    if (block.getBlockData() instanceof Campfire afterCamp && !afterCamp.isLit()) {
                        tasks.runAtEntity(player, () -> quests.handleAction(player, QuestType.EXTINGUISH, 1L, (quest, profile) -> {
                            if (!FilterMatcher.matchesMaterial(quest.filter(), oldType)) {
                                return false;
                            }
                            return abuseGuard.tryClaimUnique(season, player.getUniqueId(), quest.id(), posKey);
                        }));
                    }
                });
            }
        } else if ((oldType == Material.BEEHIVE || oldType == Material.BEE_NEST)
                && handType == Material.GLASS_BOTTLE
                && block.getBlockData() instanceof Beehive beforeHive
                && beforeHive.getHoneyLevel() >= beforeHive.getMaximumHoneyLevel()) {
            tasks.runAtLocationDelayed(loc, 1L, () -> {
                if (block.getBlockData() instanceof Beehive afterHive && afterHive.getHoneyLevel() == 0) {
                    tasks.runAtEntity(player, () -> quests.handleAction(player, QuestType.HONEY, 1L,
                            (quest, profile) -> FilterMatcher.matchesMaterial(quest.filter(), oldType)));
                }
            });
        } else if (oldType == Material.JUKEBOX && handType.isRecord()
                && block.getState() instanceof Jukebox beforeBox && !beforeBox.isPlaying()) {
            tasks.runAtLocationDelayed(loc, 1L, () -> {
                if (block.getState() instanceof Jukebox afterBox && afterBox.isPlaying()) {
                    tasks.runAtEntity(player, () -> quests.handleAction(player, QuestType.JUKEBOX, 1L,
                            (quest, profile) -> abuseGuard.tryClaimUnique(season, player.getUniqueId(), quest.id(), posKey)));
                }
            });
        }
    }

    private static boolean isOre(Material mat) {
        return mat.name().endsWith("_ORE") || mat == Material.ANCIENT_DEBRIS;
    }

    private static boolean isCropBlock(Material mat) {
        return mat == Material.WHEAT || mat == Material.CARROTS || mat == Material.POTATOES
                || mat == Material.BEETROOTS || mat == Material.NETHER_WART;
    }

    private static boolean isOxidizedCopper(Material mat) {
        String name = mat.name();
        return name.contains("EXPOSED_") || name.contains("WEATHERED_") || name.contains("OXIDIZED_");
    }
}
