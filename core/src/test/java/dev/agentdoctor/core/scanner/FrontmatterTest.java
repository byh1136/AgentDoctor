package dev.agentdoctor.core.scanner;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class FrontmatterTest {

    @Test
    void parsesNameAndDescription() {
        String text = "---\nname: pdf\ndescription: Process PDF files\n---\n# Body\n";
        Map<String, String> m = Frontmatter.parse(text);
        assertEquals("pdf", m.get("name"));
        assertEquals("Process PDF files", m.get("description"));
    }

    @Test
    void returnsEmptyWhenNoFrontmatter() {
        assertTrue(Frontmatter.parse("# Just markdown").isEmpty());
    }

    @Test
    void ignoresLinesWithoutColon() {
        String text = "---\nname: x\nnonsense\n---\n";
        assertEquals(Map.of("name", "x"), Frontmatter.parse(text));
    }
}
