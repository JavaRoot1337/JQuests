package ru.javaroot.jquests.list;

import io.papermc.paper.event.player.PlayerTradeEvent;
import org.bukkit.Bukkit;
import org.bukkit.DyeColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Cow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Fireball;
import org.bukkit.entity.Goat;
import org.bukkit.entity.Item;
import org.bukkit.entity.MushroomCow;
import org.bukkit.entity.Piglin;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Sheep;
import org.bukkit.entity.Villager;
import org.bukkit.entity.ZombieVillager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityBreedEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityResurrectEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.entity.EntityTameEvent;
import org.bukkit.event.entity.EntityTransformEvent;
import org.bukkit.event.entity.PiglinBarterEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerShearEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import ru.javaroot.jquests.config.MainConfig;
import ru.javaroot.jquests.model.QuestType;
import ru.javaroot.jquests.platform.TaskRunner;
import ru.javaroot.jquests.service.AbuseGuard;
import ru.javaroot.jquests.service.QuestService;
import ru.javaroot.jquests.tracker.FilterMatcher;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public final class EntityCombatList implements Listener {

    private static final long CURE_TTL_MS = 10L * 60L * 1000L;
    private static final long BARTER_TTL_MS = 60L * 1000L;

    private final QuestService quests;
    private final AbuseGuard abuseGuard;
    private final TaskRunner tasks;
    private final Supplier<MainConfig> configSupplier;
    private final NamespacedKey shootPosKey;
    private final ConcurrentHashMap<UUID, TimedOwner> cureInitiators = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<UUID, TimedOwner> barterInitiators = new ConcurrentHashMap<>();

    public EntityCombatList(JavaPlugin core, QuestService quests, AbuseGuard abuseGuard,
                            TaskRunner tasks, Supplier<MainConfig> configSupplier) {
        this.quests = quests;
        this.abuseGuard = abuseGuard;
        this.tasks = tasks;
        this.configSupplier = configSupplier;
        this.shootPosKey = new NamespacedKey(core, "jq_shoot_pos");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onEntityDeath(EntityDeathEvent event) {
        UUID entityId = event.getEntity().getUniqueId();
        cureInitiators.remove(entityId);
        barterInitiators.remove(entityId);
        Player killer = event.getEntity().getKiller();
        if (killer == null) {
            return;
        }
        quests.handleAction(killer, QuestType.KILL, 1L,
                (quest, profile) -> FilterMatcher.matchesEntity(quest.filter(), event.getEntityType()));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        if (event.getEntity() instanceof Player player && player.isBlocking()
                && event.getDamager() instanceof Projectile projectile
                && projectile.getShooter() instanceof Entity shooter) {
            if (event.getFinalDamage() <= 0.0 || event.getDamage() > event.getFinalDamage()) {
                quests.handleAction(player, QuestType.BLOCK_SHIELD, 1L,
                        (quest, profile) -> FilterMatcher.matchesEntity(quest.filter(), shooter.getType()));
            }
        }
        if (event.getEntity() instanceof Fireball fireball && event.getDamager() instanceof Player player) {
            String key = "fb:" + fireball.getUniqueId();
            String season = configSupplier.get().season();
            quests.handleAction(player, QuestType.REFLECT, 1L,
                    (quest, profile) -> abuseGuard.tryClaimUnique(season, player.getUniqueId(), quest.id(), key));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onShoot(EntityShootBowEvent event) {
        if (!(event.getEntity() instanceof Player) || !(event.getProjectile() instanceof Projectile projectile)) {
            return;
        }
        Location loc = event.getEntity().getLocation();
        String packed = loc.getWorld().getUID() + ";" + loc.getX() + ";" + loc.getY() + ";" + loc.getZ();
        projectile.getPersistentDataContainer().set(shootPosKey, PersistentDataType.STRING, packed);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onProjectileHit(ProjectileHitEvent event) {
        if (event.getHitBlock() == null || event.getHitBlock().getType() != Material.TARGET) {
            return;
        }
        Projectile projectile = event.getEntity();
        if (!(projectile.getShooter() instanceof Player player)) {
            return;
        }
        String packed = projectile.getPersistentDataContainer().get(shootPosKey, PersistentDataType.STRING);
        if (packed == null) {
            return;
        }
        String[] parts = packed.split(";");
        if (parts.length != 4) {
            return;
        }
        Location hit = event.getHitBlock().getLocation();
        if (!parts[0].equals(hit.getWorld().getUID().toString())) {
            return;
        }
        double sx;
        double sy;
        double sz;
        try {
            sx = Double.parseDouble(parts[1]);
            sy = Double.parseDouble(parts[2]);
            sz = Double.parseDouble(parts[3]);
        } catch (NumberFormatException ignored) {
            return;
        }
        double dist = Math.sqrt(Math.pow(hit.getX() - sx, 2) + Math.pow(hit.getY() - sy, 2) + Math.pow(hit.getZ() - sz, 2));
        String key = "proj:" + projectile.getUniqueId();
        String season = configSupplier.get().season();
        quests.handleAction(player, QuestType.TARGET, 1L, (quest, profile) -> {
            if (dist < quest.filter().minDistance()) {
                return false;
            }
            return abuseGuard.tryClaimUnique(season, player.getUniqueId(), quest.id(), key);
        });
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onResurrect(EntityResurrectEvent event) {
        if (event.getEntity() instanceof Player player && event.getHand() != null) {
            quests.handleAction(player, QuestType.TOTEM, 1L, (quest, profile) -> true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTame(EntityTameEvent event) {
        if (!(event.getOwner() instanceof Player player)) {
            return;
        }
        String key = "tame:" + event.getEntity().getUniqueId();
        String season = configSupplier.get().season();
        quests.handleAction(player, QuestType.TAME, 1L, (quest, profile) -> {
            if (!FilterMatcher.matchesEntity(quest.filter(), event.getEntityType())) {
                return false;
            }
            return abuseGuard.tryClaimUnique(season, player.getUniqueId(), quest.id(), key);
        });
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreed(EntityBreedEvent event) {
        if (!(event.getBreeder() instanceof Player player)) {
            return;
        }
        String a = event.getFather().getUniqueId().toString();
        String b = event.getMother().getUniqueId().toString();
        String pairKey = a.compareTo(b) < 0 ? a + ":" + b : b + ":" + a;
        String season = configSupplier.get().season();
        quests.handleAction(player, QuestType.BREED, 1L, (quest, profile) -> {
            if (!FilterMatcher.matchesEntity(quest.filter(), event.getEntityType())) {
                return false;
            }
            return abuseGuard.tryClaimUnique(season, player.getUniqueId(), quest.id(), pairKey);
        });
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onShear(PlayerShearEntityEvent event) {
        if (!(event.getEntity() instanceof Sheep sheep)) {
            return;
        }
        Player player = event.getPlayer();
        DyeColor color = sheep.getColor();
        String key = "shear:" + sheep.getUniqueId();
        String season = configSupplier.get().season();
        quests.handleAction(player, QuestType.SHEAR, 1L, (quest, profile) -> {
            if (!FilterMatcher.matchesDye(quest.filter(), color)) {
                return false;
            }
            return abuseGuard.tryClaimUnique(season, player.getUniqueId(), quest.id(), key);
        });
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onInteractEntity(PlayerInteractEntityEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        Player player = event.getPlayer();
        ItemStack hand = player.getInventory().getItemInMainHand();
        Entity entity = event.getRightClicked();
        String season = configSupplier.get().season();

        if (entity instanceof Sheep sheep && hand.getType().name().endsWith("_DYE")) {
            DyeColor before = sheep.getColor();
            tasks.runAtEntityDelayed(sheep, 1L, () -> {
                DyeColor after = sheep.getColor();
                if (after != null && after != before) {
                    String key = "dye:" + sheep.getUniqueId();
                    tasks.runAtEntity(player, () -> quests.handleAction(player, QuestType.DYE, 1L, (quest, profile) -> {
                        if (!FilterMatcher.matchesDye(quest.filter(), after)) {
                            return false;
                        }
                        return abuseGuard.tryClaimUnique(season, player.getUniqueId(), quest.id(), key);
                    }));
                }
            });
        } else if ((entity instanceof Cow || entity instanceof MushroomCow || entity instanceof Goat)
                && hand.getType() == Material.BUCKET) {
            int beforeCount = hand.getAmount();
            String cdKey = "milk:" + player.getUniqueId() + ":" + entity.getUniqueId();
            long cdMs = configSupplier.get().milkCooldownSeconds() * 1000L;
            tasks.runAtEntityDelayed(player, 1L, () -> {
                ItemStack after = player.getInventory().getItemInMainHand();
                if (after.getType() == Material.MILK_BUCKET || after.getAmount() < beforeCount) {
                    if (abuseGuard.checkCooldown(cdKey, cdMs)) {
                        quests.handleAction(player, QuestType.MILK, 1L,
                                (quest, profile) -> FilterMatcher.matchesEntity(quest.filter(), entity.getType()));
                    }
                }
            });
        } else if (entity instanceof ZombieVillager zv && hand.getType() == Material.GOLDEN_APPLE) {
            long now = System.currentTimeMillis();
            cureInitiators.put(zv.getUniqueId(), new TimedOwner(player.getUniqueId(), now + CURE_TTL_MS));
            pruneExpired(now);
        } else if (entity instanceof Piglin piglin && hand.getType() == Material.GOLD_INGOT) {
            long now = System.currentTimeMillis();
            barterInitiators.put(piglin.getUniqueId(), new TimedOwner(player.getUniqueId(), now + BARTER_TTL_MS));
            pruneExpired(now);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTransform(EntityTransformEvent event) {
        if (event.getTransformReason() != EntityTransformEvent.TransformReason.CURED) {
            return;
        }
        TimedOwner initiator = cureInitiators.remove(event.getEntity().getUniqueId());
        if (initiator == null || System.currentTimeMillis() > initiator.expiresAt()) {
            return;
        }
        Player player = Bukkit.getPlayer(initiator.owner());
        if (player == null || !player.isOnline()) {
            return;
        }
        World.Environment env = event.getEntity().getWorld().getEnvironment();
        String key = "cure:" + event.getEntity().getUniqueId();
        String season = configSupplier.get().season();
        tasks.runAtEntity(player, () -> quests.handleAction(player, QuestType.CURE, 1L, (quest, profile) -> {
            if (!FilterMatcher.matchesEnvironment(quest.filter(), env)) {
                return false;
            }
            return abuseGuard.tryClaimUnique(season, player.getUniqueId(), quest.id(), key);
        }));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTrade(PlayerTradeEvent event) {
        if (!(event.getVillager() instanceof Villager villager)) {
            return;
        }
        Villager.Profession profession = villager.getProfession();
        quests.handleAction(event.getPlayer(), QuestType.TRADE, 1L,
                (quest, profile) -> FilterMatcher.matchesProfession(quest.filter(), profession));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBarter(PiglinBarterEvent event) {
        TimedOwner initiator = barterInitiators.remove(event.getEntity().getUniqueId());
        if (initiator == null || System.currentTimeMillis() > initiator.expiresAt()) {
            return;
        }
        Player player = Bukkit.getPlayer(initiator.owner());
        if (player == null || !player.isOnline()) {
            return;
        }
        String key = "barter:" + event.getEntity().getUniqueId();
        String season = configSupplier.get().season();
        tasks.runAtEntity(player, () -> quests.handleAction(player, QuestType.BARTER, 1L,
                (quest, profile) -> abuseGuard.tryClaimUnique(season, player.getUniqueId(), quest.id(), key)));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFish(PlayerFishEvent event) {
        if (event.getState() != PlayerFishEvent.State.CAUGHT_FISH || !(event.getCaught() instanceof Item item)) {
            return;
        }
        Material mat = item.getItemStack().getType();
        quests.handleAction(event.getPlayer(), QuestType.FISH, 1L,
                (quest, profile) -> FilterMatcher.matchesMaterial(quest.filter(), mat));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBucketEmpty(PlayerBucketEmptyEvent event) {
        Material bucket = event.getBucket();
        if (!isFishBucket(bucket)) {
            return;
        }
        String key = "fish_rel:" + event.getBlockClicked().getX() + "," + event.getBlockClicked().getY() + ","
                + event.getBlockClicked().getZ() + ":" + bucket.name();
        String season = configSupplier.get().season();
        quests.handleAction(event.getPlayer(), QuestType.FISH_RELEASE, 1L, (quest, profile) -> {
            if (!FilterMatcher.matchesMaterial(quest.filter(), bucket)) {
                return false;
            }
            return abuseGuard.tryClaimUnique(season, event.getPlayer().getUniqueId(), quest.id(), key);
        });
    }

    private void pruneExpired(long now) {
        if (cureInitiators.size() > 256) {
            cureInitiators.entrySet().removeIf(e -> now > e.getValue().expiresAt());
        }
        if (barterInitiators.size() > 256) {
            barterInitiators.entrySet().removeIf(e -> now > e.getValue().expiresAt());
        }
    }

    private static boolean isFishBucket(Material bucket) {
        return bucket == Material.COD_BUCKET
                || bucket == Material.SALMON_BUCKET
                || bucket == Material.PUFFERFISH_BUCKET
                || bucket == Material.TROPICAL_FISH_BUCKET
                || bucket == Material.AXOLOTL_BUCKET
                || bucket == Material.TADPOLE_BUCKET;
    }

    private record TimedOwner(UUID owner, long expiresAt) {
    }
}
