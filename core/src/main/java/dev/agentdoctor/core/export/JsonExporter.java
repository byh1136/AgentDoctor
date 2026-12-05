package dev.agentdoctor.core.export;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import dev.agentdoctor.core.model.AgentEnv;
import dev.agentdoctor.core.model.Findings;

import java.io.IOException;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class JsonExporter {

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
        root.put("app", Map.of("name", "AgentDoctor", "version", "0.1.0"));
        root.put("scannedAt", OffsetDateTime.now());
        root.put("host", Map.of(
                "os", System.getProperty("os.name", "unknown").toLowerCase(),
                "home", System.getProperty("user.home", "")));
        root.put("agents", agents);
        root.put("findings", findings);
        mapper.writeValue(file.toFile(), root);
    }
}
