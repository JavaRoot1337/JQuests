package ru.javaroot.jquests.gui;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import ru.javaroot.jquests.config.MainConfig;
import ru.javaroot.jquests.config.MessageBundle;
import ru.javaroot.jquests.model.PlayerProfile;
import ru.javaroot.jquests.platform.ItemBuilder;
import ru.javaroot.jquests.service.BossBarService;

import java.util.List;
import java.util.Map;

public final class SettingsMenu extends SafeMenu {

    private final MenuNavigator navigator;
    private final PlayerProfile profile;
    private final MessageBundle messages;
    private final BossBarService bossBars;

    public SettingsMenu(MenuNavigator navigator, PlayerProfile profile, MainConfig config,
                        MessageBundle messages, BossBarService bossBars) {
        super(27, messages.raw("gui.settings.title"));
        this.navigator = navigator;
        this.profile = profile;
        this.messages = messages;
        this.bossBars = bossBars;
        fillBorder(config.fillerMaterial());

        inventory.setItem(10, toggleItem(Material.ENDER_EYE, "gui.settings.bossbar-name", profile.bossbarEnabled()));
        inventory.setItem(12, toggleItem(Material.NAME_TAG, "gui.settings.actionbar-name", profile.actionbarEnabled()));
        inventory.setItem(14, toggleItem(Material.NOTE_BLOCK, "gui.settings.sounds-name", profile.soundsEnabled()));
        inventory.setItem(16, toggleItem(Material.COMPASS, "gui.settings.auto-name", profile.autoTrackEnabled()));
        inventory.setItem(18, ItemBuilder.menuItem(Material.ARROW, messages.raw("gui.back"), List.of(), Map.of(), false));
        inventory.setItem(26, ItemBuilder.menuItem(Material.BARRIER, messages.raw("gui.close"), List.of(), Map.of(), false));
    }

    private ItemStack toggleItem(Material mat, String key, boolean on) {
        String state = on ? messages.raw("gui.settings.on") : messages.raw("gui.settings.off");
        return ItemBuilder.menuItem(mat, messages.raw(key), List.of(), Map.of("state", state), on);
    }

    @Override
    public void handleClick(InventoryClickEvent event, Player player) {
        int slot = event.getRawSlot();
        if (slot == 10) {
            boolean next = !profile.bossbarEnabled();
            profile.setBossbarEnabled(next);
            if (!next) {
                bossBars.hide(player);
            }
            navigator.playClick(player, profile);
            navigator.openSettings(player);
        } else if (slot == 12) {
            profile.setActionbarEnabled(!profile.actionbarEnabled());
            navigator.playClick(player, profile);
            navigator.openSettings(player);
        } else if (slot == 14) {
            profile.setSoundsEnabled(!profile.soundsEnabled());
            navigator.playClick(player, profile);
            navigator.openSettings(player);
        } else if (slot == 16) {
            profile.setAutoTrackEnabled(!profile.autoTrackEnabled());
            navigator.playClick(player, profile);
            navigator.openSettings(player);
        } else if (slot == 18) {
            navigator.playClick(player, profile);
            navigator.openStages(player);
        } else if (slot == 26) {
            navigator.playClick(player, profile);
            player.closeInventory();
        }
    }
}
