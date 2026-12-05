package dev.agentdoctor.core.probe;

import dev.agentdoctor.core.model.McpServer;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class McpProberTest {

    private final McpProber prober = new McpProber(Duration.ofSeconds(1));

    @Test
    void missingCommandIsUnreachable() {
        McpServer server = new McpServer(
                "x", "stdio", "definitely-not-a-real-command-xyz-123", null, Path.of("."));
        assertEquals(McpProber.Status.UNREACHABLE, prober.probe(server).status());
    }

    @Test
    void invalidUrlIsUnreachable() {
        McpServer server = new McpServer(
                "x", "http", null, "http://127.0.0.1:1/mcp", Path.of("."));
        assertEquals(McpProber.Status.UNREACHABLE, prober.probe(server).status());
    }

    @Test
    void missingConfigIsUnknown() {
        McpServer server = new McpServer(
                "x", "stdio", null, null, Path.of("."));
        assertEquals(McpProber.Status.UNKNOWN, prober.probe(server).status());
    }

    @Test
    void disabledServerIsNotProbed() {
        McpServer server = new McpServer(
                "x", "stdio", "definitely-not-a-real-command-xyz-123", null,
                List.of("definitely-not-a-real-command-xyz-123"), Map.of(), false, Path.of("."));
        McpProber.ProbeResult result = prober.probe(server);
        assertEquals(McpProber.Status.DISABLED, result.status());
    }
}
