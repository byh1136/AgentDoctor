package dev.agentdoctor.core.model;

import java.util.List;

public record Findings(List<DuplicateSkill> duplicateSkills, List<McpConflict> mcpConflicts) {}
