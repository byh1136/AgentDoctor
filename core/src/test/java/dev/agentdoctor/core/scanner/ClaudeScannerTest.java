package dev.agentdoctor.core.scanner;

import dev.agentdoctor.core.model.AgentEnv;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ClaudeScannerTest {

    private final ClaudeScanner scanner = new ClaudeScanner();

    @Test
    void detectsInstallByDirectory() {
        Path home = Path.of("src/test/resources/fixtures/claude");
        assertTrue(scanner.isInstalled(home));

        Path empty = Path.of("src/test/resources/fixtures/none");
        assertFalse(scanner.isInstalled(empty));
    }

    @Test
    void readsSkillsFromGlobalDirectory() throws Exception {
        Path home = Path.of("src/test/resources/fixtures/claude");
        AgentEnv env = scanner.scanSkillsOnly(home);
        assertEquals(1, env.skills().size());
        assertEquals("pdf", env.skills().get(0).name());
        assertEquals("Process PDF files", env.skills().get(0).description());
    }
}
