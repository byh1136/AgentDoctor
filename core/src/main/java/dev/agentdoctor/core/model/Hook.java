package dev.agentdoctor.core.model;

import java.nio.file.Path;

public record Hook(String event, String matcher, String command, Path sourceFile) {}
