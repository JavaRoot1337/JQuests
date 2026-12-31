package ru.javaroot.jquests.platform;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import ru.javaroot.jquests.config.MessageBundle;
import ru.javaroot.jquests.model.QuestType;

import java.util.Locale;
import java.util.Map;

public final class ItemNames {

    private ItemNames() {
    }

    public static Component material(Material material) {
        if (material == null) {
            return Component.text("Предмет");
        }
        if (Bukkit.getServer() == null) {
            return Component.text(material.name().toLowerCase(Locale.ROOT).replace('_', ' '));
        }
        return Component.translatable(material.translationKey()).decoration(TextDecoration.ITALIC, false);
    }

    public static Component enchantment(String key, int level) {
        String lower = key.trim().toLowerCase(Locale.ROOT);
        if (lower.startsWith("minecraft:")) {
            lower = lower.substring("minecraft:".length());
        }
        Component base = Bukkit.getServer() == null
                ? Component.text(lower)
                : Component.translatable("enchantment.minecraft." + lower);
        if (level > 0) {
            return base.append(Component.text(" " + roman(level)));
        }
        return base;
    }

    public static Component enchantments(Map<String, Integer> enchants) {
        if (enchants == null || enchants.isEmpty()) {
            return Component.empty();
        }
        Component result = Component.empty();
        boolean first = true;
        for (Map.Entry<String, Integer> entry : enchants.entrySet()) {
            if (!first) {
                result = result.append(Component.text(", ", NamedTextColor.GRAY));
            }
            result = result.append(enchantment(entry.getKey(), entry.getValue()));
            first = false;
        }
        return result;
    }

    public static String questType(QuestType type, MessageBundle messages) {
        if (type == null) {
            return "Задание";
        }
        String fallback = type.name().toLowerCase(Locale.ROOT).replace('_', ' ');
        return messages == null ? fallback : messages.raw("types." + type.name(), fallback);
    }

    private static String roman(int level) {
        return switch (level) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            case 5 -> "V";
            default -> String.valueOf(level);
        };
    }
}
