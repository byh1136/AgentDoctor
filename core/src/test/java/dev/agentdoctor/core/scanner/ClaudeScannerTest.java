package dev.agentdoctor.core.scanner;

import dev.agentdoctor.core.model.AgentEnv;
import dev.agentdoctor.core.model.McpServer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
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

    @Test
    void readsMcpServersFromClaudeJson() throws Exception {
        Path home = Path.of("src/test/resources/fixtures/claude");
        AgentEnv env = scanner.scan(home);
        assertEquals(2, env.mcpServers().size());
        assertEquals("github", env.mcpServers().get(0).name());
        assertEquals("stdio", env.mcpServers().get(0).transport());
        assertEquals("npx -y @modelcontextprotocol/server-github",
                env.mcpServers().get(0).command());
        assertEquals("http", env.mcpServers().get(1).transport());
        assertEquals("https://mcp.context7.com/mcp", env.mcpServers().get(1).url());
    }

    @Test
    void readsRulesAndPlugins() throws Exception {
        Path home = Path.of("src/test/resources/fixtures/claude");
        AgentEnv env = scanner.scan(home);
        assertEquals(1, env.rules().size());
        assertEquals("CLAUDE.md", env.rules().get(0).name());
        assertTrue(env.plugins().stream().anyMatch(p -> p.name().equals("store")));
    }

    @Test
    void readsDisabledListAndEnv(@TempDir Path home) throws Exception {
        Files.writeString(home.resolve(".claude.json"), """
                {"disabledMcpServers": ["off"],
                 "mcpServers": {
                   "off": {"type": "stdio", "command": "cmd", "args": ["/c", "npx"],
                           "env": {"TOKEN": "abc"}}
                 }}
                """);
        var servers = scanner.scanMcp(home);
        McpServer off = servers.get(0);
        assertFalse(off.enabled());
        assertEquals("abc", off.env().get("TOKEN"));
    }

    @Test
    void readsHooksFromSettings() throws Exception {
        Path home = Path.of("src/test/resources/fixtures/claude");
        AgentEnv env = scanner.scan(home);
        assertEquals(1, env.hooks().size());
        assertEquals("PreToolUse", env.hooks().get(0).event());
        assertEquals("Bash", env.hooks().get(0).matcher());
        assertEquals("echo pre-tool", env.hooks().get(0).command());
    }
}
