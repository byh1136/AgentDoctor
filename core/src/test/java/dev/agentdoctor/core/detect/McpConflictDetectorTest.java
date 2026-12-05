package dev.agentdoctor.core.detect;

import dev.agentdoctor.core.model.*;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class McpConflictDetectorTest {

    @Test
    void detectsDifferentCommands() {
        AgentEnv a = env("claude", mcp("github", "npx -y old"));
        AgentEnv b = env("codex", mcp("github", "npx -y new"));
        List<McpConflict> result = new McpConflictDetector().detect(List.of(a, b));
        assertEquals(1, result.size());
        assertEquals("github", result.get(0).name());
        assertEquals(2, result.get(0).definitions().size());
    }

    @Test
    void ignoresSameDefinition() {
        AgentEnv a = env("claude", mcp("github", "npx -y same"));
        AgentEnv b = env("codex", mcp("github", "npx -y same"));
        assertTrue(new McpConflictDetector().detect(List.of(a, b)).isEmpty());
    }

    private McpServer mcp(String name, String command) {
        return new McpServer(name, "stdio", command, null, Path.of("."));
    }

    private AgentEnv env(String id, McpServer mcp) {
        return new AgentEnv(id, id, Path.of("."), true,
                List.of(), List.of(mcp), List.of(), List.of(), List.of(), List.of());
    }
}
