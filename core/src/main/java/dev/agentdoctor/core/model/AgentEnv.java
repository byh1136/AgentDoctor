package dev.agentdoctor.core.model;

import java.nio.file.Path;
import java.util.List;

public record AgentEnv(
        String agentId,
        String displayName,
        Path root,
        boolean installed,
        List<Skill> skills,
        List<McpServer> mcpServers,
        List<ConfigFile> rules,
        List<Plugin> plugins,
        List<Hook> hooks,
        List<ScanIssue> issues
) {

    public AgentEnv {
        skills = skills == null ? List.of() : List.copyOf(skills);
        mcpServers = mcpServers == null ? List.of() : List.copyOf(mcpServers);
        rules = rules == null ? List.of() : List.copyOf(rules);
        plugins = plugins == null ? List.of() : List.copyOf(plugins);
        hooks = hooks == null ? List.of() : List.copyOf(hooks);
        issues = issues == null ? List.of() : List.copyOf(issues);
    }

    public static AgentEnv notInstalled(String agentId, String displayName, Path root) {
        return new AgentEnv(agentId, displayName, root, false,
                List.of(), List.of(), List.of(), List.of(), List.of(), List.of());
    }
}
