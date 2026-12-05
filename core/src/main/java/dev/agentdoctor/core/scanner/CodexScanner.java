package dev.agentdoctor.core.scanner;

import dev.agentdoctor.core.model.AgentEnv;
import dev.agentdoctor.core.model.McpServer;
import dev.agentdoctor.core.model.Plugin;
import org.tomlj.Toml;
import org.tomlj.TomlParseResult;
import org.tomlj.TomlTable;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class CodexScanner implements AgentScanner {

    @Override
    public String agentId() { return "codex"; }

    @Override
    public String displayName() { return "Codex"; }

    @Override
    public boolean isInstalled(Path home) {
        return Files.isDirectory(home.resolve(".codex"));
    }

    @Override
    public AgentEnv scan(Path home) {
        TomlParseResult toml = parse(home.resolve(".codex/config.toml"));
        return new AgentEnv(agentId(), displayName(), home, true,
                List.of(), scanMcp(toml, home), List.of(),
                scanPlugins(toml, home), List.of(), List.of());
    }

    TomlParseResult parse(Path file) {
        if (!Files.isRegularFile(file)) {
            return Toml.parse("");
        }
        try {
            return Toml.parse(file);
        } catch (Exception e) {
            return Toml.parse("");
        }
    }

    List<McpServer> scanMcp(TomlParseResult toml, Path home) {
        TomlTable table = toml.getTable("mcp_servers");
        if (table == null) {
            return List.of();
        }
        Path source = home.resolve(".codex/config.toml");
        List<McpServer> result = new ArrayList<>();
        for (String name : table.keySet()) {
            TomlTable server = table.getTable(name);
            if (server == null) continue;
            String command = server.getString("command");
            if (command != null && server.getArray("args") != null) {
                command = command + " " + server.getArray("args").toList().stream()
                        .map(String::valueOf).collect(Collectors.joining(" "));
            }
            String url = server.getString("url");
            String transport = url != null ? "http" : "stdio";
            result.add(new McpServer(name, transport, command, url, source));
        }
        return result;
    }

    List<Plugin> scanPlugins(TomlParseResult toml, Path home) {
        TomlTable table = toml.getTable("plugins");
        if (table == null) {
            return List.of();
        }
        Path source = home.resolve(".codex/config.toml");
        List<Plugin> result = new ArrayList<>();
        for (String key : table.keySet()) {
            String name = key;
            String marketplace = "";
            int at = key.indexOf('@');
            if (at > 0) {
                name = key.substring(0, at);
                marketplace = key.substring(at + 1);
            }
            result.add(new Plugin(name, marketplace, source));
        }
        return result;
    }
}
