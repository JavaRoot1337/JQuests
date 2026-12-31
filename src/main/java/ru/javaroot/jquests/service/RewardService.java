package ru.javaroot.jquests.service;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import ru.javaroot.jquests.config.MainConfig;
import ru.javaroot.jquests.config.MessageBundle;
import ru.javaroot.jquests.model.PendingReward;
import ru.javaroot.jquests.model.PlayerProfile;
import ru.javaroot.jquests.model.RewardEntry;
import ru.javaroot.jquests.platform.ItemBuilder;
import ru.javaroot.jquests.platform.ItemNames;
import ru.javaroot.jquests.platform.SoundPlayer;
import ru.javaroot.jquests.platform.TaskRunner;
import ru.javaroot.jquests.platform.TextFormatter;
import ru.javaroot.jquests.storage.QuestStorage;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;

public final class RewardService {

    private final QuestStorage storage;
    private final TaskRunner tasks;
    private final ActionRunner actionRunner;
    private final Supplier<MainConfig> configSupplier;
    private final Supplier<MessageBundle> messagesSupplier;
    private final ConcurrentHashMap<UUID, AtomicBoolean> claimLocks = new ConcurrentHashMap<>();
    private final Set<Long> inFlightIds = ConcurrentHashMap.newKeySet();
    private final ConcurrentHashMap<UUID, Integer> pendingCounts = new ConcurrentHashMap<>();

    public RewardService(QuestStorage storage, TaskRunner tasks, ActionRunner actionRunner,
                         Supplier<MainConfig> configSupplier, Supplier<MessageBundle> messagesSupplier) {
        this.storage = storage;
        this.tasks = tasks;
        this.actionRunner = actionRunner;
        this.configSupplier = configSupplier;
        this.messagesSupplier = messagesSupplier;
    }

    public int cachedPendingCount(UUID uuid) {
        return pendingCounts.getOrDefault(uuid, 0);
    }

    public void refreshPendingCount(UUID uuid) {
        String season = configSupplier.get().season();
        tasks.runAsync(() -> pendingCounts.put(uuid, storage.countPendingRewards(season, uuid)));
    }

    public void evict(UUID uuid) {
        pendingCounts.remove(uuid);
        claimLocks.remove(uuid);
    }

    public void grantOnce(PlayerProfile profile, String rewardId, List<RewardEntry> entries, List<String> actions,
                          Map<String, String> placeholders) {
        if (profile.hasClaimedReward(rewardId)) {
            return;
        }
        MainConfig config = configSupplier.get();
        String season = config.season();
        UUID uuid = profile.uuid();
        tasks.runAsync(() -> {
            if (!storage.tryClaimReward(season, uuid, rewardId, System.currentTimeMillis())) {
                profile.addClaimedReward(rewardId);
                return;
            }
            profile.addClaimedReward(rewardId);
            Player online = Bukkit.getPlayer(uuid);
            if (online != null && online.isOnline()) {
                actionRunner.execute(online, actions, placeholders);
            }
            if (entries == null || entries.isEmpty()) {
                return;
            }
            if (!config.autoDeliverRewards() || online == null || !online.isOnline()) {
                int added = 0;
                for (RewardEntry entry : entries) {
                    if (storage.enqueuePendingReward(season, uuid, rewardId, entry, System.currentTimeMillis()) >= 0) {
                        added++;
                    }
                }
                int finalAdded = added;
                pendingCounts.merge(uuid, finalAdded, Integer::sum);
                if (online != null && online.isOnline() && finalAdded > 0) {
                    tasks.runAtEntity(online, () -> online.sendMessage(
                            messagesSupplier.get().component("rewards.queued", Map.of("count", String.valueOf(finalAdded)))
                    ));
                }
                return;
            }
            tasks.runAtEntity(online, () -> deliverOrQueue(online, season, rewardId, entries));
        });
    }

