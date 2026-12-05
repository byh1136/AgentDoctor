package dev.agentdoctor.core.scanner;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.agentdoctor.core.model.AgentEnv;
import dev.agentdoctor.core.model.ConfigFile;
import dev.agentdoctor.core.model.Hook;
import dev.agentdoctor.core.model.McpServer;
import dev.agentdoctor.core.model.Plugin;
import dev.agentdoctor.core.model.Skill;
import org.tomlj.Toml;
import org.tomlj.TomlParseResult;
import org.tomlj.TomlTable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Optional;

public class CodexScanner implements AgentScanner {

    private final ObjectMapper mapper = new ObjectMapper();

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
                scanSkills(home), scanMcp(toml, home), scanRules(home),
                scanPlugins(toml, home), scanHooks(home), List.of());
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

    List<Skill> scanSkills(Path home) {
        Path dir = home.resolve(".codex/skills");
        if (!Files.isDirectory(dir)) {
            return List.of();
        }
        List<Skill> result = new ArrayList<>();
        try (var stream = Files.list(dir)) {
            stream.filter(Files::isDirectory)
                    .forEach(skillDir -> readSkill(skillDir).ifPresent(result::add));
        } catch (IOException ignored) {
        }
        return result;
    }

    private Optional<Skill> readSkill(Path skillDir) {
        Path md = Files.isRegularFile(skillDir.resolve("SKILL.md"))
                ? skillDir.resolve("SKILL.md") : skillDir;
        if (!Files.isRegularFile(md)) {
            return Optional.empty();
        }
        try {
            var fm = Frontmatter.parse(Files.readString(md));
            String name = fm.getOrDefault("name", skillDir.getFileName().toString());
            return Optional.of(new Skill(name, fm.getOrDefault("description", ""), md));
        } catch (IOException e) {
            return Optional.empty();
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
            List<String> args = new ArrayList<>();
            String base = server.getString("command");
            if (base != null) {
                args.add(base);
            }
            if (server.getArray("args") != null) {
                for (Object arg : server.getArray("args").toList()) {
                    args.add(String.valueOf(arg));
                }
            }
            String command = args.isEmpty() ? null : String.join(" ", args);
            String url = server.getString("url");
            String transport = url != null ? "http" : "stdio";
            Map<String, String> env = new LinkedHashMap<>();
            TomlTable envTable = server.getTable("env");
            if (envTable != null) {
                for (String key : envTable.keySet()) {
                    Object value = envTable.get(key);
                    env.put(key, value == null ? "" : String.valueOf(value));
                }
            }
            boolean enabled = !Boolean.FALSE.equals(server.getBoolean("enabled"));
            result.add(new McpServer(name, transport, command, url, args, env, enabled, source));
        }
        return result;
    }

    List<ConfigFile> scanRules(Path home) {
        Path md = home.resolve(".codex/AGENTS.md");
        if (!Files.isRegularFile(md)) {
            return List.of();
        }
        try {
            return List.of(new ConfigFile("AGENTS.md", md,
                    Files.size(md), Files.getLastModifiedTime(md).toInstant()));
        } catch (IOException e) {
            return List.of();
        }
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

    List<Hook> scanHooks(Path home) {
        Path file = home.resolve(".codex/hooks.json");
        if (!Files.isRegularFile(file)) {
            return List.of();
        }
        List<Hook> result = new ArrayList<>();
        try {
            JsonNode root = mapper.readTree(file.toFile());
            JsonNode hooks = root.path("hooks");
            if (hooks.isObject()) {
                Iterator<Entry<String, JsonNode>> events = hooks.fields();
                while (events.hasNext()) {
                    Entry<String, JsonNode> event = events.next();
                    for (JsonNode matcher : event.getValue()) {
                        result.add(new Hook(event.getKey(),
                                matcher.path("matcher").asText(""),
                                matcher.path("command").asText(""), file));
                    }
                }
            }
        } catch (Exception e) {
            return List.of();
        }
        return result;
    }
}
