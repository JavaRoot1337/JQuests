package ru.javaroot.jquests.update;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.*;

class UpdateDownloaderTest {

    @Test
    void validatesAllowedGithubHostsAndRepoNames() {
        assertTrue(UpdateChecker.isValidRepo("JavaRoot1337/JQuests"));
        assertFalse(UpdateChecker.isValidRepo("../evil/repo"));
        assertFalse(UpdateChecker.isValidRepo("onlyone"));

        assertTrue(UpdateDownloader.isAllowedDownloadUrl(
                "https://github.com/JavaRoot1337/JQuests/releases/download/v1.0.0/JQuests-1.0.0.jar"));
        assertTrue(UpdateDownloader.isAllowedDownloadUrl(
                "https://objects.githubusercontent.com/github-production-release-asset/123"));
        assertTrue(UpdateDownloader.isAllowedDownloadUrl(
                "https://release-assets.githubusercontent.com/asset.jar"));
        assertFalse(UpdateDownloader.isAllowedDownloadUrl("http://github.com/a/b.jar"));
        assertFalse(UpdateDownloader.isAllowedDownloadUrl("https://evil.example/JQuests.jar"));
        assertFalse(UpdateDownloader.isAllowedDownloadUrl("file:///etc/passwd"));
    }

    @Test
    void verifiesPluginJarMagicAndManifest(@TempDir Path dir) throws IOException {
        Path fake = dir.resolve("fake.jar");
        Files.writeString(fake, "not a jar");
        assertFalse(UpdateDownloader.isValidPluginJar(fake));

        Path noManifest = dir.resolve("empty.jar");
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(noManifest))) {
            zip.putNextEntry(new ZipEntry("hello.txt"));
            zip.write("hi".getBytes());
            zip.closeEntry();
        }
        assertFalse(UpdateDownloader.isValidPluginJar(noManifest));

        Path valid = dir.resolve("valid.jar");
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(valid))) {
            zip.putNextEntry(new ZipEntry("paper-plugin.yml"));
            zip.write("name: JQuests\n".getBytes());
            zip.closeEntry();
        }
        assertTrue(UpdateDownloader.isValidPluginJar(valid));
    }
}
