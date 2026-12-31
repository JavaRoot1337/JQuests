package ru.javaroot.jquests.tracker;

import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public final class CraftAmountMath {

    private CraftAmountMath() {
    }

    public static int maxReceivable(Inventory inventory, ItemStack template) {
        if (inventory == null || template == null || template.getType().isAir()) {
            return 0;
        }
        int maxStack = Math.max(1, template.getMaxStackSize());
        int space = 0;
        ItemStack[] contents = inventory.getStorageContents();
        for (ItemStack slot : contents) {
            if (slot == null || slot.getType().isAir()) {
                space += maxStack;
            } else if (slot.isSimilar(template) && slot.getAmount() < maxStack) {
                space += maxStack - slot.getAmount();
            }
        }
        return space;
    }

    public static int maxCraftOperations(ItemStack[] matrix) {
        int min = Integer.MAX_VALUE;
        for (ItemStack item : matrix) {
            if (item == null || item.getType() == Material.AIR) {
                continue;
            }
            if (item.getAmount() > 0 && item.getAmount() < min) {
                min = item.getAmount();
            }
        }
        return min == Integer.MAX_VALUE ? 0 : min;
    }

    public static int shiftCraftYield(int resultAmount, int maxOps, int spaceInInventory) {
        if (resultAmount <= 0 || maxOps <= 0 || spaceInInventory <= 0) {
            return 0;
        }
        long potential = (long) resultAmount * (long) maxOps;
        return (int) Math.min(potential, spaceInInventory);
    }
}
