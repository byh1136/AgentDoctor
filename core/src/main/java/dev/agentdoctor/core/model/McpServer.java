package dev.agentdoctor.core.model;

import java.nio.file.Path;

public record McpServer(String name, String transport, String command, String url, Path sourceFile) {}
