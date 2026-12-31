package ru.javaroot.jquests.config;

import net.kyori.adventure.text.Component;
import org.bukkit.configuration.file.YamlConfiguration;
import ru.javaroot.jquests.platform.TextFormatter;

import java.util.List;
import java.util.Map;

public final class MessageBundle {

    private final YamlConfiguration yaml;

    public MessageBundle(YamlConfiguration yaml) {
        this.yaml = yaml;
    }

    public String raw(String path, String fallback) {
        String value = yaml.getString(path);
        return value == null ? fallback : value;
    }

    public String raw(String path) {
        return raw(path, "");
    }

    public List<String> list(String path) {
        return yaml.getStringList(path);
    }

    public Component component(String path) {
        return TextFormatter.format(raw(path));
    }

    public Component component(String path, Map<String, String> placeholders) {
        return TextFormatter.format(raw(path), placeholders);
    }

    public String formatted(String path, Map<String, String> placeholders) {
        return TextFormatter.applyPlaceholders(raw(path), placeholders);
    }
}
