package ru.javaroot.jquests.command;

import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import ru.javaroot.jquests.config.MainConfig;
import ru.javaroot.jquests.config.MessageBundle;
import ru.javaroot.jquests.gui.MenuNavigator;
import ru.javaroot.jquests.model.PlayerProfile;
import ru.javaroot.jquests.model.Quest;
import ru.javaroot.jquests.model.QuestPack;
import ru.javaroot.jquests.model.Stage;
import ru.javaroot.jquests.service.BossBarService;
import ru.javaroot.jquests.service.ProfileService;
import ru.javaroot.jquests.service.ProgressionRules;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

public final class QuestCommand implements BasicCommand {

    private final MenuNavigator menus;
    private final ProfileService profiles;
    private final BossBarService bossBars;
    private final Supplier<MainConfig> configSupplier;
    private final Supplier<MessageBundle> messagesSupplier;
    private final Supplier<QuestPack> packSupplier;

    public QuestCommand(MenuNavigator menus, ProfileService profiles, BossBarService bossBars,
                        Supplier<MainConfig> configSupplier, Supplier<MessageBundle> messagesSupplier,
                        Supplier<QuestPack> packSupplier) {
        this.menus = menus;
        this.profiles = profiles;
        this.bossBars = bossBars;
        this.configSupplier = configSupplier;
        this.messagesSupplier = messagesSupplier;
        this.packSupplier = packSupplier;
    }

    @Override
    public String permission() {
        return "jquests.use";
    }

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        CommandSender sender = source.getSender();
        MessageBundle messages = messagesSupplier.get();
        if (!sender.hasPermission("jquests.use")) {
            sender.sendMessage(messages.component("general.no-permission"));
            return;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage(messages.component("general.players-only"));
            return;
        }
        if (args.length == 0) {
            menus.openStages(player);
            return;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "rewards" -> menus.openRewards(player, 0);
            case "top" -> menus.openLeaderboard(player);
            case "settings" -> menus.openSettings(player);
            case "test" -> {
                if (!sender.hasPermission("jquests.admin")) {
                    sender.sendMessage(messages.component("general.no-permission"));
                    return;
                }
                menus.openTest(player, 0);
            }
            case "track" -> handleTrack(player, args, messages);
            case "toggle" -> handleToggle(player, args, messages);
            default -> menus.openStages(player);
        }
    }

    private void handleTrack(Player player, String[] args, MessageBundle messages) {
        if (args.length < 2) {
            player.sendMessage(messages.component("bossbar.track-usage"));
            return;
        }
        PlayerProfile profile = profiles.getLoaded(player.getUniqueId());
        if (profile == null) {
            player.sendMessage(messages.component("general.profile-loading"));
            return;
        }
        String target = args[1];
        if (target.equalsIgnoreCase("off") || target.equalsIgnoreCase("clear")) {
            profile.setPinnedQuestId(null);
            bossBars.hide(player);
            player.sendMessage(messages.component("bossbar.pinned-clear"));
            return;
        }
        QuestPack pack = packSupplier.get();
        MainConfig config = configSupplier.get();
        Quest quest = pack.quest(target);
        if (quest == null) {
            player.sendMessage(messages.component("general.quest-not-found", Map.of("id", target)));
            return;
        }
        Stage stage = pack.stage(quest.stageNumber());
        if (stage == null || !ProgressionRules.isQuestUnlocked(quest, stage, profile, pack, config)) {
            player.sendMessage(messages.component("general.quest-locked"));
            return;
        }
        profile.setPinnedQuestId(quest.id());
        bossBars.showOrUpdate(player, profile, quest, profile.getProgress(quest.id()), true);
        player.sendMessage(messages.component("bossbar.pinned-set", Map.of("title", quest.title())));
    }

    private void handleToggle(Player player, String[] args, MessageBundle messages) {
        if (args.length < 2) {
            player.sendMessage(messages.component("toggle.usage"));
            return;
        }
        PlayerProfile profile = profiles.getLoaded(player.getUniqueId());
        if (profile == null) {
            player.sendMessage(messages.component("general.profile-loading"));
            return;
        }
        switch (args[1].toLowerCase(Locale.ROOT)) {
            case "bossbar" -> {
                boolean next = !profile.bossbarEnabled();
                profile.setBossbarEnabled(next);
                if (!next) {
                    bossBars.hide(player);
                }
                player.sendMessage(messages.component(next ? "toggle.bossbar-on" : "toggle.bossbar-off"));
            }
            case "actionbar" -> {
                boolean next = !profile.actionbarEnabled();
                profile.setActionbarEnabled(next);
                player.sendMessage(messages.component(next ? "toggle.actionbar-on" : "toggle.actionbar-off"));
            }
            case "sounds" -> {
                boolean next = !profile.soundsEnabled();
                profile.setSoundsEnabled(next);
                player.sendMessage(messages.component(next ? "toggle.sounds-on" : "toggle.sounds-off"));
            }
            case "auto" -> {
                boolean next = !profile.autoTrackEnabled();
                profile.setAutoTrackEnabled(next);
                player.sendMessage(messages.component(next ? "toggle.auto-on" : "toggle.auto-off"));
            }
            default -> player.sendMessage(messages.component("toggle.usage"));
        }
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        if (args.length <= 1) {
            String prefix = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
            List<String> opts = new ArrayList<>(List.of("track", "rewards", "top", "settings", "toggle"));
            if (source.getSender().hasPermission("jquests.admin")) {
                opts.add("test");
            }
            return filterPrefix(opts, prefix);
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("toggle")) {
            return filterPrefix(List.of("bossbar", "actionbar", "sounds", "auto"), args[1].toLowerCase(Locale.ROOT));
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("track")) {
            String prefix = args[1].toLowerCase(Locale.ROOT);
            List<String> out = new ArrayList<>();
            if ("off".startsWith(prefix)) {
                out.add("off");
            }
            for (Stage stage : packSupplier.get().stages()) {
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
