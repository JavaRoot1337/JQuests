package ru.javaroot.jquests.platform;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.concurrent.TimeUnit;
import java.util.UUID;

public final class PaperTaskRunner implements TaskRunner {

    private final JavaPlugin core;

    public PaperTaskRunner(JavaPlugin core) {
        this.core = core;
    }

    @Override
    public void runAsync(Runnable task) {
        Bukkit.getAsyncScheduler().runNow(core, scheduled -> task.run());
    }

    @Override
    public void runAsyncTimer(Runnable task, long initialSeconds, long periodSeconds) {
        Bukkit.getAsyncScheduler().runAtFixedRate(
                core,
                scheduled -> task.run(),
                Math.max(1L, initialSeconds),
                Math.max(1L, periodSeconds),
                TimeUnit.SECONDS
        );
    }

    @Override
    public void runGlobal(Runnable task) {
        Bukkit.getGlobalRegionScheduler().run(core, scheduled -> task.run());
    }

    @Override
    public void runGlobalTimer(Runnable task, long initialTicks, long periodTicks) {
        Bukkit.getGlobalRegionScheduler().runAtFixedRate(
                core,
                scheduled -> task.run(),
                Math.max(1L, initialTicks),
                Math.max(1L, periodTicks)
        );
    }

    @Override
    public void runAtLocation(Location location, Runnable task) {
        if (location == null || location.getWorld() == null) {
            return;
        }
        Bukkit.getRegionScheduler().run(core, location, scheduled -> task.run());
    }

    @Override
    public void runAtLocationDelayed(Location location, long delayTicks, Runnable task) {
        if (location == null || location.getWorld() == null) {
            return;
        }
        Bukkit.getRegionScheduler().runDelayed(core, location, scheduled -> task.run(), Math.max(1L, delayTicks));
    }

    @Override
    public void runAtEntity(Entity entity, Runnable task) {
        if (entity == null || !entity.isValid()) {
            return;
        }
        entity.getScheduler().run(core, scheduled -> task.run(), null);
    }

    @Override
    public void runAtEntity(UUID playerId, Runnable task) {
        Player player = Bukkit.getPlayer(playerId);
        if (player == null || !player.isOnline()) {
            return;
        }
        player.getScheduler().run(core, scheduled -> task.run(), null);
    }

    @Override
    public void runAtEntityDelayed(Entity entity, long delayTicks, Runnable task) {
        if (entity == null || !entity.isValid()) {
            return;
        }
        entity.getScheduler().runDelayed(core, scheduled -> task.run(), null, Math.max(1L, delayTicks));
    }

    @Override
    public void cancelAll() {
        Bukkit.getAsyncScheduler().cancelTasks(core);
        Bukkit.getGlobalRegionScheduler().cancelTasks(core);
    }
}
