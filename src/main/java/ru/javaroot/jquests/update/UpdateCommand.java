package ru.javaroot.jquests.update;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import ru.javaroot.jquests.config.MainConfig;
import ru.javaroot.jquests.config.MessageBundle;
import ru.javaroot.jquests.platform.TaskRunner;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

public final class UpdateCommand {

    private final UpdateChecker checker;
    private final UpdateDownloader downloader;
    private final TaskRunner tasks;
    private final Supplier<MainConfig> configSupplier;
    private final Supplier<MessageBundle> messagesSupplier;

    public UpdateCommand(UpdateChecker checker, UpdateDownloader downloader, TaskRunner tasks,
                         Supplier<MainConfig> configSupplier, Supplier<MessageBundle> messagesSupplier) {
        this.checker = checker;
        this.downloader = downloader;
        this.tasks = tasks;
        this.configSupplier = configSupplier;
        this.messagesSupplier = messagesSupplier;
    }

    public void execute(CommandSender sender, String[] args) {
        MessageBundle messages = messagesSupplier.get();
        if (!sender.hasPermission("jquests.update") && !sender.hasPermission("jquests.admin")) {
            sender.sendMessage(messages.component("general.no-permission"));
            return;
        }
        MainConfig config = configSupplier.get();
        if (!config.updatesEnabled()) {
            sender.sendMessage(messages.component("update.disabled"));
            return;
        }
        String action = args.length >= 2 ? args[1].toLowerCase(Locale.ROOT) : "check";
        if (action.equals("check")) {
            runCheck(sender, messages);
            return;
        }
        if (action.equals("apply") || action.equals("download")) {
            if (!config.updatesAllowCommandDownload()) {
                sender.sendMessage(messages.component("update.download-disabled"));
                return;
            }
            runApply(sender, messages);
            return;
        }
        sender.sendMessage(messages.component("update.usage"));
    }

    public List<String> suggest(String prefix) {
        return List.of("check", "apply").stream()
                .filter(s -> s.startsWith(prefix))
                .toList();
    }

    private void runCheck(CommandSender sender, MessageBundle messages) {
        sender.sendMessage(messages.component("update.checking"));
        checker.checkAsync(true).thenAccept(result -> sendOnSender(sender, () -> {
            if (!result.error().isEmpty() && result.info() == null) {
                sender.sendMessage(messages.component("update.check-failed", Map.of("error", result.error())));
                return;
            }
            if (result.info() == null) {
                sender.sendMessage(messages.component("update.up-to-date", Map.of("current", checker.currentVersion())));
                return;
            }
            if (result.updateAvailable()) {
                sender.sendMessage(messages.component("update.available", Map.of(
                        "current", checker.currentVersion(),
                        "latest", result.info().tagName(),
                        "url", result.info().htmlUrl()
                )));
            } else {
                sender.sendMessage(messages.component("update.up-to-date", Map.of("current", checker.currentVersion())));
            }
        }));
    }

    private void runApply(CommandSender sender, MessageBundle messages) {
        if (downloader.isDownloading()) {
            sender.sendMessage(messages.component("update.busy"));
            return;
        }
        sender.sendMessage(messages.component("update.checking"));
        checker.checkAsync(true).thenAccept(result -> {
            if (!result.error().isEmpty() && result.info() == null) {
                sendOnSender(sender, () -> sender.sendMessage(
                        messages.component("update.check-failed", Map.of("error", result.error()))));
                return;
            }
            if (!result.updateAvailable() || result.info() == null) {
                sendOnSender(sender, () -> sender.sendMessage(
                        messages.component("update.up-to-date", Map.of("current", checker.currentVersion()))));
                return;
            }
            UpdateInfo info = result.info();
            sendOnSender(sender, () -> sender.sendMessage(
                    messages.component("update.downloading", Map.of("latest", info.tagName()))));
            downloader.downloadAsync(info).thenAccept(dl -> sendOnSender(sender, () -> {
                if (!dl.success()) {
                    sender.sendMessage(messages.component("update.download-failed", Map.of("error", dl.error())));
                    return;
                }
                long kb = Math.max(1L, dl.bytes() / 1024L);
                sender.sendMessage(messages.component("update.downloaded", Map.of(
                        "latest", info.tagName(),
                        "file", dl.file().getFileName().toString(),
                        "size", kb + " КБ"
                )));
            }));
        });
    }

    private void sendOnSender(CommandSender sender, Runnable action) {
        if (sender instanceof Player player) {
            tasks.runAtEntity(player, action);
        } else {
            tasks.runGlobal(action);
        }
    }
}
