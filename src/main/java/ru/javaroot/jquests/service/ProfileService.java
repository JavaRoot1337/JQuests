package ru.javaroot.jquests.service;

import ru.javaroot.jquests.config.MainConfig;
import ru.javaroot.jquests.model.PlayerProfile;
import ru.javaroot.jquests.platform.TaskRunner;
import ru.javaroot.jquests.storage.QuestStorage;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class ProfileService {

    private final QuestStorage storage;
    private final TaskRunner tasks;
    private final Supplier<MainConfig> configSupplier;
    private final Logger logger;
    private final ConcurrentHashMap<UUID, PlayerProfile> profiles = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<UUID, CompletableFuture<Void>> pendingSaves = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<UUID, CompletableFuture<PlayerProfile>> pendingLoads = new ConcurrentHashMap<>();

    public ProfileService(QuestStorage storage, TaskRunner tasks, Supplier<MainConfig> configSupplier, Logger logger) {
        this.storage = storage;
        this.tasks = tasks;
        this.configSupplier = configSupplier;
        this.logger = logger;
    }

    public PlayerProfile get(UUID uuid) {
        return profiles.get(uuid);
    }

    public PlayerProfile getLoaded(UUID uuid) {
        PlayerProfile profile = profiles.get(uuid);
        return (profile != null && profile.isLoaded()) ? profile : null;
    }

    public Collection<PlayerProfile> cachedProfiles() {
        return profiles.values();
    }

    public int cachedCount() {
        return profiles.size();
    }

    public CompletableFuture<PlayerProfile> loadAsync(UUID uuid, String name) {
        PlayerProfile existing = profiles.get(uuid);
        if (existing != null && existing.isLoaded()) {
            if (name != null && !name.isBlank()) {
                existing.setName(name);
            }
            return CompletableFuture.completedFuture(existing);
        }
        return pendingLoads.computeIfAbsent(uuid, ignored -> {
            String season = configSupplier.get().season();
            CompletableFuture<Void> prevSave = pendingSaves.get(uuid);
            CompletableFuture<Void> gate = prevSave == null ? CompletableFuture.completedFuture(null) : prevSave;
            CompletableFuture<PlayerProfile> result = new CompletableFuture<>();
            gate.whenComplete((v, err) -> tasks.runAsync(() -> {
                try {
                    PlayerProfile loaded = storage.loadProfile(uuid, name, season);
                    if (name != null && !name.isBlank()) {
                        loaded.setName(name);
                    }
                    if (loaded.isLoaded()) {
                        profiles.put(uuid, loaded);
                    }
                    result.complete(loaded);
                } catch (Throwable ex) {
                    logger.log(Level.WARNING, "Ошибка загрузки профиля " + uuid, ex);
                    result.completeExceptionally(ex);
                } finally {
                    pendingLoads.remove(uuid, result);
                }
            }));
            return result;
        });
    }

    public void saveAndEvict(UUID uuid) {
        PlayerProfile profile = profiles.remove(uuid);
        if (profile == null) {
            return;
        }
        CompletableFuture<Void> future = new CompletableFuture<>();
        pendingSaves.put(uuid, future);
        tasks.runAsync(() -> {
            try {
                storage.saveProfile(profile);
            } finally {
                future.complete(null);
                pendingSaves.remove(uuid, future);
            }
        });
    }

    public void saveDirtyAsync() {
        for (PlayerProfile profile : profiles.values()) {
            if (profile.isLoaded() && profile.isDirty()) {
                tasks.runAsync(() -> storage.saveProfile(profile));
            }
        }
    }

    public void flushSync(long timeoutSeconds) {
        List<PlayerProfile> snapshot = new ArrayList<>(profiles.values());
        CompletableFuture<Void> flushAll = CompletableFuture.runAsync(() -> {
            for (PlayerProfile profile : snapshot) {
                if (profile.isLoaded() && profile.isDirty()) {
                    storage.saveProfile(profile);
                }
            }
        });
        try {
            flushAll.get(Math.max(1L, timeoutSeconds), TimeUnit.SECONDS);
        } catch (Exception ex) {
            logger.log(Level.WARNING, "Таймаут сохранения профилей при остановке", ex);
        }
    }

    public void reloadSeason(String newSeason) {
        flushSync(5L);
        profiles.clear();
    }
}
