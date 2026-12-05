package dev.agentdoctor.core.scanner;

import java.util.LinkedHashMap;
import java.util.Map;

public final class Frontmatter {

    private Frontmatter() {}

    public static Map<String, String> parse(String text) {
        Map<String, String> result = new LinkedHashMap<>();
        if (text == null || !text.startsWith("---")) {
            return result;
        }
        int end = text.indexOf("\n---", 3);
        if (end < 0) {
            return result;
        }
        String block = text.substring(3, end);
        for (String line : block.split("\n")) {
            int colon = line.indexOf(':');
            if (colon > 0) {
                result.put(line.substring(0, colon).trim(), line.substring(colon + 1).trim());
            }
        }
        return result;
    }
}
