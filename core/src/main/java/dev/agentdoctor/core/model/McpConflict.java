package dev.agentdoctor.core.model;

import java.util.Map;

public record McpConflict(String name, Map<String, String> definitions) {}