    public void forceEnqueue(UUID uuid, String rewardId, List<RewardEntry> entries, Runnable onDone) {
        String season = configSupplier.get().season();
        tasks.runAsync(() -> {
            int added = 0;
            for (RewardEntry entry : entries) {
                if (storage.enqueuePendingReward(season, uuid, rewardId, entry, System.currentTimeMillis()) >= 0) {
                    added++;
                }
            }
            pendingCounts.merge(uuid, added, Integer::sum);
            if (onDone != null) {
                onDone.run();
            }
        });
    }

    private void deliverOrQueue(Player player, String season, String rewardId, List<RewardEntry> entries) {
        List<RewardEntry> leftovers = new ArrayList<>();
        Component summary = Component.empty();
        int deliveredEntries = 0;
        for (RewardEntry entry : entries) {
            int remaining = addToInventory(player, entry);
            int delivered = entry.amount() - remaining;
            if (delivered > 0) {
                if (deliveredEntries > 0) {
                    summary = summary.append(Component.text(", ", NamedTextColor.GRAY));
                }
                summary = summary.append(ItemNames.material(entry.material()).color(NamedTextColor.WHITE))
                        .append(Component.text(" x" + delivered, NamedTextColor.WHITE));
                deliveredEntries++;
            }
            if (remaining > 0) {
                leftovers.add(new RewardEntry(entry.material(), remaining, entry.meta()));
            }
        }
        MessageBundle messages = messagesSupplier.get();
        if (deliveredEntries > 0) {
            String prefix = messages.raw("rewards.delivered", "&7Награда выдана: &f%items%").split("%items%")[0];
            player.sendMessage(TextFormatter.format(prefix).append(summary));
        }
        if (!leftovers.isEmpty()) {
            UUID uuid = player.getUniqueId();
            int count = leftovers.size();
            tasks.runAsync(() -> {
                for (RewardEntry leftover : leftovers) {
                    storage.enqueuePendingReward(season, uuid, rewardId, leftover, System.currentTimeMillis());
                }
                pendingCounts.merge(uuid, count, Integer::sum);
            });
            player.sendMessage(messages.component("rewards.queued", Map.of("count", String.valueOf(count))));
        }
    }

    public void claimSingle(Player player, PendingReward reward, Runnable afterClaim) {
        UUID uuid = player.getUniqueId();
        MessageBundle messages = messagesSupplier.get();
        AtomicBoolean lock = claimLocks.computeIfAbsent(uuid, ignored -> new AtomicBoolean(false));
        if (!lock.compareAndSet(false, true)) {
            player.sendMessage(messages.component("rewards.busy"));
            return;
        }
        if (!inFlightIds.add(reward.id())) {
            lock.set(false);
            player.sendMessage(messages.component("rewards.busy"));
            return;
        }
        tasks.runAtEntity(player, () -> {
            boolean asyncScheduled = false;
            try {
                int remaining = addToInventory(player, new RewardEntry(reward.material(), reward.amount(), reward.meta()));
                int given = reward.amount() - remaining;
                if (given <= 0) {
                    player.sendMessage(messages.component("rewards.inventory-full"));
                    SoundPlayer.play(player, configSupplier.get().sound("error"));
                    return;
                }
                asyncScheduled = true;
                tasks.runAsync(() -> {
                    try {
                        if (remaining <= 0) {
                            storage.deletePendingReward(reward.id());
                            pendingCounts.computeIfPresent(uuid, (k, v) -> Math.max(0, v - 1));
                        } else {
                            storage.updatePendingRewardAmount(reward.id(), remaining);
                        }
                    } finally {
                        inFlightIds.remove(reward.id());
                        lock.set(false);
                    }
                    tasks.runAtEntity(player, () -> {
                        String rawClaimed = messages.raw("rewards.claimed-one", "&#6DD17AПолучено: &f%item% x%amount%");
                        String[] parts = rawClaimed.split("%item%", 2);
                        Component msg = TextFormatter.format(parts[0])
                                .append(ItemNames.material(reward.material()).color(NamedTextColor.WHITE));
                        if (parts.length > 1) {
                            msg = msg.append(TextFormatter.format(parts[1], Map.of("amount", String.valueOf(given))));
                        }
                        player.sendMessage(msg);
                        SoundPlayer.play(player, configSupplier.get().sound("reward-claim"));
                        if (afterClaim != null) {
                            afterClaim.run();
                        }
                    });
                });
            } finally {
                if (!asyncScheduled) {
                    inFlightIds.remove(reward.id());
                    lock.set(false);
                }
            }
        });
    }

