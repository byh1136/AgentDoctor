package dev.agentdoctor.core.scanner;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.agentdoctor.core.model.AgentEnv;
import dev.agentdoctor.core.model.ConfigFile;
import dev.agentdoctor.core.model.McpServer;
import dev.agentdoctor.core.model.Plugin;
import dev.agentdoctor.core.model.Skill;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

public class OpencodeScanner implements AgentScanner {

    private final ObjectMapper mapper = new ObjectMapper();

    @Override
    public String agentId() { return "opencode"; }

    @Override
    public String displayName() { return "OpenCode"; }

    @Override
    public boolean isInstalled(Path home) {
        return Files.isDirectory(home.resolve(".config/opencode"));
    }

    @Override
    public AgentEnv scan(Path home) {
        Path config = home.resolve(".config/opencode/opencode.json");
        JsonNode root = readJson(config);
        return new AgentEnv(agentId(), displayName(), home, true,
                scanSkills(home), scanMcp(root, config), scanRules(home),
                scanPlugins(root, home, config), List.of(), List.of());
    }

    private JsonNode readJson(Path file) {
        if (!Files.isRegularFile(file)) {
            return mapper.createObjectNode();
        }
        try {
            return mapper.readTree(file.toFile());
        } catch (Exception e) {
            return mapper.createObjectNode();
        }
    }

    List<McpServer> scanMcp(JsonNode root, Path config) {
        JsonNode mcp = root.path("mcp");
        List<McpServer> result = new ArrayList<>();
        if (!mcp.isObject()) {
            return result;
        }
        addServers(mcp, result, config);
        return result;
    }

    private void addServers(JsonNode node, List<McpServer> result, Path config) {
        Iterator<Entry<String, JsonNode>> it = node.fields();
        while (it.hasNext()) {
            Entry<String, JsonNode> entry = it.next();
            JsonNode v = entry.getValue();
            if (!v.isObject()) {
                continue;
            }
            // 兼容 mcp.servers.<name> 这种嵌套写法
            if (entry.getKey().equals("servers") && !v.has("command") && !v.has("url")) {
                addServers(v, result, config);
                continue;
            }
            if (!v.has("command") && !v.has("url")) {
                continue;
            }
            String transport = v.path("type").asText("stdio");
            List<String> args = new ArrayList<>();
            JsonNode cmd = v.path("command");
            if (cmd.isArray()) {
                for (JsonNode arg : cmd) {
                    args.add(arg.asText());
                }
            } else if (cmd.isTextual()) {
                args.add(cmd.asText());
            }
            String command = args.isEmpty() ? null : String.join(" ", args);
            String url = v.path("url").asText(null);
            Map<String, String> env = new LinkedHashMap<>();
            JsonNode envNode = v.path("environment");
            if (envNode.isObject()) {
                envNode.fields().forEachRemaining(e -> env.put(e.getKey(), e.getValue().asText("")));
            }
            boolean enabled = !v.path("disabled").asBoolean(false)
                    && v.path("enabled").asBoolean(true);
            result.add(new McpServer(entry.getKey(), transport, command, url,
                    args, env, enabled, config));
        }
    }

    List<Skill> scanSkills(Path home) {
        Path dir = home.resolve(".config/opencode/skills");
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
        Path md = skillDir.resolve("SKILL.md");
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

    List<ConfigFile> scanRules(Path home) {
        Path md = home.resolve(".config/opencode/AGENTS.md");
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

    List<Plugin> scanPlugins(JsonNode root, Path home, Path config) {
        Set<String> names = new LinkedHashSet<>();
        JsonNode plugins = root.path("plugins");
        if (plugins.isArray()) {
            for (JsonNode p : plugins) {
                names.add(p.asText());
            }
        }
        Path dir = home.resolve(".config/opencode/plugins");
        if (Files.isDirectory(dir)) {
            try (var stream = Files.list(dir)) {
                stream.filter(Files::isDirectory)
                        .forEach(p -> names.add(p.getFileName().toString()));
            } catch (IOException ignored) {
            }
        }
        return names.stream().map(n -> new Plugin(n, "opencode", dir)).toList();
    }
}
