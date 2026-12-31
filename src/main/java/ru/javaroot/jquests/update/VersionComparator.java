package ru.javaroot.jquests.update;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class VersionComparator {

    private VersionComparator() {
    }

    public static String normalize(String raw) {
        if (raw == null) {
            return "";
        }
        String trimmed = raw.trim();
        if (trimmed.startsWith("v") || trimmed.startsWith("V")) {
            trimmed = trimmed.substring(1).trim();
        }
        int buildIdx = trimmed.indexOf('+');
        if (buildIdx >= 0) {
            trimmed = trimmed.substring(0, buildIdx);
        }
        return trimmed;
    }

    public static int compare(String leftRaw, String rightRaw) {
        String left = normalize(leftRaw);
        String right = normalize(rightRaw);
        if (left.equals(right)) {
            return 0;
        }
        String[] leftParts = splitPreRelease(left);
        String[] rightParts = splitPreRelease(right);

        List<Integer> leftNums = parseCore(leftParts[0]);
        List<Integer> rightNums = parseCore(rightParts[0]);
        int maxLen = Math.max(leftNums.size(), rightNums.size());
        for (int i = 0; i < maxLen; i++) {
            int l = i < leftNums.size() ? leftNums.get(i) : 0;
            int r = i < rightNums.size() ? rightNums.get(i) : 0;
            if (l != r) {
                return Integer.compare(l, r);
            }
        }
        String leftPre = leftParts[1];
        String rightPre = rightParts[1];
        if (leftPre.isEmpty() && rightPre.isEmpty()) {
            return 0;
        }
        if (leftPre.isEmpty()) {
            return 1;
        }
        if (rightPre.isEmpty()) {
            return -1;
        }
        return comparePreRelease(leftPre, rightPre);
    }

    public static boolean isNewer(String candidate, String current) {
        return compare(candidate, current) > 0;
    }

    private static String[] splitPreRelease(String version) {
        int dash = version.indexOf('-');
        if (dash < 0) {
            return new String[]{version, ""};
        }
        return new String[]{version.substring(0, dash), version.substring(dash + 1)};
    }

    private static List<Integer> parseCore(String core) {
        List<Integer> nums = new ArrayList<>();
        if (core.isEmpty()) {
            return nums;
        }
        for (String token : core.split("\\.")) {
            StringBuilder digits = new StringBuilder();
            for (int i = 0; i < token.length(); i++) {
                char c = token.charAt(i);
                if (Character.isDigit(c)) {
                    digits.append(c);
                } else {
                    break;
                }
            }
            if (!digits.isEmpty()) {
                try {
                    nums.add(Integer.parseInt(digits.toString()));
                } catch (NumberFormatException ignored) {
                    nums.add(0);
                }
            }
        }
        return nums;
    }

    private static int comparePreRelease(String left, String right) {
        String[] lTokens = left.toLowerCase(Locale.ROOT).split("\\.");
        String[] rTokens = right.toLowerCase(Locale.ROOT).split("\\.");
        int len = Math.max(lTokens.length, rTokens.length);
        for (int i = 0; i < len; i++) {
            if (i >= lTokens.length) {
                return -1;
            }
            if (i >= rTokens.length) {
                return 1;
            }
            String lt = lTokens[i];
            String rt = rTokens[i];
            if (lt.equals(rt)) {
                continue;
            }
            Integer ln = tryParseInt(lt);
            Integer rn = tryParseInt(rt);
            if (ln != null && rn != null) {
                return Integer.compare(ln, rn);
            }
            if (ln != null) {
                return -1;
            }
            if (rn != null) {
                return 1;
            }
            return lt.compareTo(rt);
        }
        return 0;
    }

    private static Integer tryParseInt(String raw) {
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }
}
