package ru.javaroot.jquests.update;

import org.bukkit.entity.Player;
import ru.javaroot.jquests.config.MainConfig;
import ru.javaroot.jquests.config.MessageBundle;
import ru.javaroot.jquests.platform.TaskRunner;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class UpdateChecker {

    private static final long MANUAL_COOLDOWN_MS = 15_000L;

    private final String currentVersion;
    private final TaskRunner tasks;
    private final Supplier<MainConfig> configSupplier;
    private final Supplier<MessageBundle> messagesSupplier;
    private final Logger logger;
    private final HttpClient httpClient;
    private final AtomicBoolean checking = new AtomicBoolean(false);
    private final Set<UUID> notifiedAdmins = ConcurrentHashMap.newKeySet();

    private volatile UpdateInfo latestInfo;
    private volatile long lastCheckMs;
    private volatile String lastError = "";

    public UpdateChecker(String currentVersion, TaskRunner tasks, Supplier<MainConfig> configSupplier,
                         Supplier<MessageBundle> messagesSupplier, Logger logger) {
        this.currentVersion = currentVersion;
        this.tasks = tasks;
        this.configSupplier = configSupplier;
        this.messagesSupplier = messagesSupplier;
        this.logger = logger;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    public String currentVersion() {
        return currentVersion;
    }

    public UpdateInfo latestInfo() {
        return latestInfo;
    }

    public boolean hasUpdate() {
        UpdateInfo info = latestInfo;
        return info != null && VersionComparator.isNewer(info.version(), currentVersion);
    }

    public String lastError() {
        return lastError;
    }

    public void checkOnStartupAsync() {
        MainConfig config = configSupplier.get();
        if (!config.updatesEnabled() || !config.updatesCheckOnStartup()) {
            return;
        }
        checkAsync(true).thenAccept(result -> {
            if (result.info() != null && result.updateAvailable()) {
                logger.info("Доступно обновление JQuests: " + result.info().tagName()
                        + " (текущая: " + currentVersion + "). Команда: /jq update apply");
            }
        });
    }

    public CompletableFuture<CheckResult> checkAsync(boolean force) {
        MainConfig config = configSupplier.get();
        if (!config.updatesEnabled()) {
            return CompletableFuture.completedFuture(new CheckResult(latestInfo, false, false, "disabled"));
        }
        long now = System.currentTimeMillis();
        long minWait = force ? MANUAL_COOLDOWN_MS : config.updatesCheckIntervalMinutes() * 60_000L;
        if (lastCheckMs > 0L && (now - lastCheckMs) < minWait) {
            UpdateInfo cached = latestInfo;
            boolean avail = cached != null && VersionComparator.isNewer(cached.version(), currentVersion);
            return CompletableFuture.completedFuture(new CheckResult(cached, avail, true, lastError));
        }
        if (!checking.compareAndSet(false, true)) {
            UpdateInfo cached = latestInfo;
            boolean avail = cached != null && VersionComparator.isNewer(cached.version(), currentVersion);
            return CompletableFuture.completedFuture(new CheckResult(cached, avail, true, ""));
        }

        CompletableFuture<CheckResult> future = new CompletableFuture<>();
        String repo = config.updatesGithubRepo();
        boolean includePrereleases = config.updatesIncludePrereleases();
        tasks.runAsync(() -> {
            try {
                if (!isValidRepo(repo)) {
                    lastError = "invalid-repo";
                    future.complete(new CheckResult(latestInfo, hasUpdate(), false, lastError));
                    return;
                }
                String url = "https://api.github.com/repos/" + repo + "/releases?per_page=10";
                HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                        .timeout(Duration.ofSeconds(10))
                        .header("Accept", "application/vnd.github+json")
                        .header("User-Agent", "JQuests/" + currentVersion)
                        .GET()
                        .build();
                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                lastCheckMs = System.currentTimeMillis();
                if (response.statusCode() < 200 || response.statusCode() >= 300) {
                    lastError = "HTTP " + response.statusCode();
                    logger.warning("Проверка обновлений вернула " + lastError);
                    future.complete(new CheckResult(latestInfo, hasUpdate(), false, lastError));
                    return;
                }
                UpdateInfo parsed = GitHubReleaseParser.pickLatest(response.body(), includePrereleases);
                latestInfo = parsed;
                lastError = "";
                boolean avail = parsed != null && VersionComparator.isNewer(parsed.version(), currentVersion);
                future.complete(new CheckResult(parsed, avail, false, ""));
            } catch (Exception ex) {
                lastCheckMs = System.currentTimeMillis();
                lastError = ex.getClass().getSimpleName();
                logger.log(Level.WARNING, "Не удалось проверить обновления JQuests", ex);
                future.complete(new CheckResult(latestInfo, hasUpdate(), false, lastError));
            } finally {
                checking.set(false);
            }
        });
        return future;
    }

    public void notifyAdminOnJoin(Player player) {
        MainConfig config = configSupplier.get();
        if (!config.updatesEnabled() || !config.updatesNotifyAdminsOnJoin()) {
            return;
        }
        if (!player.hasPermission("jquests.update") && !player.hasPermission("jquests.admin")) {
            return;
        }
        if (!hasUpdate()) {
            return;
        }
        UUID uuid = player.getUniqueId();
        if (!notifiedAdmins.add(uuid)) {
            return;
        }
        UpdateInfo info = latestInfo;
        if (info == null) {
            return;
        }
        tasks.runAtEntityDelayed(player, 60L, () -> {
            if (!player.isOnline()) {
                return;
            }
            player.sendMessage(messagesSupplier.get().component("update.available", Map.of(
                    "current", currentVersion,
                    "latest", info.tagName(),
                    "url", info.htmlUrl()
            )));
        });
    }

    public void evict(UUID uuid) {
        notifiedAdmins.remove(uuid);
    }

    public static boolean isValidRepo(String repo) {
        if (repo == null || repo.isBlank()) {
            return false;
        }
        return repo.matches("^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$");
    }

    public record CheckResult(UpdateInfo info, boolean updateAvailable, boolean cached, String error) {
    }
}
