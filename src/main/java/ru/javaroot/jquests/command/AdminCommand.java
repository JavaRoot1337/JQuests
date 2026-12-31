package ru.javaroot.jquests.command;

import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import ru.javaroot.jquests.config.MainConfig;
import ru.javaroot.jquests.config.MessageBundle;
import ru.javaroot.jquests.model.PlayerProfile;
import ru.javaroot.jquests.model.Quest;
import ru.javaroot.jquests.model.QuestPack;
import ru.javaroot.jquests.model.RewardEntry;
import ru.javaroot.jquests.model.Stage;
import ru.javaroot.jquests.platform.TaskRunner;
import ru.javaroot.jquests.platform.TextFormatter;
import ru.javaroot.jquests.service.AbuseGuard;
import ru.javaroot.jquests.service.BossBarService;
import ru.javaroot.jquests.service.ProfileService;
import ru.javaroot.jquests.service.QuestService;
import ru.javaroot.jquests.service.RewardService;
import ru.javaroot.jquests.storage.QuestStorage;
import ru.javaroot.jquests.update.UpdateCommand;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.LongSupplier;
import java.util.function.Supplier;
import java.util.regex.Pattern;

public final class AdminCommand implements BasicCommand {

    private static final Pattern SEASON_ID = Pattern.compile("^[A-Za-z0-9_-]{1,32}$");

    private final ProfileService profiles;
    private final QuestService quests;
    private final RewardService rewards;
    private final BossBarService bossBars;
    private final AbuseGuard abuseGuard;
    private final QuestStorage storage;
    private final TaskRunner tasks;
    private final UpdateCommand updateCommand;
    private final Supplier<MainConfig> configSupplier;
    private final Supplier<MessageBundle> messagesSupplier;
    private final Supplier<QuestPack> packSupplier;
    private final LongSupplier reloadAction;
    private final Consumer<String> seasonSetter;

    public AdminCommand(ProfileService profiles, QuestService quests, RewardService rewards,
                        BossBarService bossBars, AbuseGuard abuseGuard, QuestStorage storage,
                        TaskRunner tasks, UpdateCommand updateCommand,
                        Supplier<MainConfig> configSupplier, Supplier<MessageBundle> messagesSupplier,
                        Supplier<QuestPack> packSupplier, LongSupplier reloadAction,
                        Consumer<String> seasonSetter) {
        this.profiles = profiles;
        this.quests = quests;
        this.rewards = rewards;
        this.bossBars = bossBars;
        this.abuseGuard = abuseGuard;
        this.storage = storage;
        this.tasks = tasks;
        this.updateCommand = updateCommand;
        this.configSupplier = configSupplier;
        this.messagesSupplier = messagesSupplier;
        this.packSupplier = packSupplier;
        this.reloadAction = reloadAction;
        this.seasonSetter = seasonSetter;
    }

