package ru.javaroot.jquests.platform;

import org.bukkit.Location;
import org.bukkit.entity.Entity;

import java.util.UUID;

public interface TaskRunner {

    void runAsync(Runnable task);

    void runAsyncTimer(Runnable task, long initialSeconds, long periodSeconds);

    void runGlobal(Runnable task);

    void runGlobalTimer(Runnable task, long initialTicks, long periodTicks);

    void runAtLocation(Location location, Runnable task);

    void runAtLocationDelayed(Location location, long delayTicks, Runnable task);

    void runAtEntity(Entity entity, Runnable task);

    void runAtEntity(UUID playerId, Runnable task);

    void runAtEntityDelayed(Entity entity, long delayTicks, Runnable task);

    void cancelAll();
}
