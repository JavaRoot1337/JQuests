package ru.javaroot.jquests.service;

import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import ru.javaroot.jquests.hook.EconomyHook;
import ru.javaroot.jquests.platform.SoundPlayer;
import ru.javaroot.jquests.platform.TaskRunner;
import ru.javaroot.jquests.platform.TextFormatter;

import java.time.Duration;
import java.util.List;
import java.util.Map;

public final class ActionRunner {

    private final TaskRunner tasks;
    private final EconomyHook economy;

    public ActionRunner(TaskRunner tasks, EconomyHook economy) {
        this.tasks = tasks;
        this.economy = economy;
    }

    public void execute(Player player, List<String> actions, Map<String, String> placeholders) {
        if (actions == null || actions.isEmpty()) {
            return;
        }
        for (String raw : actions) {
            if (raw == null || raw.isBlank()) {
                continue;
            }
            String line = TextFormatter.applyPlaceholders(raw.trim(), placeholders);
            if (line.startsWith("[console] ")) {
                String cmd = line.substring("[console] ".length()).trim();
                tasks.runGlobal(() -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd));
            } else if (line.startsWith("[player] ")) {
                String cmd = line.substring("[player] ".length()).trim();
                tasks.runAtEntity(player, () -> player.performCommand(cmd));
            } else if (line.startsWith("[message] ")) {
                String msg = line.substring("[message] ".length());
                tasks.runAtEntity(player, () -> player.sendMessage(TextFormatter.format(msg)));
            } else if (line.startsWith("[actionbar] ")) {
                String msg = line.substring("[actionbar] ".length());
                tasks.runAtEntity(player, () -> player.sendActionBar(TextFormatter.format(msg)));
            } else if (line.startsWith("[sound] ")) {
                SoundPlayer.ParsedSound sound = SoundPlayer.parse(line.substring("[sound] ".length()).trim());
                if (sound != null) {
                    tasks.runAtEntity(player, () -> SoundPlayer.play(player, sound));
                }
            } else if (line.startsWith("[title] ")) {
                String[] parts = line.substring("[title] ".length()).split(";");
                String titleText = parts.length > 0 ? parts[0] : "";
                String subText = parts.length > 1 ? parts[1] : "";
                int fadeIn = parts.length > 2 ? parseInt(parts[2], 10) : 10;
                int stay = parts.length > 3 ? parseInt(parts[3], 40) : 40;
                int fadeOut = parts.length > 4 ? parseInt(parts[4], 10) : 10;
                Title title = Title.title(
                        TextFormatter.format(titleText),
                        TextFormatter.format(subText),
                        Title.Times.times(
                                Duration.ofMillis(fadeIn * 50L),
                                Duration.ofMillis(stay * 50L),
                                Duration.ofMillis(fadeOut * 50L)
                        )
                );
                tasks.runAtEntity(player, () -> player.showTitle(title));
            } else if (line.startsWith("[money] ") && economy != null) {
                double amount = parseDouble(line.substring("[money] ".length()).trim());
                if (amount > 0.0) {
                    tasks.runAtEntity(player, () -> economy.deposit(player, amount));
                }
            }
        }
    }

    private static int parseInt(String raw, int fallback) {
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static double parseDouble(String raw) {
        try {
            double val = Double.parseDouble(raw);
            return Double.isFinite(val) ? val : 0.0;
        } catch (NumberFormatException ignored) {
            return 0.0;
        }
    }
}
