package dev.agentdoctor.core.scanner;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.agentdoctor.core.model.AgentEnv;
import dev.agentdoctor.core.model.ConfigFile;
import dev.agentdoctor.core.model.Hook;
import dev.agentdoctor.core.model.McpServer;
import dev.agentdoctor.core.model.Plugin;
import dev.agentdoctor.core.model.Skill;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

public class ClaudeScanner implements AgentScanner {

    private final ObjectMapper mapper = new ObjectMapper();

    @Override
    public String agentId() { return "claude"; }

    @Override
    public String displayName() { return "Claude Code"; }

    @Override
    public boolean isInstalled(Path home) {
        return Files.isDirectory(home.resolve(".claude"));
    }

    @Override
    public AgentEnv scan(Path home) {
        return new AgentEnv(agentId(), displayName(), home, true,
                scanSkills(home), scanMcp(home), scanRules(home),
                scanPlugins(home), scanHooks(home), List.of());
    }

    AgentEnv scanSkillsOnly(Path home) {
        return new AgentEnv(agentId(), displayName(), home, true,
                scanSkills(home), List.of(), List.of(), List.of(), List.of(), List.of());
    }

    List<Skill> scanSkills(Path home) {
        Path dir = home.resolve(".claude/skills");
        if (!Files.isDirectory(dir)) {
            return List.of();
        }
        List<Skill> skills = new ArrayList<>();
        try (Stream<Path> stream = Files.list(dir)) {
            stream.filter(Files::isDirectory)
                    .forEach(skillDir -> readSkill(skillDir).ifPresent(skills::add));
        } catch (IOException ignored) {
        }
        return skills;
    }

    private Optional<Skill> readSkill(Path skillDir) {
        Path md = skillDir.resolve("SKILL.md");
        if (!Files.isRegularFile(md)) {
            return Optional.empty();
        }
        try {
            Map<String, String> fm = Frontmatter.parse(Files.readString(md));
            String name = fm.getOrDefault("name", skillDir.getFileName().toString());
            String description = fm.getOrDefault("description", "");
            return Optional.of(new Skill(name, description, md));
        } catch (IOException e) {
            return Optional.empty();
        }
    }

    List<McpServer> scanMcp(Path home) {
        Path file = home.resolve(".claude.json");
        if (!Files.isRegularFile(file)) {
            return List.of();
        }
        try {
            JsonNode root = mapper.readTree(file.toFile());
            JsonNode servers = root.path("mcpServers");
            Set<String> disabledNames = new HashSet<>();
            JsonNode disabled = root.path("disabledMcpServers");
            if (disabled.isArray()) {
                for (JsonNode name : disabled) {
                    disabledNames.add(name.asText());
                }
            }
            List<McpServer> result = new ArrayList<>();
            if (servers.isObject()) {
                Iterator<Entry<String, JsonNode>> it = servers.fields();
                while (it.hasNext()) {
                    Entry<String, JsonNode> entry = it.next();
                    JsonNode v = entry.getValue();
                    String transport = v.path("type").asText("stdio");
                    List<String> args = new ArrayList<>();
                    if (v.path("command").isTextual()) {
                        args.add(v.path("command").asText());
                    }
                    if (v.path("args").isArray()) {
                        for (JsonNode arg : v.path("args")) {
                            args.add(arg.asText());
                        }
                    }
                    String command = args.isEmpty() ? null : String.join(" ", args);
                    String url = v.path("url").asText(null);
                    Map<String, String> env = readEnv(v.path("env"));
                    boolean enabled = !disabledNames.contains(entry.getKey())
                            && !v.path("disabled").asBoolean(false);
                    result.add(new McpServer(entry.getKey(), transport, command, url,
                            args, env, enabled, file));
                }
            }
            return result;
        } catch (Exception e) {
            return List.of();
        }
    }

    private Map<String, String> readEnv(JsonNode node) {
        if (node == null || !node.isObject()) {
            return Map.of();
        }
        Map<String, String> env = new LinkedHashMap<>();
        node.fields().forEachRemaining(e -> env.put(e.getKey(), e.getValue().asText("")));
        return env;
    }

    List<ConfigFile> scanRules(Path home) {
        Path md = home.resolve(".claude/CLAUDE.md");
        if (!Files.isRegularFile(md)) {
            return List.of();
        }
        try {
            return List.of(new ConfigFile("CLAUDE.md", md,
                    Files.size(md), Files.getLastModifiedTime(md).toInstant()));
        } catch (IOException e) {
            return List.of();
        }
    }

    List<Plugin> scanPlugins(Path home) {
        Path dir = home.resolve(".claude/plugins");
        if (!Files.isDirectory(dir)) {
            return List.of();
        }
        List<Plugin> result = new ArrayList<>();
        try (Stream<Path> stream = Files.list(dir)) {
            stream.filter(Files::isDirectory)
                    .forEach(p -> result.add(new Plugin(p.getFileName().toString(), "claude", p)));
        } catch (IOException ignored) {
        }
        return result;
    }

    List<Hook> scanHooks(Path home) {
        Path file = home.resolve(".claude/settings.json");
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
                        String matcherText = matcher.path("matcher").asText("");
                        for (JsonNode hook : matcher.path("hooks")) {
                            result.add(new Hook(event.getKey(), matcherText,
                                    hook.path("command").asText(""), file));
                        }
                    }
                }
            }
        } catch (Exception e) {
            return List.of();
        }
        return result;
    }
}