    @Override
    public String permission() {
        return null;
    }

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        CommandSender sender = source.getSender();
        MessageBundle messages = messagesSupplier.get();
        if (args.length > 0 && args[0].equalsIgnoreCase("update")) {
            updateCommand.execute(sender, args);
            return;
        }
        if (!sender.hasPermission("jquests.admin")) {
            sender.sendMessage(messages.component("general.no-permission"));
            return;
        }
        if (args.length == 0) {
            sendUsage(sender, messages);
            return;
        }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "reload" -> {
                long ms = reloadAction.getAsLong();
                QuestPack pack = packSupplier.get();
                sender.sendMessage(messages.component("admin.reloaded", Map.of(
                        "ms", String.valueOf(ms),
                        "stages", String.valueOf(pack.totalStages()),
                        "quests", String.valueOf(pack.totalQuests())
                )));
            }
            case "info" -> handleInfo(sender, args, messages);
            case "progress" -> handleProgress(sender, args, messages);
            case "complete" -> handleComplete(sender, args, messages);
            case "reset" -> handleReset(sender, args, messages);
            case "reward" -> handleReward(sender, args, messages);
            case "season" -> handleSeason(sender, args, messages);
            default -> sendUsage(sender, messages);
        }
    }

    private void handleInfo(CommandSender sender, String[] args, MessageBundle messages) {
        MainConfig config = configSupplier.get();
        QuestPack pack = packSupplier.get();
        if (args.length < 2) {
            Map<String, String> ph = Map.of(
                    "season", config.season(),
                    "stages", String.valueOf(pack.totalStages()),
                    "quests", String.valueOf(pack.totalQuests()),
                    "cached", String.valueOf(profiles.cachedCount()),
                    "storage", storage.engineName()
            );
            for (String line : messages.list("admin.info-global")) {
                sender.sendMessage(TextFormatter.format(line, ph));
            }
            return;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            sender.sendMessage(messages.component("general.player-not-found", Map.of("player", args[1])));
            return;
        }
        PlayerProfile profile = profiles.getLoaded(target.getUniqueId());
        if (profile == null) {
            sender.sendMessage(messages.component("general.profile-loading"));
            return;
        }
        int total = Math.max(1, pack.totalQuests());
        String pct = String.format(Locale.ROOT, "%.1f", (double) profile.completedCount() * 100.0 / total);
        Map<String, String> ph = Map.of(
                "player", target.getName(),
                "season", config.season(),
                "completed", String.valueOf(profile.completedCount()),
                "total", String.valueOf(pack.totalQuests()),
                "percent", pct,
                "pending", String.valueOf(rewards.cachedPendingCount(target.getUniqueId())),
                "pinned", profile.pinnedQuestId() == null ? "-" : profile.pinnedQuestId()
        );
        for (String line : messages.list("admin.info-player")) {
            sender.sendMessage(TextFormatter.format(line, ph));
        }
    }

    private void handleProgress(CommandSender sender, String[] args, MessageBundle messages) {
        if (args.length < 5) {
            sendUsage(sender, messages);
            return;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            sender.sendMessage(messages.component("general.player-not-found", Map.of("player", args[1])));
            return;
        }
        PlayerProfile profile = profiles.getLoaded(target.getUniqueId());
        if (profile == null) {
            sender.sendMessage(messages.component("general.profile-loading"));
            return;
        }
        QuestPack pack = packSupplier.get();
        Quest quest = pack.quest(args[2]);
        if (quest == null) {
            sender.sendMessage(messages.component("general.quest-not-found", Map.of("id", args[2])));
            return;
        }
        Stage stage = pack.stage(quest.stageNumber());
        long value;
        try {
            value = Long.parseLong(args[4]);
        } catch (NumberFormatException ignored) {
            sender.sendMessage(messages.component("general.invalid-number"));
            return;
        }
        if (value < 0L) {
            sender.sendMessage(messages.component("general.invalid-number"));
            return;
        }
        String mode = args[3].toLowerCase(Locale.ROOT);
        if (mode.equals("set")) {
            if (value >= quest.target()) {
                quests.completeQuest(target, profile, stage, quest);
            } else {
                profile.reopenProgress(quest.id(), value);
                if (quest.id().equals(profile.pinnedQuestId())) {
                    tasks.runAtEntity(target, () -> bossBars.showOrUpdate(target, profile, quest, value, true));
                }
            }
        } else if (mode.equals("add")) {
            quests.addProgress(target, profile, stage, quest, value);
        } else {
            sendUsage(sender, messages);
            return;
        }
        sender.sendMessage(messages.component("admin.progress-updated", Map.of(
                "player", target.getName(),
                "id", quest.id(),
                "progress", String.valueOf(profile.getProgress(quest.id())),
                "target", String.valueOf(quest.target())
        )));
    }

    private void handleComplete(CommandSender sender, String[] args, MessageBundle messages) {
        if (args.length < 3) {
            sendUsage(sender, messages);
            return;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            sender.sendMessage(messages.component("general.player-not-found", Map.of("player", args[1])));
            return;
        }
        PlayerProfile profile = profiles.getLoaded(target.getUniqueId());
        if (profile == null) {
            sender.sendMessage(messages.component("general.profile-loading"));
            return;
        }
        QuestPack pack = packSupplier.get();
        Quest quest = pack.quest(args[2]);
        if (quest == null) {
            sender.sendMessage(messages.component("general.quest-not-found", Map.of("id", args[2])));
            return;
        }
        Stage stage = pack.stage(quest.stageNumber());
        quests.completeQuest(target, profile, stage, quest);
        sender.sendMessage(messages.component("admin.completed", Map.of(
                "player", target.getName(),
                "id", quest.id()
        )));
    }

    private void handleReset(CommandSender sender, String[] args, MessageBundle messages) {
        if (args.length < 3) {
            sendUsage(sender, messages);
            return;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            sender.sendMessage(messages.component("general.player-not-found", Map.of("player", args[1])));
            return;
        }
        PlayerProfile profile = profiles.getLoaded(target.getUniqueId());
        if (profile == null) {
            sender.sendMessage(messages.component("general.profile-loading"));
            return;
        }
        String season = configSupplier.get().season();
        UUID uuid = target.getUniqueId();
        String what = args[2];
        if (what.equalsIgnoreCase("all")) {
            profile.resetAll();
            abuseGuard.clearAllPlayerScopes(season, uuid);
            tasks.runAtEntity(target, () -> bossBars.hide(target));
            tasks.runAsync(() -> storage.clearSeasonProgress(season, uuid));
            sender.sendMessage(messages.component("admin.reset-all", Map.of(
                    "player", target.getName(),
                    "season", season
            )));
            return;
        }
        if (what.equalsIgnoreCase("stage") && args.length >= 4) {
            int stageNum;
            try {
                stageNum = Integer.parseInt(args[3]);
            } catch (NumberFormatException ignored) {
                sender.sendMessage(messages.component("general.invalid-number"));
                return;
            }
            Stage stage = packSupplier.get().stage(stageNum);
            if (stage == null) {
                sender.sendMessage(messages.component("general.stage-not-found", Map.of("stage", args[3])));
                return;
            }
            String pinned = profile.pinnedQuestId();
            boolean hidePinned = false;
            for (Quest quest : stage.quests()) {
                if (quest.id().equals(pinned)) {
                    hidePinned = true;
                }
                profile.resetQuest(quest.id());
                abuseGuard.clearPlayerScope(season, uuid, quest.id());
                tasks.runAsync(() -> storage.clearQuestProgress(season, uuid, quest.id()));
            }
            if (hidePinned) {
                tasks.runAtEntity(target, () -> bossBars.hide(target));
            }
            sender.sendMessage(messages.component("admin.reset-stage", Map.of(
                    "player", target.getName(),
                    "stage", String.valueOf(stageNum)
            )));
            return;
        }
        Quest quest = packSupplier.get().quest(what);
        if (quest == null) {
            sender.sendMessage(messages.component("general.quest-not-found", Map.of("id", what)));
            return;
        }
        boolean wasPinned = quest.id().equals(profile.pinnedQuestId());
        profile.resetQuest(quest.id());
        if (wasPinned) {
            tasks.runAtEntity(target, () -> bossBars.hide(target));
        }
        abuseGuard.clearPlayerScope(season, uuid, quest.id());
        tasks.runAsync(() -> storage.clearQuestProgress(season, uuid, quest.id()));
        sender.sendMessage(messages.component("admin.reset-quest", Map.of(
                "player", target.getName(),
                "id", quest.id()
        )));
    }

    private void handleReward(CommandSender sender, String[] args, MessageBundle messages) {
        if (args.length < 3) {
            sendUsage(sender, messages);
            return;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            sender.sendMessage(messages.component("general.player-not-found", Map.of("player", args[1])));
            return;
        }
        String rewardId = args[2];
        QuestPack pack = packSupplier.get();
        List<RewardEntry> entries = null;
        Quest quest = pack.quest(rewardId);
        if (quest != null) {
            entries = quest.rewards();
        } else {
            for (Stage stage : pack.stages()) {
                if (stage.bonusRewardId().equalsIgnoreCase(rewardId)) {
                    entries = stage.bonusRewards();
                    break;
                }
            }
        }
        if (entries == null || entries.isEmpty()) {
            sender.sendMessage(messages.component("admin.reward-not-found", Map.of("id", rewardId)));
            return;
        }
        rewards.forceEnqueue(target.getUniqueId(), rewardId, entries, null);
        sender.sendMessage(messages.component("admin.reward-sent", Map.of(
                "player", target.getName(),
                "id", rewardId
        )));
    }

    private void handleSeason(CommandSender sender, String[] args, MessageBundle messages) {
        if (args.length >= 3 && args[1].equalsIgnoreCase("set")) {
            String next = args[2].trim();
            if (!SEASON_ID.matcher(next).matches()) {
                sender.sendMessage(messages.component("admin.season-invalid"));
                return;
            }
            seasonSetter.accept(next);
            sender.sendMessage(messages.component("admin.season-changed", Map.of("season", next)));
            return;
        }
        sender.sendMessage(messages.component("admin.season-info", Map.of("season", configSupplier.get().season())));
    }

    private static void sendUsage(CommandSender sender, MessageBundle messages) {
        for (String line : messages.list("admin.usage")) {
            sender.sendMessage(TextFormatter.format(line));
        }
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        CommandSender sender = source.getSender();
        boolean isAdmin = sender.hasPermission("jquests.admin");
        boolean canUpdate = isAdmin || sender.hasPermission("jquests.update");
        if (!canUpdate) {
            return List.of();
        }
        if (args.length <= 1) {
            String prefix = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
            List<String> root = isAdmin
                    ? List.of("reload", "info", "progress", "complete", "reset", "reward", "season", "update")
                    : List.of("update");
            return filterPrefix(root, prefix);
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        if (sub.equals("update") && args.length == 2) {
            return updateCommand.suggest(args[1].toLowerCase(Locale.ROOT));
        }
        if (!isAdmin) {
            return List.of();
        }
        if (args.length == 2 && (sub.equals("info") || sub.equals("progress") || sub.equals("complete")
                || sub.equals("reset") || sub.equals("reward"))) {
            String prefix = args[1].toLowerCase(Locale.ROOT);
            List<String> names = new ArrayList<>();
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (player.getName().toLowerCase(Locale.ROOT).startsWith(prefix)) {
                    names.add(player.getName());
                }
            }
            return names;
        }
        if (args.length == 2 && sub.equals("season")) {
            return filterPrefix(List.of("info", "set"), args[1].toLowerCase(Locale.ROOT));
        }
        if (args.length == 3 && (sub.equals("progress") || sub.equals("complete") || sub.equals("reset") || sub.equals("reward"))) {
            String prefix = args[2].toLowerCase(Locale.ROOT);
            List<String> out = new ArrayList<>();
            if (sub.equals("reset")) {
                if ("all".startsWith(prefix)) {
                    out.add("all");
                }
                if ("stage".startsWith(prefix)) {
                    out.add("stage");
                }
            }
            for (Stage stage : packSupplier.get().stages()) {
                if (sub.equals("reward") && stage.bonusRewardId().toLowerCase(Locale.ROOT).startsWith(prefix)) {
                    out.add(stage.bonusRewardId());
                }
                for (Quest quest : stage.quests()) {
                    if (quest.id().toLowerCase(Locale.ROOT).startsWith(prefix)) {
                        out.add(quest.id());
                        if (out.size() >= 25) {
                            return out;
                        }
                    }
                }
            }
            return out;
        }
        if (args.length == 4 && sub.equals("reset") && args[2].equalsIgnoreCase("stage")) {
            String prefix = args[3].toLowerCase(Locale.ROOT);
            List<String> out = new ArrayList<>();
            for (Stage stage : packSupplier.get().stages()) {
                String num = String.valueOf(stage.number());
                if (num.startsWith(prefix)) {
                    out.add(num);
                }
            }
            return out;
        }
        if (args.length == 4 && sub.equals("progress")) {
            return filterPrefix(List.of("set", "add"), args[3].toLowerCase(Locale.ROOT));
        }
        return List.of();
    }

    private static List<String> filterPrefix(List<String> options, String prefix) {
        List<String> out = new ArrayList<>();
        for (String opt : options) {
            if (opt.startsWith(prefix)) {
                out.add(opt);
            }
        }
        return out;
    }
}
