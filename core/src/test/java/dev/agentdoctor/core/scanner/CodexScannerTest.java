package dev.agentdoctor.core.scanner;

import dev.agentdoctor.core.model.AgentEnv;
import dev.agentdoctor.core.model.McpServer;
import dev.agentdoctor.core.model.Plugin;
import org.junit.jupiter.api.Test;
import org.tomlj.Toml;

import java.nio.file.Path;
import java.util.List;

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

    @Test
    void readsEnabledFlagAndEnv() {
        var toml = Toml.parse("""
                [mcp_servers.off]
                command = "cmd"
                enabled = false

                [mcp_servers.off.env]
                TOKEN = "abc"
                """);
        List<McpServer> servers = scanner.scanMcp(toml, Path.of("."));
        McpServer off = servers.stream().filter(m -> m.name().equals("off"))
                .findFirst().orElseThrow();
        assertFalse(off.enabled());
        assertEquals("abc", off.env().get("TOKEN"));
    }

    @Test
    void readsSkillsRulesAndHooks() throws Exception {
        Path home = Path.of("src/test/resources/fixtures/codex");
        AgentEnv env = scanner.scan(home);
        assertEquals(1, env.skills().size());
        assertEquals("demo", env.skills().get(0).name());
        assertEquals(1, env.rules().size());
        assertEquals("AGENTS.md", env.rules().get(0).name());
        assertEquals(1, env.hooks().size());
        assertEquals("pre_tool_use", env.hooks().get(0).event());
        assertEquals("echo codex-hook", env.hooks().get(0).command());
    }
}
