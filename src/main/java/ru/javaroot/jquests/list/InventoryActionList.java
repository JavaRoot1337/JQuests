package ru.javaroot.jquests.list;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.data.type.Campfire;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockCookEvent;
import org.bukkit.event.enchantment.EnchantItemEvent;
import org.bukkit.event.inventory.BrewEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.FurnaceExtractEvent;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.inventory.SmithItemEvent;
import org.bukkit.event.player.PlayerEditBookEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.AnvilInventory;
import org.bukkit.inventory.BrewerInventory;
import org.bukkit.inventory.CartographyInventory;
import org.bukkit.inventory.GrindstoneInventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.LoomInventory;
import org.bukkit.inventory.StonecutterInventory;
import org.bukkit.inventory.meta.ArmorMeta;
import org.bukkit.inventory.meta.BannerMeta;
import org.bukkit.inventory.meta.BookMeta;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.MapMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.inventory.meta.trim.ArmorTrim;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import ru.javaroot.jquests.config.MainConfig;
import ru.javaroot.jquests.model.QuestType;
import ru.javaroot.jquests.platform.TaskRunner;
import ru.javaroot.jquests.service.AbuseGuard;
import ru.javaroot.jquests.service.QuestService;
import ru.javaroot.jquests.tracker.CraftAmountMath;
import ru.javaroot.jquests.tracker.FilterMatcher;

