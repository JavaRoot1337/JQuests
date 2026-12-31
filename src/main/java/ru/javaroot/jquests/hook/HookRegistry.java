package ru.javaroot.jquests.hook;

import org.bukkit.Bukkit;
import org.bukkit.plugin.PluginManager;
import ru.javaroot.jquests.config.MainConfig;
import ru.javaroot.jquests.model.QuestPack;
import ru.javaroot.jquests.service.LeaderboardService;
import ru.javaroot.jquests.service.ProfileService;
import ru.javaroot.jquests.service.RewardService;

import java.util.function.Supplier;
import java.util.logging.Logger;

public final class HookRegistry {

    private EconomyHook economy;
    private JQuestsPapiExpansion papi;

    public EconomyHook initEconomy(Logger logger) {
        if (Bukkit.getPluginManager().isPluginEnabled("Vault")) {
            economy = VaultEconomyHook.tryCreate();
            if (economy != null) {
                logger.info("Хук Vault подключён");
            }
        }
        return economy;
    }

    public void initPlaceholders(String version, Logger logger, ProfileService profiles, RewardService rewards,
                                 LeaderboardService leaderboard, Supplier<MainConfig> configSupplier,
                                 Supplier<QuestPack> packSupplier) {
        PluginManager pm = Bukkit.getPluginManager();
        if (pm.isPluginEnabled("PlaceholderAPI")) {
            papi = new JQuestsPapiExpansion(version, profiles, rewards, leaderboard, configSupplier, packSupplier);
            if (papi.register()) {
                logger.info("Хук PlaceholderAPI подключён");
            } else {
                papi = null;
            }
        }
    }

    public EconomyHook economy() {
        return economy;
    }

    public void unregister() {
        if (papi != null) {
            papi.unregister();
            papi = null;
        }
    }
}
