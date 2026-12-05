package dev.agentdoctor.core.model;

import java.nio.file.Path;

public record Plugin(String name, String source, Path path) {}
