package dev.agentdoctor.core.export;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import dev.agentdoctor.core.AppVersion;
import dev.agentdoctor.core.model.AgentEnv;
import dev.agentdoctor.core.model.Findings;
import dev.agentdoctor.core.model.McpServer;

import java.io.IOException;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

public final class JsonExporter {

    private static final String REDACTED = "[已隐藏]";
    private static final Pattern SENSITIVE_KEY = Pattern.compile(
            "(?i).*(token|password|secret|api[_-]?key|access[_-]?key).*");

    private final ObjectMapper mapper;

    public JsonExporter() {
        mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        SimpleModule pathModule = new SimpleModule();
        pathModule.addSerializer(Path.class, ToStringSerializer.instance);
        mapper.registerModule(pathModule);
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        mapper.enable(SerializationFeature.INDENT_OUTPUT);
    }

    public void export(Path file, List<AgentEnv> agents, Findings findings) throws IOException {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("schemaVersion", 1);
        root.put("app", Map.of("name", "AgentDoctor", "version", AppVersion.VALUE));
        root.put("scannedAt", OffsetDateTime.now());
        root.put("host", Map.of(
                "os", System.getProperty("os.name", "unknown").toLowerCase(),
                "home", System.getProperty("user.home", "")));
        root.put("agents", agents.stream().map(this::redactAgent).toList());
        root.put("findings", findings);
        mapper.writeValue(file.toFile(), root);
    }

    private AgentEnv redactAgent(AgentEnv agent) {
        List<McpServer> servers = new ArrayList<>();
        for (McpServer server : agent.mcpServers()) {
            Map<String, String> env = new LinkedHashMap<>();
            server.env().forEach((key, value) -> env.put(key,
                    isSensitiveKey(key) ? REDACTED : value));
            servers.add(new McpServer(server.name(), server.transport(), server.command(), server.url(),
                    server.args(), env, server.enabled(), server.sourceFile()));
        }
        return new AgentEnv(agent.agentId(), agent.displayName(), agent.root(), agent.installed(),
                agent.skills(), servers, agent.rules(), agent.plugins(), agent.hooks(), agent.issues());
    }

    private boolean isSensitiveKey(String key) {
        return key != null && SENSITIVE_KEY.matcher(key.toLowerCase(Locale.ROOT)).matches();
    }
}
