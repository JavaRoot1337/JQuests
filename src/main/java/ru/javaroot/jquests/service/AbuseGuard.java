package ru.javaroot.jquests.service;

import ru.javaroot.jquests.config.MainConfig;
import ru.javaroot.jquests.platform.TaskRunner;
import ru.javaroot.jquests.storage.QuestStorage;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public final class AbuseGuard {

    private final QuestStorage storage;
    private final TaskRunner tasks;
    private final Supplier<MainConfig> configSupplier;
    private final ConcurrentHashMap<String, Set<String>> playerScopes = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Long> cooldowns = new ConcurrentHashMap<>();
    private final Set<String> placedBlocks = ConcurrentHashMap.newKeySet();

    public AbuseGuard(QuestStorage storage, TaskRunner tasks, Supplier<MainConfig> configSupplier) {
        this.storage = storage;
        this.tasks = tasks;
        this.configSupplier = configSupplier;
    }

    public boolean tryClaimUnique(String season, UUID uuid, String scope, String entryKey) {
        return tryClaimUnique(season, uuid, scope, entryKey, 0L);
    }

    public boolean tryClaimUnique(String season, UUID uuid, String scope, String entryKey, long ttlMs) {
        MainConfig config = configSupplier.get();
        String cacheKey = scopeKey(season, uuid, scope);
        Set<String> set = playerScopes.computeIfAbsent(cacheKey, ignored -> ConcurrentHashMap.newKeySet());
        if (!set.add(entryKey)) {
            return false;
        }
        if (config.persistAbuseInStorage()) {
            long expiresAt = ttlMs > 0L ? System.currentTimeMillis() + ttlMs : 0L;
            tasks.runAsync(() -> storage.saveAbuseKey(season, uuid, scope, entryKey, expiresAt));
        }
        return true;
    }

    public boolean isUniqueClaimed(String season, UUID uuid, String scope, String entryKey) {
        Set<String> set = playerScopes.get(scopeKey(season, uuid, scope));
        return set != null && set.contains(entryKey);
    }

    public void loadScopeAsync(String season, UUID uuid, String scope) {
        if (!configSupplier.get().persistAbuseInStorage()) {
            return;
        }
        String cacheKey = scopeKey(season, uuid, scope);
        tasks.runAsync(() -> {
            Set<String> loaded = storage.loadAbuseKeys(season, uuid, scope, System.currentTimeMillis());
            if (!loaded.isEmpty()) {
                playerScopes.computeIfAbsent(cacheKey, ignored -> ConcurrentHashMap.newKeySet()).addAll(loaded);
            }
        });
    }

    public void clearPlayerScope(String season, UUID uuid, String scope) {
        playerScopes.remove(scopeKey(season, uuid, scope));
        tasks.runAsync(() -> storage.clearAbuseScope(season, uuid, scope));
    }

    public void clearAllPlayerScopes(String season, UUID uuid) {
        String prefix = season + ":" + uuid + ":";
        playerScopes.keySet().removeIf(k -> k.startsWith(prefix));
    }

    public void preloadPlacedBlocksAsync() {
        if (!configSupplier.get().trackPlacedBlocks() || !configSupplier.get().persistAbuseInStorage()) {
            return;
        }
        tasks.runAsync(() -> placedBlocks.addAll(storage.loadPlacedBlocks()));
    }

    public boolean checkCooldown(String key, long cooldownMs) {
        if (cooldownMs <= 0L) {
            return true;
        }
        long now = System.currentTimeMillis();
        Long prev = cooldowns.get(key);
        if (prev != null && now < prev) {
            return false;
        }
        cooldowns.put(key, now + cooldownMs);
        return true;
    }

    public void markBlockPlaced(UUID worldId, int x, int y, int z) {
        if (!configSupplier.get().trackPlacedBlocks()) {
            return;
        }
        String key = blockKey(worldId, x, y, z);
        placedBlocks.add(key);
        if (configSupplier.get().persistAbuseInStorage()) {
            long now = System.currentTimeMillis();
            tasks.runAsync(() -> storage.markBlockPlaced(worldId, x, y, z, now));
        }
    }

    public boolean consumePlacedBlock(UUID worldId, int x, int y, int z) {
        if (!configSupplier.get().trackPlacedBlocks()) {
            return false;
        }
        String key = blockKey(worldId, x, y, z);
        boolean mem = placedBlocks.remove(key);
        if (mem && configSupplier.get().persistAbuseInStorage()) {
            tasks.runAsync(() -> storage.consumePlacedBlock(worldId, x, y, z));
        }
        return mem;
    }

    public boolean isBlockPlacedLocal(UUID worldId, int x, int y, int z) {
        return configSupplier.get().trackPlacedBlocks() && placedBlocks.contains(blockKey(worldId, x, y, z));
    }

    public void evictPlayer(UUID uuid) {
        String prefix = ":" + uuid + ":";
        playerScopes.keySet().removeIf(k -> k.contains(prefix));
        cooldowns.keySet().removeIf(k -> k.contains(uuid.toString()));
    }

    public void cleanupExpired() {
        long now = System.currentTimeMillis();
        for (Map.Entry<String, Long> entry : cooldowns.entrySet()) {
            if (entry.getValue() <= now) {
                cooldowns.remove(entry.getKey(), entry.getValue());
            }
        }
        if (configSupplier.get().persistAbuseInStorage()) {
            tasks.runAsync(() -> storage.cleanupExpiredAbuseKeys(now));
        }
    }

    public static String blockKey(UUID worldId, int x, int y, int z) {
        return worldId + ":" + x + "," + y + "," + z;
    }

    private static String scopeKey(String season, UUID uuid, String scope) {
        return season + ":" + uuid + ":" + scope;
    }
}
