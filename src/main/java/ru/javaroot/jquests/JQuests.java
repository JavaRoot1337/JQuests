package ru.javaroot.jquests;

import org.bukkit.plugin.java.JavaPlugin;

public final class JQuests extends JavaPlugin {

    @Override
    public void onEnable() {
        getLogger().info("JQuests включен");
    }

    @Override
    public void onDisable() {
        getLogger().info("JQuests выключен");
    }
}