    public void claimAll(Player player, List<PendingReward> pending, Runnable afterClaim) {
        UUID uuid = player.getUniqueId();
        MessageBundle messages = messagesSupplier.get();
        if (pending.isEmpty()) {
            player.sendMessage(messages.component("rewards.queue-empty"));
            return;
        }
        AtomicBoolean lock = claimLocks.computeIfAbsent(uuid, ignored -> new AtomicBoolean(false));
        if (!lock.compareAndSet(false, true)) {
            player.sendMessage(messages.component("rewards.busy"));
            return;
        }
        int limit = configSupplier.get().maxClaimBatch();
        tasks.runAtEntity(player, () -> {
            List<Long> toDelete = new ArrayList<>();
            List<PendingReward> toUpdate = new ArrayList<>();
            List<Long> claimedIds = new ArrayList<>();
            int claimedCount = 0;
            int processed = 0;
            boolean asyncScheduled = false;
            try {
                for (PendingReward reward : pending) {
                    if (processed >= limit) {
                        break;
                    }
                    if (!inFlightIds.add(reward.id())) {
                        continue;
                    }
                    processed++;
                    int remaining = addToInventory(player, new RewardEntry(reward.material(), reward.amount(), reward.meta()));
                    int given = reward.amount() - remaining;
                    if (given <= 0) {
                        inFlightIds.remove(reward.id());
                        break;
                    }
                    claimedIds.add(reward.id());
                    claimedCount++;
                    if (remaining <= 0) {
                        toDelete.add(reward.id());
                    } else {
                        toUpdate.add(new PendingReward(reward.id(), reward.season(), reward.rewardId(),
                                reward.material(), remaining, reward.meta(), reward.createdAt()));
                    }
                }
                int finalClaimed = claimedCount;
                String season = configSupplier.get().season();
                asyncScheduled = true;
                tasks.runAsync(() -> {
                    int left;
                    try {
                        for (long id : toDelete) {
                            storage.deletePendingReward(id);
                        }
                        for (PendingReward upd : toUpdate) {
                            storage.updatePendingRewardAmount(upd.id(), upd.amount());
                        }
                        left = storage.countPendingRewards(season, uuid);
                        pendingCounts.put(uuid, left);
                    } finally {
                        for (long id : claimedIds) {
                            inFlightIds.remove(id);
                        }
                        lock.set(false);
                    }
                    tasks.runAtEntity(player, () -> {
                        if (finalClaimed == 0) {
                            player.sendMessage(messages.component("rewards.inventory-full"));
                            SoundPlayer.play(player, configSupplier.get().sound("error"));
                        } else {
                            player.sendMessage(messages.component("rewards.claimed-batch", Map.of(
                                    "count", String.valueOf(finalClaimed),
                                    "left", String.valueOf(left)
                            )));
                            SoundPlayer.play(player, configSupplier.get().sound("reward-claim"));
                        }
                        if (afterClaim != null) {
                            afterClaim.run();
                        }
                    });
                });
            } finally {
                if (!asyncScheduled) {
                    for (long id : claimedIds) {
                        inFlightIds.remove(id);
                    }
                    lock.set(false);
                }
            }
        });
    }

    public static int addToInventory(Player player, RewardEntry entry) {
        List<ItemStack> stacks = ItemBuilder.splitStacks(entry.material(), entry.amount(), entry.meta());
        int leftover = 0;
        for (ItemStack stack : stacks) {
            Map<Integer, ItemStack> overflow = player.getInventory().addItem(stack);
            for (ItemStack rem : overflow.values()) {
                leftover += rem.getAmount();
            }
        }
        return leftover;
    }
}
