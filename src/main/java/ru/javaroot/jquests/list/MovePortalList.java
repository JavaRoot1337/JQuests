package ru.javaroot.jquests.list;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Boat;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Minecart;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerBedEnterEvent;
import org.bukkit.event.player.PlayerBedLeaveEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.vehicle.VehicleMoveEvent;
import org.bukkit.event.world.TimeSkipEvent;
import ru.javaroot.jquests.config.MainConfig;
import ru.javaroot.jquests.model.QuestType;
import ru.javaroot.jquests.platform.TaskRunner;
import ru.javaroot.jquests.service.AbuseGuard;
import ru.javaroot.jquests.service.QuestService;
import ru.javaroot.jquests.tracker.FilterMatcher;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public final class MovePortalList implements Listener {

    private static final long PORTAL_TTL_MS = 5000L;

    private final QuestService quests;
    private final AbuseGuard abuseGuard;
    private final TaskRunner tasks;
    private final Supplier<MainConfig> configSupplier;
    private final ConcurrentHashMap<UUID, Double> rideBuffers = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<UUID, Double> glideBuffers = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<UUID, PendingPortal> pendingPortals = new ConcurrentHashMap<>();
    private final Set<UUID> sleepingPlayers = ConcurrentHashMap.newKeySet();

    public MovePortalList(QuestService quests, AbuseGuard abuseGuard, TaskRunner tasks,
                          Supplier<MainConfig> configSupplier) {
        this.quests = quests;
        this.abuseGuard = abuseGuard;
        this.tasks = tasks;
        this.configSupplier = configSupplier;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        if (!event.hasChangedBlock()) {
            return;
        }
        Player player = event.getPlayer();
        if (!quests.canTrackPlayer(player)) {
            return;
        }
        Location from = event.getFrom();
        Location to = event.getTo();
        if (to == null || from.getWorld() != to.getWorld()) {
            return;
        }
        MainConfig config = configSupplier.get();

        if (player.isGliding()) {
            double dist = horizontalDist(from, to);
            if (dist > 0.0 && dist <= config.maxMoveStepBlocks()) {
                double total = glideBuffers.merge(player.getUniqueId(), dist, Double::sum);
                double threshold = config.moveFlushDistance();
                if (total >= threshold) {
                    long whole = (long) Math.floor(total);
                    glideBuffers.put(player.getUniqueId(), total - whole);
                    World.Environment env = to.getWorld().getEnvironment();
                    quests.handleAction(player, QuestType.GLIDE, whole,
                            (quest, profile) -> FilterMatcher.matchesEnvironment(quest.filter(), env));
                }
            }
        }

        if (quests.hasActiveType(player, QuestType.BIOME)) {
            String biomeKey = to.getBlock().getBiome().key().asString();
            World.Environment env = to.getWorld().getEnvironment();
            boolean isSurface = env == World.Environment.NORMAL && to.getBlockY() >= to.getWorld().getSeaLevel() - 6;
            String season = config.season();
            quests.handleAction(player, QuestType.BIOME, 1L, (quest, profile) -> {
                if (!FilterMatcher.matchesBiomeScope(quest.filter(), env, isSurface)) {
                    return false;
                }
                return abuseGuard.tryClaimUnique(season, player.getUniqueId(), quest.id(), biomeKey);
            });
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onVehicleMove(VehicleMoveEvent event) {
        boolean isBoat = event.getVehicle() instanceof Boat;
        boolean isMinecart = event.getVehicle() instanceof Minecart;
        if (!isBoat && !isMinecart) {
            return;
        }
        Location from = event.getFrom();
        Location to = event.getTo();
        if (from.getWorld() != to.getWorld()) {
            return;
        }
        double dist = horizontalDist(from, to);
        MainConfig config = configSupplier.get();
        if (dist <= 0.0 || dist > config.maxMoveStepBlocks()) {
            return;
        }
        double threshold = config.moveFlushDistance();
        for (Entity passenger : event.getVehicle().getPassengers()) {
            if (!(passenger instanceof Player player) || !quests.canTrackPlayer(player)) {
                continue;
            }
            double total = rideBuffers.merge(player.getUniqueId(), dist, Double::sum);
            if (total >= threshold) {
                long whole = (long) Math.floor(total);
                rideBuffers.put(player.getUniqueId(), total - whole);
                quests.handleAction(player, QuestType.RIDE, whole,
                        (quest, profile) -> FilterMatcher.matchesVehicle(quest.filter(), isBoat, isMinecart));
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBedEnter(PlayerBedEnterEvent event) {
        if (event.getBedEnterResult() == PlayerBedEnterEvent.BedEnterResult.OK
                && event.getPlayer().getWorld().getEnvironment() == World.Environment.NORMAL) {
            sleepingPlayers.add(event.getPlayer().getUniqueId());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onBedLeave(PlayerBedLeaveEvent event) {
        sleepingPlayers.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTimeSkip(TimeSkipEvent event) {
        if (event.getSkipReason() != TimeSkipEvent.SkipReason.NIGHT_SKIP) {
            return;
        }
        World world = event.getWorld();
        if (world.getEnvironment() != World.Environment.NORMAL) {
            return;
        }
        String dayKey = "day:" + world.getUID() + ":" + (world.getFullTime() / 24000L);
        String season = configSupplier.get().season();
        for (UUID uuid : sleepingPlayers) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null && player.isOnline() && player.getWorld().equals(world)) {
                tasks.runAtEntity(player, () -> quests.handleAction(player, QuestType.SLEEP, 1L,
                        (quest, profile) -> abuseGuard.tryClaimUnique(season, uuid, quest.id(), dayKey)));
            }
        }
        sleepingPlayers.clear();
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPortal(PlayerPortalEvent event) {
        Location from = event.getFrom();
        if (from.getWorld() == null) {
            return;
        }
        String portalKey = from.getWorld().getUID() + ":" + (from.getBlockX() / 8) + "," + (from.getBlockZ() / 8);
        pendingPortals.put(event.getPlayer().getUniqueId(),
                new PendingPortal(from.getWorld().getEnvironment(), portalKey, System.currentTimeMillis() + PORTAL_TTL_MS));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onChangedWorld(PlayerChangedWorldEvent event) {
        Player player = event.getPlayer();
        PendingPortal pending = pendingPortals.remove(player.getUniqueId());
        if (pending == null || System.currentTimeMillis() > pending.expiresAt()) {
            return;
        }
        World.Environment from = pending.fromEnv();
        World.Environment to = player.getWorld().getEnvironment();
        long cdMs = configSupplier.get().portalCooldownSeconds() * 1000L;
        if (!abuseGuard.checkCooldown("portal:" + player.getUniqueId() + ":" + pending.portalKey(), cdMs)) {
            return;
        }
        quests.handleAction(player, QuestType.PORTAL, 1L,
                (quest, profile) -> FilterMatcher.matchesPortalDirection(quest.filter(), from, to));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        rideBuffers.remove(uuid);
        glideBuffers.remove(uuid);
        pendingPortals.remove(uuid);
        sleepingPlayers.remove(uuid);
    }

    private static double horizontalDist(Location from, Location to) {
        double dx = to.getX() - from.getX();
        double dz = to.getZ() - from.getZ();
        return Math.sqrt(dx * dx + dz * dz);
    }

    private record PendingPortal(World.Environment fromEnv, String portalKey, long expiresAt) {
    }
}
