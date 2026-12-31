package ru.javaroot.jquests.update;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GitHubReleaseParserTest {

    @Test
    void picksHighestStableJarIgnoringDraftAndPrerelease() {
        String json = """
                [
                  {
                    "tag_name": "v2.0.0-beta.1",
                    "draft": false,
                    "prerelease": true,
                    "html_url": "https://github.com/JavaRoot1337/JQuests/releases/tag/v2.0.0-beta.1",
                    "published_at": "2026-12-31T10:00:00Z",
                    "assets": [
                      {
                        "name": "JQuests-2.0.0-beta.1.jar",
                        "size": 12345,
                        "browser_download_url": "https://github.com/JavaRoot1337/JQuests/releases/download/v2.0.0-beta.1/JQuests-2.0.0-beta.1.jar"
                      }
                    ]
                  },
                  {
                    "tag_name": "v1.2.0",
                    "draft": true,
                    "prerelease": false,
                    "assets": []
                  },
                  {
                    "tag_name": "v1.1.0",
                    "draft": false,
                    "prerelease": false,
                    "html_url": "https://github.com/JavaRoot1337/JQuests/releases/tag/v1.1.0",
                    "published_at": "2026-12-30T10:00:00Z",
                    "assets": [
                      {
                        "name": "JQuests-1.1.0-sources.jar",
                        "size": 500,
                        "browser_download_url": "https://github.com/JavaRoot1337/JQuests/releases/download/v1.1.0/JQuests-1.1.0-sources.jar"
                      },
                      {
                        "name": "JQuests-1.1.0.jar",
                        "size": 300000,
                        "digest": "sha256:abcdef0123",
                        "browser_download_url": "https://github.com/JavaRoot1337/JQuests/releases/download/v1.1.0/JQuests-1.1.0.jar"
                      }
                    ]
                  }
                ]
                """;

        UpdateInfo stable = GitHubReleaseParser.pickLatest(json, false);
        assertNotNull(stable);
        assertEquals("v1.1.0", stable.tagName());
        assertEquals("1.1.0", stable.version());
        assertEquals("JQuests-1.1.0.jar", stable.fileName());
        assertEquals(300000L, stable.sizeBytes());
        assertEquals("abcdef0123", stable.sha256());

        UpdateInfo pre = GitHubReleaseParser.pickLatest(json, true);
        assertNotNull(pre);
        assertEquals("v2.0.0-beta.1", pre.tagName());
    }

    @Test
    void handlesEmptyOrMalformedJson() {
        assertNull(GitHubReleaseParser.pickLatest("", false));
        assertNull(GitHubReleaseParser.pickLatest("[]", false));
        assertNull(GitHubReleaseParser.pickLatest("{broken", false));
    }
}
