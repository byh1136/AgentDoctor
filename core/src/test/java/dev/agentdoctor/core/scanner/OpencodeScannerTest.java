package dev.agentdoctor.core.scanner;

import dev.agentdoctor.core.model.AgentEnv;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class OpencodeScannerTest {

    private final OpencodeScanner scanner = new OpencodeScanner();

    @Test
    void scansAllSupportedCategories() throws Exception {
        Path home = Path.of("src/test/resources/fixtures/opencode");
        AgentEnv env = scanner.scan(home);

        assertEquals(2, env.mcpServers().size());
        assertEquals("npx -y @modelcontextprotocol/server-github",
                env.mcpServers().stream().filter(m -> m.name().equals("github"))
                        .findFirst().orElseThrow().command());
        assertEquals("https://mcp.context7.com/mcp",
                env.mcpServers().stream().filter(m -> m.name().equals("context7"))
                        .findFirst().orElseThrow().url());

        assertEquals(1, env.skills().size());
        assertEquals("pdf", env.skills().get(0).name());

        assertEquals(1, env.rules().size());
        assertEquals("AGENTS.md", env.rules().get(0).name());

        assertEquals(2, env.plugins().size());
        assertTrue(env.plugins().stream().anyMatch(p -> p.name().equals("demo-plugin")));
        assertTrue(env.plugins().stream().anyMatch(p -> p.name().equals("dir-plugin")));

        assertTrue(env.hooks().isEmpty());
    }
}
