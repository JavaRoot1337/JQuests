package ru.javaroot.jquests.list;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import ru.javaroot.jquests.config.MainConfig;
import ru.javaroot.jquests.config.MessageBundle;
import ru.javaroot.jquests.gui.MenuNavigator;
import ru.javaroot.jquests.platform.TaskRunner;
import ru.javaroot.jquests.service.AbuseGuard;
import ru.javaroot.jquests.service.BossBarService;
import ru.javaroot.jquests.service.ProfileService;
import ru.javaroot.jquests.service.QuestService;
import ru.javaroot.jquests.service.RewardService;
import ru.javaroot.jquests.service.TestModeService;
import ru.javaroot.jquests.update.UpdateChecker;

import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

public final class SessionList implements Listener {

    private final ProfileService profiles;
    private final RewardService rewards;
    private final BossBarService bossBars;
    private final QuestService quests;
    private final TestModeService testMode;
    private final AbuseGuard abuseGuard;
    private final MenuNavigator menus;
    private final TaskRunner tasks;
    private final UpdateChecker updateChecker;
    private final Supplier<MainConfig> configSupplier;
    private final Supplier<MessageBundle> messagesSupplier;

    public SessionList(ProfileService profiles, RewardService rewards, BossBarService bossBars,
                       QuestService quests, TestModeService testMode, AbuseGuard abuseGuard,
                       MenuNavigator menus, TaskRunner tasks, UpdateChecker updateChecker,
                       Supplier<MainConfig> configSupplier, Supplier<MessageBundle> messagesSupplier) {
        this.profiles = profiles;
        this.rewards = rewards;
        this.bossBars = bossBars;
        this.quests = quests;
        this.testMode = testMode;
        this.abuseGuard = abuseGuard;
        this.menus = menus;
        this.tasks = tasks;
        this.updateChecker = updateChecker;
        this.configSupplier = configSupplier;
        this.messagesSupplier = messagesSupplier;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        if (event.getLoginResult() != AsyncPlayerPreLoginEvent.Result.ALLOWED) {
            return;
        }
        profiles.loadAsync(event.getUniqueId(), event.getName());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();
        if (profiles.getLoaded(uuid) == null) {
            profiles.loadAsync(uuid, player.getName());
        }
        rewards.refreshPendingCount(uuid);
        if (configSupplier.get().notifyPendingOnJoin()) {
            tasks.runAtEntityDelayed(player, 40L, () -> {
                int pending = rewards.cachedPendingCount(uuid);
                if (pending > 0 && player.isOnline()) {
                    player.sendMessage(messagesSupplier.get().component(
                            "rewards.pending-join",
                            Map.of("count", String.valueOf(pending))
                    ));
                }
            });
        }
        updateChecker.notifyAdminOnJoin(player);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        menus.closeIfCustom(event.getPlayer());
        bossBars.evict(uuid);
        rewards.evict(uuid);
        quests.evict(uuid);
        testMode.evict(uuid);
        abuseGuard.evictPlayer(uuid);
        updateChecker.evict(uuid);
        profiles.saveAndEvict(uuid);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(PlayerDeathEvent event) {
        menus.closeIfCustom(event.getEntity());
    }
}
