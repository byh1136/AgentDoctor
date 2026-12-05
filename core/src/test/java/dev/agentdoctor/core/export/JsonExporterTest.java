package dev.agentdoctor.core.export;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.agentdoctor.core.model.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class JsonExporterTest {

    @Test
    void writesSchemaVersionAgentsAndFindings(@TempDir Path temp) throws Exception {
        AgentEnv env = new AgentEnv("claude", "Claude Code", Path.of("C:/x"), true,
                List.of(new Skill("pdf", "", Path.of("C:/x/pdf"))),
                List.of(), List.of(), List.of(), List.of(), List.of());
        Findings findings = new Findings(
                List.of(new DuplicateSkill("pdf", List.of("claude", "opencode"))),
                List.of(new McpConflict("github", Map.of("claude", "a", "codex", "b"))));

        Path file = temp.resolve("report.json");
        new JsonExporter().export(file, List.of(env), findings);

        JsonNode root = new ObjectMapper().readTree(Files.readString(file));
        assertEquals(1, root.path("schemaVersion").asInt());
        assertEquals("AgentDoctor", root.path("app").path("name").asText());
        assertEquals(1, root.path("agents").size());
        assertEquals("claude", root.path("agents").get(0).path("agentId").asText());
        assertEquals(1, root.path("findings").path("duplicateSkills").size());
    }

    @Test
    void redactsSensitiveMcpEnvironmentValuesAndExportsCurrentVersion(@TempDir Path temp) throws Exception {
        McpServer server = new McpServer(
                "github", "stdio", "node", null, List.of("server.js"),
                Map.of("TOKEN", "secret-token", "API_KEY", "secret-key", "MODE", "readonly"),
                true, Path.of("C:/x/config.json"));
        AgentEnv env = new AgentEnv("claude", "Claude Code", Path.of("C:/x"), true,
                List.of(), List.of(server), List.of(), List.of(), List.of(), List.of());

        Path file = temp.resolve("report.json");
        new JsonExporter().export(file, List.of(env), new Findings(List.of(), List.of()));

        JsonNode root = new ObjectMapper().readTree(Files.readString(file));
        JsonNode exportedEnv = root.path("agents").get(0).path("mcpServers").get(0).path("env");
        assertEquals("0.1.3", root.path("app").path("version").asText());
        assertEquals("[已隐藏]", exportedEnv.path("TOKEN").asText());
        assertEquals("[已隐藏]", exportedEnv.path("API_KEY").asText());
        assertEquals("readonly", exportedEnv.path("MODE").asText());
        assertFalse(Files.readString(file).contains("secret-token"));
        assertFalse(Files.readString(file).contains("secret-key"));
    }
}
