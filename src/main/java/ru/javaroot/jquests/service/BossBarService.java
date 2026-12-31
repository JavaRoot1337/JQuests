package ru.javaroot.jquests.service;

import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import ru.javaroot.jquests.config.MainConfig;
import ru.javaroot.jquests.config.MessageBundle;
import ru.javaroot.jquests.model.PlayerProfile;
import ru.javaroot.jquests.model.Quest;
import ru.javaroot.jquests.platform.TextFormatter;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public final class BossBarService {

    private final Supplier<MainConfig> configSupplier;
    private final Supplier<MessageBundle> messagesSupplier;
    private final ConcurrentHashMap<UUID, BarState> activeBars = new ConcurrentHashMap<>();

    public BossBarService(Supplier<MainConfig> configSupplier, Supplier<MessageBundle> messagesSupplier) {
        this.configSupplier = configSupplier;
        this.messagesSupplier = messagesSupplier;
    }

    public void showOrUpdate(Player player, PlayerProfile profile, Quest quest, long current, boolean force) {
        MainConfig config = configSupplier.get();
        if (!config.bossbarEnabled() || !profile.bossbarEnabled()) {
            hide(player);
            return;
        }
        UUID uuid = player.getUniqueId();
        long now = System.currentTimeMillis();
        BarState state = activeBars.get(uuid);
        if (state != null && !force && (now - state.lastUpdateMs) < config.bossbarThrottleMs()
                && quest.id().equals(state.questId)) {
            return;
        }
        float ratio = quest.target() <= 0 ? 1.0f : (float) Math.min(1.0, Math.max(0.0, (double) current / (double) quest.target()));
        String percent = String.format(Locale.ROOT, "%.0f", ratio * 100.0f);
        Component title = TextFormatter.format(messagesSupplier.get().raw("bossbar.title"), Map.of(
                "stage", String.valueOf(quest.stageNumber()),
                "order", String.format("%02d", quest.order()),
                "id", quest.id(),
                "title", quest.title(),
                "progress", String.valueOf(Math.min(current, quest.target())),
                "target", String.valueOf(quest.target()),
                "percent", percent
        ));
        if (state == null) {
            BossBar bar = BossBar.bossBar(title, ratio, config.bossbarColor(), config.bossbarOverlay());
            player.showBossBar(bar);
            activeBars.put(uuid, new BarState(bar, quest.id(), now));
        } else {
            state.bar.name(title);
            state.bar.progress(ratio);
            state.bar.color(config.bossbarColor());
            state.bar.overlay(config.bossbarOverlay());
            state.questId = quest.id();
            state.lastUpdateMs = now;
        }
    }

    public void hide(Player player) {
        BarState state = activeBars.remove(player.getUniqueId());
        if (state != null) {
            player.hideBossBar(state.bar);
        }
    }

    public void evict(UUID uuid) {
        Player player = Bukkit.getPlayer(uuid);
        BarState state = activeBars.remove(uuid);
        if (state != null && player != null && player.isOnline()) {
            player.hideBossBar(state.bar);
        }
    }

    public void cleanupIdle() {
        int hideSeconds = configSupplier.get().bossbarAutoHideSeconds();
        if (hideSeconds <= 0) {
            return;
        }
        long cutoff = System.currentTimeMillis() - hideSeconds * 1000L;
        for (Map.Entry<UUID, BarState> entry : activeBars.entrySet()) {
            if (entry.getValue().lastUpdateMs <= cutoff) {
                evict(entry.getKey());
            }
        }
    }

    public void hideAll() {
        for (UUID uuid : activeBars.keySet()) {
            evict(uuid);
        }
    }

    private static final class BarState {
        final BossBar bar;
        String questId;
        long lastUpdateMs;

        BarState(BossBar bar, String questId, long lastUpdateMs) {
            this.bar = bar;
            this.questId = questId;
            this.lastUpdateMs = lastUpdateMs;
        }
    }
}
