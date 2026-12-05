package dev.agentdoctor.core.model;

import java.nio.file.Path;

public record ScanIssue(String agentId, Path file, String message) {}
