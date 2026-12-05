package dev.agentdoctor.core.scanner;

import dev.agentdoctor.core.model.AgentEnv;
import dev.agentdoctor.core.model.Skill;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

public class ClaudeScanner implements AgentScanner {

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
        return scanSkillsOnly(home);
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
}
