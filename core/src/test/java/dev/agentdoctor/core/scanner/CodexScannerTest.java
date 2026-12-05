package dev.agentdoctor.core.scanner;

import dev.agentdoctor.core.model.AgentEnv;
import dev.agentdoctor.core.model.McpServer;
import dev.agentdoctor.core.model.Plugin;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class CodexScannerTest {

    private final CodexScanner scanner = new CodexScanner();

    @Test
    void readsMcpAndPluginsFromToml() throws Exception {
        Path home = Path.of("src/test/resources/fixtures/codex");
        AgentEnv env = scanner.scan(home);

        assertEquals(2, env.mcpServers().size());
        McpServer github = env.mcpServers().stream()
                .filter(m -> m.name().equals("github")).findFirst().orElseThrow();
        assertEquals("stdio", github.transport());
        assertEquals("npx -y @modelcontextprotocol/server-github", github.command());

        McpServer context7 = env.mcpServers().stream()
                .filter(m -> m.name().equals("context7")).findFirst().orElseThrow();
        assertEquals("http", context7.transport());
        assertEquals("https://mcp.context7.com/mcp", context7.url());

        assertEquals(1, env.plugins().size());
        Plugin plugin = env.plugins().get(0);
        assertEquals("demo", plugin.name());
        assertEquals("openai-bundled", plugin.source());
    }
}
