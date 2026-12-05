package dev.agentdoctor.ui.view;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ItemDescriptionCatalogTest {

    @Test
    void explainsKnownMcpByName() {
        ItemDescriptionCatalog.Description description =
                ItemDescriptionCatalog.mcp("context7", "stdio");

        assertTrue(description.summary().contains("文档"));
        assertTrue(description.details().size() >= 2);
    }

    @Test
    void returnsUsefulFallbackForUnknownItems() {
        ItemDescriptionCatalog.Description description =
                ItemDescriptionCatalog.plugin("custom-plugin", "claude");

        assertTrue(description.summary().contains("扩展"));
        assertTrue(description.details().size() >= 1);
    }
}
