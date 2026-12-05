package dev.agentdoctor.core.detect;

import dev.agentdoctor.core.model.AgentEnv;
import dev.agentdoctor.core.model.DuplicateSkill;
import dev.agentdoctor.core.model.Skill;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class DuplicateDetector {

    public List<DuplicateSkill> detect(List<AgentEnv> agents) {
        Map<String, List<String>> byName = new LinkedHashMap<>();
        for (AgentEnv agent : agents) {
            for (Skill skill : agent.skills()) {
                byName.computeIfAbsent(skill.name(), k -> new ArrayList<>())
                        .add(agent.agentId());
            }
        }
        return byName.entrySet().stream()
                .filter(e -> e.getValue().size() >= 2)
                .map(e -> new DuplicateSkill(e.getKey(), List.copyOf(e.getValue())))
                .toList();
    }
}
