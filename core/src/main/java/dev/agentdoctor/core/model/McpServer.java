package dev.agentdoctor.core.model;

import java.nio.file.Path;
import java.util.List;

public record McpServer(
        String name,
        String transport,
        String command,
        String url,
        List<String> args,
        Path sourceFile
) {

    public McpServer {
        args = args == null ? List.of() : List.copyOf(args);
    }

    public McpServer(String name, String transport, String command, String url, Path sourceFile) {
        this(name, transport, command, url, List.of(), sourceFile);
    }
}
