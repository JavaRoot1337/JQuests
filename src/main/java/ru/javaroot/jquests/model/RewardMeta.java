package ru.javaroot.jquests.model;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public record RewardMeta(
        int fireworkPower,
        boolean noExplosion,
        Map<String, Integer> storedEnchants,
        String customName
) {
    public static final RewardMeta EMPTY = new RewardMeta(0, false, Collections.emptyMap(), "");

    public boolean isEmpty() {
        return fireworkPower <= 0
                && !noExplosion
                && (storedEnchants == null || storedEnchants.isEmpty())
                && (customName == null || customName.isEmpty());
    }

    public String toJson() {
        if (isEmpty()) {
            return "{}";
        }
        StringBuilder sb = new StringBuilder("{");
        boolean first = true;
        if (fireworkPower > 0) {
            sb.append("\"fireworkPower\":").append(fireworkPower);
            first = false;
        }
        if (noExplosion) {
            if (!first) {
                sb.append(',');
            }
            sb.append("\"noExplosion\":true");
            first = false;
        }
        if (storedEnchants != null && !storedEnchants.isEmpty()) {
            if (!first) {
                sb.append(',');
            }
            sb.append("\"storedEnchants\":{");
            boolean eFirst = true;
            for (Map.Entry<String, Integer> entry : storedEnchants.entrySet()) {
                if (!eFirst) {
                    sb.append(',');
                }
                sb.append('"').append(escape(entry.getKey())).append("\":").append(entry.getValue());
                eFirst = false;
            }
            sb.append('}');
            first = false;
        }
        if (customName != null && !customName.isEmpty()) {
            if (!first) {
                sb.append(',');
            }
            sb.append("\"customName\":\"").append(escape(customName)).append('"');
        }
        sb.append('}');
        return sb.toString();
    }

    public static RewardMeta fromJson(String json) {
        if (json == null || json.isBlank() || json.equals("{}")) {
            return EMPTY;
        }
        int power = 0;
        boolean noExp = json.contains("\"noExplosion\":true");
        int pIdx = json.indexOf("\"fireworkPower\":");
        if (pIdx >= 0) {
            int start = pIdx + "\"fireworkPower\":".length();
            int end = start;
            while (end < json.length() && Character.isDigit(json.charAt(end))) {
                end++;
            }
            if (end > start) {
                power = Integer.parseInt(json.substring(start, end));
            }
        }
        Map<String, Integer> enchants = new LinkedHashMap<>();
        int eIdx = json.indexOf("\"storedEnchants\":{");
        if (eIdx >= 0) {
            int start = eIdx + "\"storedEnchants\":{".length();
            int end = json.indexOf('}', start);
            if (end > start) {
                String body = json.substring(start, end);
                for (String pair : body.split(",")) {
                    int colon = pair.indexOf(':');
                    if (colon > 0) {
                        String key = pair.substring(0, colon).trim().replace("\"", "");
                        String val = pair.substring(colon + 1).trim();
                        try {
                            enchants.put(key, Integer.parseInt(val));
                        } catch (NumberFormatException ignored) {
                        }
                    }
                }
            }
        }
        String customName = "";
        int nIdx = json.indexOf("\"customName\":\"");
        if (nIdx >= 0) {
            int start = nIdx + "\"customName\":\"".length();
            StringBuilder out = new StringBuilder();
            boolean esc = false;
            for (int i = start; i < json.length(); i++) {
                char c = json.charAt(i);
                if (esc) {
                    out.append(c);
                    esc = false;
                } else if (c == '\\') {
                    esc = true;
                } else if (c == '"') {
                    break;
                } else {
                    out.append(c);
                }
            }
            customName = out.toString();
        }
        return new RewardMeta(power, noExp, enchants.isEmpty() ? Collections.emptyMap() : enchants, customName);
    }

    private static String escape(String raw) {
        return raw.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
