package dev.agentdoctor.core.scanner;

import dev.agentdoctor.core.model.AgentEnv;
import dev.agentdoctor.core.model.McpServer;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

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

    @Test
    void readsEnabledFlagAndEnvironment() throws Exception {
        var mapper = new com.fasterxml.jackson.databind.ObjectMapper();
        var root = mapper.readTree("""
                {"mcp": {
                  "off": {
                    "type": "local",
                    "command": ["cmd", "/c", "npx"],
                    "enabled": false,
                    "environment": {"TOKEN": "abc"}
                  }
                }}
                """);
        List<McpServer> servers = scanner.scanMcp(root, Path.of("."));
        McpServer off = servers.get(0);
        assertFalse(off.enabled());
        assertEquals("abc", off.env().get("TOKEN"));
        assertEquals(List.of("cmd", "/c", "npx"), off.args());
    }

    @Test
    void flattensNestedServersAndHonorsDisabledFlag() throws Exception {
        var mapper = new com.fasterxml.jackson.databind.ObjectMapper();
        var root = mapper.readTree("""
                {"mcp": {"servers": {
                  "win": {"type": "local", "command": ["cmd"], "disabled": true}
                }}}
                """);
        List<McpServer> servers = scanner.scanMcp(root, Path.of("."));
        assertEquals(1, servers.size());
        assertEquals("win", servers.get(0).name());
        assertFalse(servers.get(0).enabled());
    }
}
