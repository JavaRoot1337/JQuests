package ru.javaroot.jquests.platform;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.inventory.meta.ItemMeta;
import ru.javaroot.jquests.model.RewardMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class ItemBuilder {

    private ItemBuilder() {
    }

    public static ItemStack menuItem(Material material, String name, List<String> lore,
                                     Map<String, String> placeholders, boolean glow) {
        Material safe = (material == null || !material.isItem()) ? Material.PAPER : material;
        ItemStack stack = new ItemStack(safe, 1);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            if (name != null) {
                meta.displayName(TextFormatter.itemText(name, placeholders));
            }
            if (lore != null && !lore.isEmpty()) {
                meta.lore(TextFormatter.itemLore(lore, placeholders));
            }
            if (glow) {
                meta.setEnchantmentGlintOverride(true);
            }
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS);
            stack.setItemMeta(meta);
        }
        return stack;
    }

    public static ItemStack menuItem(Material material, Component name, List<Component> lore, boolean glow) {
        Material safe = (material == null || !material.isItem()) ? Material.PAPER : material;
        ItemStack stack = new ItemStack(safe, 1);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            if (name != null) {
                meta.displayName(name.decoration(TextDecoration.ITALIC, false));
            }
            if (lore != null && !lore.isEmpty()) {
                List<Component> cleaned = new ArrayList<>(lore.size());
                for (Component line : lore) {
                    cleaned.add(line.decoration(TextDecoration.ITALIC, false));
                }
                meta.lore(cleaned);
            }
            if (glow) {
                meta.setEnchantmentGlintOverride(true);
            }
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS);
            stack.setItemMeta(meta);
        }
        return stack;
    }

    public static ItemStack filler(Material material) {
        Material safe = (material == null || !material.isItem()) ? Material.GRAY_STAINED_GLASS_PANE : material;
        ItemStack stack = new ItemStack(safe, 1);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.empty());
            meta.setHideTooltip(true);
            stack.setItemMeta(meta);
        }
        return stack;
    }

    public static List<ItemStack> splitStacks(Material material, int totalAmount, RewardMeta rewardMeta) {
        List<ItemStack> stacks = new ArrayList<>();
        if (material == null || !material.isItem() || totalAmount <= 0) {
            return stacks;
        }
        int maxStack = Math.max(1, material.getMaxStackSize());
        int remaining = totalAmount;
        while (remaining > 0) {
            int batch = Math.min(remaining, maxStack);
            ItemStack item = new ItemStack(material, batch);
            applyRewardMeta(item, rewardMeta);
            stacks.add(item);
            remaining -= batch;
        }
        return stacks;
    }

    public static void applyRewardMeta(ItemStack item, RewardMeta rewardMeta) {
        if (rewardMeta == null || rewardMeta.isEmpty()) {
            return;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return;
        }
        if (rewardMeta.fireworkPower() > 0 && meta instanceof FireworkMeta fireworkMeta) {
            fireworkMeta.setPower(Math.min(3, rewardMeta.fireworkPower()));
            if (rewardMeta.noExplosion()) {
                fireworkMeta.clearEffects();
            }
        }
        if (!rewardMeta.storedEnchants().isEmpty()) {
            if (meta instanceof EnchantmentStorageMeta storageMeta) {
                for (Map.Entry<String, Integer> entry : rewardMeta.storedEnchants().entrySet()) {
                    Enchantment enchant = resolveEnchantment(entry.getKey());
                    if (enchant != null && entry.getValue() > 0) {
                        storageMeta.addStoredEnchant(enchant, entry.getValue(), true);
                    }
                }
            } else {
                for (Map.Entry<String, Integer> entry : rewardMeta.storedEnchants().entrySet()) {
                    Enchantment enchant = resolveEnchantment(entry.getKey());
                    if (enchant != null && entry.getValue() > 0) {
                        meta.addEnchant(enchant, entry.getValue(), true);
                    }
                }
            }
        }
        if (rewardMeta.customName() != null && !rewardMeta.customName().isEmpty()) {
            meta.displayName(TextFormatter.itemText(rewardMeta.customName()));
        }
        item.setItemMeta(meta);
    }

    public static Enchantment resolveEnchantment(String rawKey) {
        if (rawKey == null || rawKey.isBlank()) {
            return null;
        }
        String key = rawKey.trim().toLowerCase(Locale.ROOT);
        if (key.startsWith("minecraft:")) {
            key = key.substring("minecraft:".length());
        }
        return RegistryAccess.registryAccess()
                .getRegistry(RegistryKey.ENCHANTMENT)
                .get(NamespacedKey.minecraft(key));
    }
}
