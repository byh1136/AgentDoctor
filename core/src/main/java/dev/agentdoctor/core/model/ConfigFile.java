package dev.agentdoctor.core.model;

import java.nio.file.Path;
import java.time.Instant;

public record ConfigFile(String name, Path path, long sizeBytes, Instant modifiedAt) {}
