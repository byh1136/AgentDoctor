package dev.agentdoctor.core.detect;

import dev.agentdoctor.core.model.AgentEnv;
import dev.agentdoctor.core.model.McpConflict;
import dev.agentdoctor.core.model.McpServer;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class McpConflictDetector {

    public List<McpConflict> detect(List<AgentEnv> agents) {
        Map<String, Map<String, String>> byName = new LinkedHashMap<>();
        for (AgentEnv agent : agents) {
            for (McpServer mcp : agent.mcpServers()) {
                byName.computeIfAbsent(mcp.name(), k -> new LinkedHashMap<>())
                        .put(agent.agentId(), normalize(mcp));
            }
        }
        return byName.entrySet().stream()
                .filter(e -> e.getValue().size() >= 2)
                .filter(e -> new HashSet<>(e.getValue().values()).size() > 1)
                .map(e -> new McpConflict(e.getKey(), e.getValue()))
                .toList();
    }

    private String normalize(McpServer mcp) {
        String definition = mcp.command() != null ? mcp.command() : mcp.url();
        if (definition == null) {
            return "";
        }
        return definition.trim().toLowerCase().replace('\\', '/');
    }
}
