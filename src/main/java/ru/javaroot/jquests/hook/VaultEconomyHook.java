package ru.javaroot.jquests.hook;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;

public final class VaultEconomyHook implements EconomyHook {

    private final Economy economy;

    private VaultEconomyHook(Economy economy) {
        this.economy = economy;
    }

    public static EconomyHook tryCreate() {
        RegisteredServiceProvider<Economy> provider = Bukkit.getServicesManager().getRegistration(Economy.class);
        if (provider == null || provider.getProvider() == null) {
            return null;
        }
        return new VaultEconomyHook(provider.getProvider());
    }

    @Override
    public void deposit(Player player, double amount) {
        if (player != null && amount > 0.0 && Double.isFinite(amount)) {
            economy.depositPlayer(player, amount);
        }
    }
}