import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public final class InventoryActionList implements Listener {

    private final QuestService quests;
    private final AbuseGuard abuseGuard;
    private final TaskRunner tasks;
    private final Supplier<MainConfig> configSupplier;
    private final NamespacedKey renamedKey;
    private final NamespacedKey bannerKey;
    private final ConcurrentHashMap<String, UUID> standOwners = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, UUID> campfireOwners = new ConcurrentHashMap<>();

    public InventoryActionList(JavaPlugin core, QuestService quests, AbuseGuard abuseGuard,
                               TaskRunner tasks, Supplier<MainConfig> configSupplier) {
        this.quests = quests;
        this.abuseGuard = abuseGuard;
        this.tasks = tasks;
        this.configSupplier = configSupplier;
        this.renamedKey = new NamespacedKey(core, "jq_renamed");
        this.bannerKey = new NamespacedKey(core, "jq_loom");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        Material type = block.getType();
        if (type == Material.BREWING_STAND) {
            standOwners.remove(AbuseGuard.blockKey(block.getWorld().getUID(), block.getX(), block.getY(), block.getZ()));
        } else if (type == Material.CAMPFIRE || type == Material.SOUL_CAMPFIRE) {
            campfireOwners.remove(AbuseGuard.blockKey(block.getWorld().getUID(), block.getX(), block.getY(), block.getZ()));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onConsume(PlayerItemConsumeEvent event) {
        Player player = event.getPlayer();
        ItemStack item = event.getItem();
        if (item.getType() == Material.POTION) {
            quests.handleAction(player, QuestType.DRINK, 1L,
                    (quest, profile) -> FilterMatcher.matchesPotion(quest.filter(), item, true));
        } else {
            quests.handleAction(player, QuestType.EAT, 1L,
                    (quest, profile) -> FilterMatcher.matchesMaterial(quest.filter(), item.getType()));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCraft(CraftItemEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (event.getAction() == InventoryAction.NOTHING) {
            return;
        }
        ItemStack result = event.getCurrentItem();
        if (result == null || result.getType().isAir()) {
            return;
        }
        if (!canAcceptClickResult(event.getClick(), player, event.getCursor(), result, event.getHotbarButton())) {
            return;
        }
        int crafted = calculateResultAmount(event.getClick(), player, result, event.getInventory().getMatrix());
        if (crafted <= 0) {
            return;
        }
        Material mat = result.getType();
        quests.handleAction(player, QuestType.CRAFT, crafted,
                (quest, profile) -> FilterMatcher.matchesMaterial(quest.filter(), mat));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onFurnaceExtract(FurnaceExtractEvent event) {
        Player player = event.getPlayer();
        Block block = event.getBlock();
        int amount = event.getItemAmount();
        if (amount <= 0) {
            return;
        }
        Material mat = event.getItemType();
        if (block.getType() == Material.FURNACE) {
            quests.handleAction(player, QuestType.SMELT, amount,
                    (quest, profile) -> FilterMatcher.matchesMaterial(quest.filter(), mat));
        } else if (block.getType() == Material.SMOKER) {
            quests.handleAction(player, QuestType.SMOKE, amount,
                    (quest, profile) -> FilterMatcher.matchesMaterial(quest.filter(), mat));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCampfireLoad(PlayerInteractEvent event) {
        Block block = event.getClickedBlock();
        if (block == null || !(block.getBlockData() instanceof Campfire)) {
            return;
        }
        Location loc = block.getLocation();
        campfireOwners.put(AbuseGuard.blockKey(loc.getWorld().getUID(), loc.getBlockX(), loc.getBlockY(), loc.getBlockZ()),
                event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockCook(BlockCookEvent event) {
        Block block = event.getBlock();
        if (block.getType() != Material.CAMPFIRE && block.getType() != Material.SOUL_CAMPFIRE) {
            return;
        }
        Location loc = block.getLocation();
        UUID ownerId = campfireOwners.get(AbuseGuard.blockKey(loc.getWorld().getUID(), loc.getBlockX(), loc.getBlockY(), loc.getBlockZ()));
        if (ownerId == null) {
            return;
        }
        Player owner = Bukkit.getPlayer(ownerId);
        if (owner == null || !owner.isOnline()) {
            return;
        }
        Material outMat = event.getResult().getType();
        tasks.runAtEntity(owner, () -> quests.handleAction(owner, QuestType.CAMPFIRE_COOK, 1L,
                (quest, profile) -> FilterMatcher.matchesMaterial(quest.filter(), outMat)));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBrew(BrewEvent event) {
        Location loc = event.getBlock().getLocation();
        UUID ownerId = standOwners.get(AbuseGuard.blockKey(loc.getWorld().getUID(), loc.getBlockX(), loc.getBlockY(), loc.getBlockZ()));
        if (ownerId == null) {
            return;
        }
        Player owner = Bukkit.getPlayer(ownerId);
        if (owner == null || !owner.isOnline()) {
            return;
        }
        for (ItemStack result : event.getResults()) {
            if (result != null && result.getItemMeta() instanceof PotionMeta) {
                ItemStack copy = result.clone();
                tasks.runAtEntity(owner, () -> quests.handleAction(owner, QuestType.BREW, 1L,
                        (quest, profile) -> FilterMatcher.matchesPotion(quest.filter(), copy, false)));
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEnchant(EnchantItemEvent event) {
        Player player = event.getEnchanter();
        Material mat = event.getItem().getType();
        quests.handleAction(player, QuestType.ENCHANT, 1L,
                (quest, profile) -> FilterMatcher.matchesMaterial(quest.filter(), mat));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSmith(SmithItemEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        ItemStack result = event.getCurrentItem();
        if (result == null || !(result.getItemMeta() instanceof ArmorMeta afterMeta)) {
            return;
        }
        ArmorTrim afterTrim = afterMeta.getTrim();
        if (afterTrim == null) {
            return;
        }
        ItemStack base = event.getInventory().getItem(1);
        if (base != null && base.getItemMeta() instanceof ArmorMeta beforeMeta) {
            ArmorTrim beforeTrim = beforeMeta.getTrim();
            if (beforeTrim != null && beforeTrim.getMaterial().equals(afterTrim.getMaterial())
                    && beforeTrim.getPattern().equals(afterTrim.getPattern())) {
                return;
            }
        }
        RegistryAccess access = RegistryAccess.registryAccess();
        NamespacedKey trimNs = access.getRegistry(RegistryKey.TRIM_MATERIAL).getKey(afterTrim.getMaterial());
        if (trimNs == null) {
            return;
        }
        String trimKey = trimNs.getKey().toUpperCase(Locale.ROOT);
        quests.handleAction(player, QuestType.TRIM, 1L,
                (quest, profile) -> FilterMatcher.matchesTrimMaterial(quest.filter(), trimKey));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBookEdit(PlayerEditBookEvent event) {
        if (!event.isSigning()) {
            return;
        }
        BookMeta meta = event.getNewBookMeta();
        int nonEmpty = 0;
        for (Component page : meta.pages()) {
            String plain = PlainTextComponentSerializer.plainText().serialize(page);
            if (!plain.trim().isEmpty()) {
                nonEmpty++;
            }
        }
        int pages = nonEmpty;
        quests.handleAction(event.getPlayer(), QuestType.SIGN_BOOK, 1L,
                (quest, profile) -> pages >= Math.max(1, quest.filter().minPages()));
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onStationClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (event.getInventory() instanceof BrewerInventory brewer && brewer.getLocation() != null) {
            Location loc = brewer.getLocation();
            standOwners.put(AbuseGuard.blockKey(loc.getWorld().getUID(), loc.getBlockX(), loc.getBlockY(), loc.getBlockZ()),
                    player.getUniqueId());
            return;
        }
        if (event.getRawSlot() != event.getView().convertSlot(event.getRawSlot())) {
            return;
        }
        if (event.getAction() == InventoryAction.NOTHING) {
            return;
        }
        ItemStack result = event.getCurrentItem();
        if (result == null || result.getType().isAir()) {
            return;
        }
        if (!canAcceptClickResult(event.getClick(), player, event.getCursor(), result, event.getHotbarButton())) {
            return;
        }
        InventoryType type = event.getInventory().getType();
        if (type == InventoryType.ANVIL && event.getRawSlot() == 2 && event.getInventory() instanceof AnvilInventory anvil) {
            ItemStack input = anvil.getItem(0);
            if (input == null || input.getType().isAir()) {
                return;
            }
            ItemMeta resMeta = result.getItemMeta();
            ItemMeta inMeta = input.getItemMeta();
            if (resMeta == null || !resMeta.hasDisplayName()) {
                return;
            }
            if (inMeta != null && inMeta.hasDisplayName()
                    && Objects.equals(resMeta.displayName(), inMeta.displayName())) {
                return;
            }
            if (resMeta.getPersistentDataContainer().has(renamedKey, PersistentDataType.BYTE)) {
                return;
            }
            resMeta.getPersistentDataContainer().set(renamedKey, PersistentDataType.BYTE, (byte) 1);
            result.setItemMeta(resMeta);
            Material mat = result.getType();
            quests.handleAction(player, QuestType.RENAME, 1L,
                    (quest, profile) -> FilterMatcher.matchesMaterial(quest.filter(), mat));
        } else if (type == InventoryType.GRINDSTONE && event.getRawSlot() == 2
                && event.getInventory() instanceof GrindstoneInventory grind) {
            boolean hadEnchant = hasRemovableEnchant(grind.getItem(0)) || hasRemovableEnchant(grind.getItem(1));
            if (!hadEnchant) {
                return;
            }
            Material mat = result.getType();
            quests.handleAction(player, QuestType.DISENCHANT, 1L,
                    (quest, profile) -> FilterMatcher.matchesMaterial(quest.filter(), mat));
        } else if (type == InventoryType.STONECUTTER && event.getRawSlot() == 1
                && event.getInventory() instanceof StonecutterInventory stonecutter) {
            ItemStack input = stonecutter.getInputItem();
            int maxOps = (input == null || input.getType().isAir()) ? 0 : input.getAmount();
            int taken = event.getClick().isShiftClick()
                    ? CraftAmountMath.shiftCraftYield(result.getAmount(), maxOps,
                    CraftAmountMath.maxReceivable(player.getInventory(), result))
                    : result.getAmount();
            if (taken > 0) {
                int finalTaken = taken;
                Material mat = result.getType();
                quests.handleAction(player, QuestType.STONECUT, finalTaken,
                        (quest, profile) -> FilterMatcher.matchesMaterial(quest.filter(), mat));
            }
        } else if (type == InventoryType.LOOM && event.getRawSlot() == 3
                && event.getInventory() instanceof LoomInventory) {
            ItemMeta meta = result.getItemMeta();
            if (!(meta instanceof BannerMeta bannerMeta) || bannerMeta.numberOfPatterns() == 0) {
                return;
            }
            if (meta.getPersistentDataContainer().has(bannerKey, PersistentDataType.BYTE)) {
                return;
            }
            NamespacedKey patternNs = RegistryAccess.registryAccess()
                    .getRegistry(RegistryKey.BANNER_PATTERN)
                    .getKey(bannerMeta.getPatterns().get(bannerMeta.numberOfPatterns() - 1).getPattern());
            if (patternNs == null) {
                return;
            }
            String lastPattern = patternNs.getKey().toUpperCase(Locale.ROOT);
            meta.getPersistentDataContainer().set(bannerKey, PersistentDataType.BYTE, (byte) 1);
            result.setItemMeta(meta);
            quests.handleAction(player, QuestType.LOOM, 1L,
                    (quest, profile) -> FilterMatcher.matchesPattern(quest.filter(), lastPattern));
        } else if (type == InventoryType.CARTOGRAPHY && event.getRawSlot() == 2
                && event.getInventory() instanceof CartographyInventory) {
            if (result.getItemMeta() instanceof MapMeta mapMeta && mapMeta.hasMapView() && mapMeta.getMapView() != null) {
                String mapId = "map:" + mapMeta.getMapView().getId();
                String season = configSupplier.get().season();
                quests.handleAction(player, QuestType.COPY_MAP, 1L,
                        (quest, profile) -> abuseGuard.tryClaimUnique(season, player.getUniqueId(), quest.id(), mapId));
            }
        }
    }

    private static boolean hasRemovableEnchant(ItemStack item) {
        if (item == null || item.getType().isAir()) {
            return false;
        }
        for (Enchantment ench : item.getEnchantments().keySet()) {
            if (!ench.isCursed()) {
                return true;
            }
        }
        if (item.getItemMeta() instanceof EnchantmentStorageMeta storage) {
            for (Enchantment ench : storage.getStoredEnchants().keySet()) {
                if (!ench.isCursed()) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean canAcceptClickResult(ClickType click, Player player, ItemStack cursor,
                                                ItemStack result, int hotbarButton) {
        if (click == ClickType.SHIFT_LEFT || click == ClickType.SHIFT_RIGHT) {
            return CraftAmountMath.maxReceivable(player.getInventory(), result) > 0;
        }
        if (click == ClickType.DROP || click == ClickType.CONTROL_DROP) {
            return cursor == null || cursor.getType().isAir();
        }
        if (click == ClickType.NUMBER_KEY) {
            if (hotbarButton < 0 || hotbarButton > 8) {
                return false;
            }
            ItemStack target = player.getInventory().getItem(hotbarButton);
            return target == null || target.getType().isAir();
        }
        if (cursor == null || cursor.getType().isAir()) {
            return true;
        }
        return cursor.isSimilar(result) && cursor.getAmount() + result.getAmount() <= result.getMaxStackSize();
    }

    private static int calculateResultAmount(ClickType click, Player player, ItemStack result, ItemStack[] matrix) {
        if (click == ClickType.SHIFT_LEFT || click == ClickType.SHIFT_RIGHT) {
            int maxOps = CraftAmountMath.maxCraftOperations(matrix);
            int space = CraftAmountMath.maxReceivable(player.getInventory(), result);
            return CraftAmountMath.shiftCraftYield(result.getAmount(), maxOps, space);
        }
        return result.getAmount();
    }
}
