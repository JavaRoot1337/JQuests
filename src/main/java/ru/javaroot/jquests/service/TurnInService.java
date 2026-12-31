package ru.javaroot.jquests.service;

import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import ru.javaroot.jquests.model.PlayerProfile;
import ru.javaroot.jquests.model.Quest;
import ru.javaroot.jquests.model.QuestFilter;
import ru.javaroot.jquests.model.Stage;

public final class TurnInService {

    private final QuestService questService;

    public TurnInService(QuestService questService) {
        this.questService = questService;
    }

    public int countMatching(Player player, QuestFilter filter) {
        int found = 0;
        ItemStack[] contents = player.getInventory().getStorageContents();
        for (ItemStack item : contents) {
            if (matches(item, filter)) {
                found += item.getAmount();
            }
        }
        return found;
    }

    public int submitMatching(Player player, PlayerProfile profile, Stage stage, Quest quest) {
        if (profile.isCompleted(quest.id())) {
            return 0;
        }
        long left = Math.max(0L, quest.target() - profile.getProgress(quest.id()));
        if (left <= 0L) {
            return 0;
        }
        int needed = (int) Math.min(Integer.MAX_VALUE, left);
        PlayerInventory inv = player.getInventory();
        ItemStack[] contents = inv.getStorageContents();
        int taken = 0;
        for (int i = 0; i < contents.length && taken < needed; i++) {
            ItemStack item = contents[i];
            if (!matches(item, quest.filter())) {
                continue;
            }
            int take = Math.min(needed - taken, item.getAmount());
            if (take >= item.getAmount()) {
                contents[i] = null;
            } else {
                ItemStack updated = item.clone();
                updated.setAmount(item.getAmount() - take);
                contents[i] = updated;
            }
            taken += take;
        }
        if (taken > 0) {
            inv.setStorageContents(contents);
            questService.addProgress(player, profile, stage, quest, taken);
        }
        return taken;
    }

    public static boolean matches(ItemStack item, QuestFilter filter) {
        if (item == null || item.getType().isAir() || item.getAmount() <= 0) {
            return false;
        }
        if (filter.anyMatch() || filter.materials().isEmpty()) {
            return filter.anyMatch();
        }
        return filter.materials().contains(item.getType());
    }
}
