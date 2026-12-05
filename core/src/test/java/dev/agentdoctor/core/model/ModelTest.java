package dev.agentdoctor.core.model;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ModelTest {

    @Test
    void recordsKeepTheirValues() {
        Path p = Path.of("C:/tmp/skill");
        Skill skill = new Skill("pdf", "process pdfs", p);
        assertEquals("pdf", skill.name());
        assertEquals("process pdfs", skill.description());
        assertEquals(p, skill.path());

        McpServer mcp = new McpServer("github", "stdio", "npx -y x", null, p);
        assertEquals("github", mcp.name());
        assertEquals("stdio", mcp.transport());
        assertEquals("npx -y x", mcp.command());
        assertNull(mcp.url());
    }

    @Test
    void agentEnvFactoryForNotInstalledHasEmptyLists() {
        AgentEnv env = AgentEnv.notInstalled("claude", "Claude Code", Path.of("C:/tmp"));
        assertFalse(env.installed());
        assertTrue(env.skills().isEmpty());
        assertTrue(env.mcpServers().isEmpty());
        assertTrue(env.rules().isEmpty());
        assertTrue(env.plugins().isEmpty());
        assertTrue(env.hooks().isEmpty());
        assertTrue(env.issues().isEmpty());
    }

    @Test
    void findingsHoldLists() {
        DuplicateSkill d = new DuplicateSkill("pdf", List.of("claude", "opencode"));
        McpConflict c = new McpConflict("github", Map.of("claude", "a", "codex", "b"));
        Findings f = new Findings(List.of(d), List.of(c));
        assertEquals(1, f.duplicateSkills().size());
        assertEquals(1, f.mcpConflicts().size());
    }
}
