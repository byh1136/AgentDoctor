package dev.agentdoctor.ui.view;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SecretRedactorTest {

    @Test
    void masksTokenValuesInPreviewOnly() {
        String input = "{\"ANTHROPIC_AUTH_TOKEN\": \"sk-example-secret\"}";

        String redacted = SecretRedactor.redact(input);

        assertFalse(redacted.contains("sk-example-secret"));
        assertTrue(redacted.contains("[已隐藏]"));
    }
}
