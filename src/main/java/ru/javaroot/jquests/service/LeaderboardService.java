package ru.javaroot.jquests.service;

import ru.javaroot.jquests.config.MainConfig;
import ru.javaroot.jquests.model.LeaderboardEntry;
import ru.javaroot.jquests.platform.TaskRunner;
import ru.javaroot.jquests.storage.QuestStorage;

import java.util.List;
import java.util.function.Supplier;

public final class LeaderboardService {

    private final QuestStorage storage;
    private final TaskRunner tasks;
    private final Supplier<MainConfig> configSupplier;
    private volatile List<LeaderboardEntry> snapshot = List.of();

    public LeaderboardService(QuestStorage storage, TaskRunner tasks, Supplier<MainConfig> configSupplier) {
        this.storage = storage;
        this.tasks = tasks;
        this.configSupplier = configSupplier;
    }

    public void refreshAsync() {
        String season = configSupplier.get().season();
        tasks.runAsync(() -> snapshot = List.copyOf(storage.loadTop(season, 45)));
    }

    public List<LeaderboardEntry> entries() {
        return snapshot;
    }

    public LeaderboardEntry at(int positionOneBased) {
        int idx = positionOneBased - 1;
        List<LeaderboardEntry> current = snapshot;
        if (idx < 0 || idx >= current.size()) {
            return null;
        }
        return current.get(idx);
    }
}
