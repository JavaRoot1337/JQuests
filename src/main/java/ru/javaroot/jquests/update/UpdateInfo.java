package ru.javaroot.jquests.update;

public record UpdateInfo(
        String tagName,
        String version,
        String downloadUrl,
        String fileName,
        long sizeBytes,
        String sha256,
        String htmlUrl,
        boolean prerelease,
        String publishedAt
) {
}
