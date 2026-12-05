package dev.agentdoctor.core.detect;

import dev.agentdoctor.core.model.*;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DuplicateDetectorTest {

    @Test
    void findsSkillInTwoAgents() {
        AgentEnv a = env("claude", List.of(new Skill("pdf", "", Path.of("a"))));
        AgentEnv b = env("opencode", List.of(new Skill("pdf", "", Path.of("b"))));
        List<DuplicateSkill> result = new DuplicateDetector().detect(List.of(a, b));
        assertEquals(1, result.size());
        assertEquals("pdf", result.get(0).name());
        assertEquals(List.of("claude", "opencode"), result.get(0).agents());
    }

    @Test
    void ignoresUniqueSkills() {
        AgentEnv a = env("claude", List.of(new Skill("pdf", "", Path.of("a"))));
        assertTrue(new DuplicateDetector().detect(List.of(a)).isEmpty());
    }

    private AgentEnv env(String id, List<Skill> skills) {
        return new AgentEnv(id, id, Path.of("."), true,
                skills, List.of(), List.of(), List.of(), List.of(), List.of());
    }
}
