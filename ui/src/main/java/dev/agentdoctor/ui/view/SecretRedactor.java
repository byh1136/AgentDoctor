package dev.agentdoctor.ui.view;

import java.util.regex.Pattern;

final class SecretRedactor {

    private static final Pattern SECRET_ASSIGNMENT = Pattern.compile(
            "(?i)([\\\"']?[A-Z0-9_.-]*(?:TOKEN|PASSWORD|SECRET|API[_-]?KEY|ACCESS[_-]?KEY)[A-Z0-9_.-]*[\\\"']?\\s*[:=]\\s*[\\\"']?)([^\\\"'\\r\\n,}]+)([\\\"']?)");

    private SecretRedactor() {
    }

    static String redact(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        return SECRET_ASSIGNMENT.matcher(text).replaceAll("$1[已隐藏]$3");
    }
}
