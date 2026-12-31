package ru.javaroot.jquests.update;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class GitHubReleaseParser {

    private GitHubReleaseParser() {
    }

    public static UpdateInfo pickLatest(String json, boolean includePrereleases) {
        if (json == null || json.isBlank()) {
            return null;
        }
        Object parsed = new MiniJsonReader(json).parse();
        List<Map<String, Object>> releases = new ArrayList<>();
        if (parsed instanceof List<?> list) {
            for (Object item : list) {
                if (item instanceof Map<?, ?> map) {
                    releases.add(castMap(map));
                }
            }
        } else if (parsed instanceof Map<?, ?> map) {
            releases.add(castMap(map));
        } else {
            return null;
        }

        UpdateInfo best = null;
        for (Map<String, Object> release : releases) {
            if (Boolean.TRUE.equals(release.get("draft"))) {
                continue;
            }
            boolean prerelease = Boolean.TRUE.equals(release.get("prerelease"));
            if (prerelease && !includePrereleases) {
                continue;
            }
            String tag = stringVal(release.get("tag_name"));
            if (tag.isEmpty()) {
                continue;
            }
            String version = VersionComparator.normalize(tag);
            String htmlUrl = stringVal(release.get("html_url"));
            String publishedAt = stringVal(release.get("published_at"));
            Map<String, Object> jarAsset = selectJarAsset(release.get("assets"));
            String downloadUrl = "";
            String fileName = "";
            long sizeBytes = 0L;
            String sha256 = "";
            if (jarAsset != null) {
                downloadUrl = stringVal(jarAsset.get("browser_download_url"));
                fileName = stringVal(jarAsset.get("name"));
                sizeBytes = longVal(jarAsset.get("size"));
                String digest = stringVal(jarAsset.get("digest"));
                if (digest.toLowerCase(Locale.ROOT).startsWith("sha256:")) {
                    sha256 = digest.substring("sha256:".length()).trim().toLowerCase(Locale.ROOT);
                }
            }
            UpdateInfo candidate = new UpdateInfo(
                    tag,
                    version,
                    downloadUrl,
                    fileName,
                    sizeBytes,
                    sha256,
                    htmlUrl,
                    prerelease,
                    publishedAt
            );
            if (best == null || VersionComparator.compare(candidate.version(), best.version()) > 0) {
                best = candidate;
            }
        }
        return best;
    }

    private static Map<String, Object> selectJarAsset(Object assetsObj) {
        if (!(assetsObj instanceof List<?> assets)) {
            return null;
        }
        Map<String, Object> fallback = null;
        for (Object item : assets) {
            if (!(item instanceof Map<?, ?> rawMap)) {
                continue;
            }
            Map<String, Object> asset = castMap(rawMap);
            String name = stringVal(asset.get("name")).toLowerCase(Locale.ROOT);
            if (!name.endsWith(".jar")) {
                continue;
            }
            if (name.endsWith("-sources.jar") || name.endsWith("-javadoc.jar")) {
                continue;
            }
            if (name.contains("jquests")) {
                return asset;
            }
            if (fallback == null) {
                fallback = asset;
            }
        }
        return fallback;
    }

    private static String stringVal(Object value) {
        return value instanceof String s ? s : "";
    }

    private static long longVal(Object value) {
        return value instanceof Number n ? n.longValue() : 0L;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> castMap(Map<?, ?> raw) {
        return (Map<String, Object>) raw;
    }

    private static final class MiniJsonReader {

        private final String src;
        private int pos;

        MiniJsonReader(String src) {
            this.src = src;
        }

        Object parse() {
            skipWhitespace();
            Object value = readValue();
            return value;
        }

        private Object readValue() {
            skipWhitespace();
            if (pos >= src.length()) {
                return null;
            }
            char c = src.charAt(pos);
            return switch (c) {
                case '{' -> readObject();
                case '[' -> readArray();
                case '"' -> readString();
                case 't' -> readLiteral("true", Boolean.TRUE);
                case 'f' -> readLiteral("false", Boolean.FALSE);
                case 'n' -> readLiteral("null", null);
                default -> readNumber();
            };
        }

        private Map<String, Object> readObject() {
            Map<String, Object> map = new LinkedHashMap<>();
            pos++;
            skipWhitespace();
            if (pos < src.length() && src.charAt(pos) == '}') {
                pos++;
                return map;
            }
            while (pos < src.length()) {
                skipWhitespace();
                if (pos >= src.length() || src.charAt(pos) != '"') {
                    return null;
                }
                String key = readString();
                skipWhitespace();
                if (pos >= src.length() || src.charAt(pos) != ':') {
                    return null;
                }
                pos++;
                Object val = readValue();
                map.put(key, val);
                skipWhitespace();
                if (pos < src.length() && src.charAt(pos) == ',') {
                    pos++;
                    continue;
                }
                if (pos < src.length() && src.charAt(pos) == '}') {
                    pos++;
                    return map;
                }
                return null;
            }
            return null;
        }

        private List<Object> readArray() {
            List<Object> list = new ArrayList<>();
            pos++;
            skipWhitespace();
            if (pos < src.length() && src.charAt(pos) == ']') {
                pos++;
                return list;
            }
            while (pos < src.length()) {
                Object val = readValue();
                list.add(val);
                skipWhitespace();
                if (pos < src.length() && src.charAt(pos) == ',') {
                    pos++;
                    continue;
                }
                if (pos < src.length() && src.charAt(pos) == ']') {
                    pos++;
                    return list;
                }
                return null;
            }
            return null;
        }

        private String readString() {
            pos++;
            StringBuilder out = new StringBuilder();
            while (pos < src.length()) {
                char c = src.charAt(pos++);
                if (c == '"') {
                    return out.toString();
                }
                if (c == '\\' && pos < src.length()) {
                    char esc = src.charAt(pos++);
                    switch (esc) {
                        case '"' -> out.append('"');
                        case '\\' -> out.append('\\');
                        case '/' -> out.append('/');
                        case 'b' -> out.append('\b');
                        case 'f' -> out.append('\f');
                        case 'n' -> out.append('\n');
                        case 'r' -> out.append('\r');
                        case 't' -> out.append('\t');
                        case 'u' -> {
                            if (pos + 4 <= src.length()) {
                                String hex = src.substring(pos, pos + 4);
                                try {
                                    out.append((char) Integer.parseInt(hex, 16));
                                    pos += 4;
                                } catch (NumberFormatException ignored) {
                                    out.append("\\u").append(hex);
                                    pos += 4;
                                }
                            }
                        }
                        default -> out.append(esc);
                    }
                } else {
                    out.append(c);
                }
            }
            return out.toString();
        }

        private Object readLiteral(String expected, Object value) {
            if (src.startsWith(expected, pos)) {
                pos += expected.length();
                return value;
            }
            pos = src.length();
            return null;
        }

        private Number readNumber() {
            int start = pos;
            while (pos < src.length()) {
                char c = src.charAt(pos);
                if (Character.isDigit(c) || c == '-' || c == '+' || c == '.' || c == 'e' || c == 'E') {
                    pos++;
                } else {
                    break;
                }
            }
            if (start == pos) {
                pos++;
                return null;
            }
            String raw = src.substring(start, pos);
            try {
                if (raw.indexOf('.') >= 0 || raw.indexOf('e') >= 0 || raw.indexOf('E') >= 0) {
                    return Double.parseDouble(raw);
                }
                return Long.parseLong(raw);
            } catch (NumberFormatException ignored) {
                return null;
            }
        }

        private void skipWhitespace() {
            while (pos < src.length() && Character.isWhitespace(src.charAt(pos))) {
                pos++;
            }
        }
    }
}
