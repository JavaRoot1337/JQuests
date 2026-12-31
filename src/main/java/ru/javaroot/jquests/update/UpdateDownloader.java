package ru.javaroot.jquests.update;

import ru.javaroot.jquests.platform.TaskRunner;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.zip.ZipFile;

public final class UpdateDownloader {

    private static final long MAX_JAR_BYTES = 50L * 1024L * 1024L;
    private static final int MAX_REDIRECTS = 5;
    private static final Set<String> ALLOWED_HOSTS = Set.of(
            "github.com",
            "api.github.com",
            "objects.githubusercontent.com",
            "release-assets.githubusercontent.com"
    );

    private final Path updateDir;
    private final String targetJarName;
    private final String currentVersion;
    private final TaskRunner tasks;
    private final Logger logger;
    private final HttpClient httpClient;
    private final AtomicBoolean downloading = new AtomicBoolean(false);

    public UpdateDownloader(Path updateDir, String targetJarName, String currentVersion,
                            TaskRunner tasks, Logger logger) {
        this.updateDir = updateDir;
        this.targetJarName = targetJarName;
        this.currentVersion = currentVersion;
        this.tasks = tasks;
        this.logger = logger;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
    }

    public boolean isDownloading() {
        return downloading.get();
    }

    public CompletableFuture<DownloadResult> downloadAsync(UpdateInfo info) {
        if (info == null || info.downloadUrl().isBlank()) {
            return CompletableFuture.completedFuture(DownloadResult.fail("no-asset"));
        }
        if (!info.fileName().toLowerCase(Locale.ROOT).endsWith(".jar")) {
            return CompletableFuture.completedFuture(DownloadResult.fail("not-jar"));
        }
        if (!isAllowedDownloadUrl(info.downloadUrl())) {
            return CompletableFuture.completedFuture(DownloadResult.fail("blocked-host"));
        }
        if (info.sizeBytes() > MAX_JAR_BYTES) {
            return CompletableFuture.completedFuture(DownloadResult.fail("too-large"));
        }
        if (!downloading.compareAndSet(false, true)) {
            return CompletableFuture.completedFuture(DownloadResult.fail("busy"));
        }

        CompletableFuture<DownloadResult> future = new CompletableFuture<>();
        tasks.runAsync(() -> {
            Path tempFile = null;
            try {
                Files.createDirectories(updateDir);
                tempFile = updateDir.resolve(targetJarName + ".tmp");
                HttpResponse<InputStream> response = openWithSafeRedirects(info.downloadUrl());
                if (response.statusCode() < 200 || response.statusCode() >= 300) {
                    future.complete(DownloadResult.fail("http-" + response.statusCode()));
                    return;
                }
                MessageDigest digest = MessageDigest.getInstance("SHA-256");
                long written = 0L;
                try (InputStream body = new DigestInputStream(response.body(), digest);
                     var out = Files.newOutputStream(tempFile)) {
                    byte[] buffer = new byte[8192];
                    int read;
                    while ((read = body.read(buffer)) >= 0) {
                        written += read;
                        if (written > MAX_JAR_BYTES) {
                            future.complete(DownloadResult.fail("too-large"));
                            return;
                        }
                        out.write(buffer, 0, read);
                    }
                }
                if (written <= 0L || (info.sizeBytes() > 0L && written != info.sizeBytes())) {
                    future.complete(DownloadResult.fail("size-mismatch"));
                    return;
                }
                String actualHash = HexFormat.of().formatHex(digest.digest());
                if (!info.sha256().isBlank() && !info.sha256().equalsIgnoreCase(actualHash)) {
                    future.complete(DownloadResult.fail("hash-mismatch"));
                    return;
                }
                if (!isValidPluginJar(tempFile)) {
                    future.complete(DownloadResult.fail("invalid-jar"));
                    return;
                }
                Path finalPath = updateDir.resolve(targetJarName);
                moveReplacing(tempFile, finalPath);
                tempFile = null;
                logger.info("Обновление JQuests " + info.tagName() + " скачано в " + finalPath);
                future.complete(DownloadResult.ok(finalPath, written));
            } catch (Exception ex) {
                logger.log(Level.WARNING, "Не удалось скачать обновление JQuests", ex);
                future.complete(DownloadResult.fail(ex.getClass().getSimpleName()));
            } finally {
                if (tempFile != null) {
                    try {
                        Files.deleteIfExists(tempFile);
                    } catch (IOException ignored) {
                    }
                }
                downloading.set(false);
            }
        });
        return future;
    }

    private HttpResponse<InputStream> openWithSafeRedirects(String startUrl) throws IOException, InterruptedException {
        String current = startUrl;
        for (int i = 0; i <= MAX_REDIRECTS; i++) {
            if (!isAllowedDownloadUrl(current)) {
                throw new IOException("Blocked redirect host");
            }
            HttpRequest request = HttpRequest.newBuilder(URI.create(current))
                    .timeout(Duration.ofSeconds(30))
                    .header("User-Agent", "JQuests/" + currentVersion)
                    .GET()
                    .build();
            HttpResponse<InputStream> response = httpClient.send(request, HttpResponse.BodyHandlers.ofInputStream());
            int code = response.statusCode();
            if (code == 301 || code == 302 || code == 303 || code == 307 || code == 308) {
                String location = response.headers().firstValue("Location").orElse("");
                response.body().close();
                if (location.isBlank()) {
                    throw new IOException("Empty redirect location");
                }
                current = URI.create(current).resolve(location).toString();
                continue;
            }
            return response;
        }
        throw new IOException("Too many redirects");
    }

    private static void moveReplacing(Path source, Path target) throws IOException {
        try {
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException ignored) {
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    public static boolean isAllowedDownloadUrl(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            return false;
        }
        try {
            URI uri = URI.create(rawUrl.trim());
            if (!"https".equalsIgnoreCase(uri.getScheme())) {
                return false;
            }
            String host = uri.getHost();
            return host != null && ALLOWED_HOSTS.contains(host.toLowerCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return false;
        }
    }

    public static boolean isValidPluginJar(Path path) {
        if (!Files.isRegularFile(path)) {
            return false;
        }
        try (InputStream in = Files.newInputStream(path)) {
            byte[] magic = in.readNBytes(4);
            if (magic.length < 4 || magic[0] != 'P' || magic[1] != 'K' || magic[2] != 3 || magic[3] != 4) {
                return false;
            }
        } catch (IOException ignored) {
            return false;
        }
        try (ZipFile zip = new ZipFile(path.toFile())) {
            return zip.getEntry("paper-plugin.yml") != null;
        } catch (IOException ignored) {
            return false;
        }
    }

    public record DownloadResult(boolean success, Path file, long bytes, String error) {
        static DownloadResult ok(Path file, long bytes) {
            return new DownloadResult(true, file, bytes, "");
        }

        static DownloadResult fail(String error) {
            return new DownloadResult(false, null, 0L, error);
        }
    }
}
