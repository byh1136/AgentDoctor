package dev.agentdoctor.core.model;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record McpServer(
        String name,
        String transport,
        String command,
        String url,
        List<String> args,
        Map<String, String> env,
        boolean enabled,
        Path sourceFile
) {

    public McpServer {
        args = args == null ? List.of() : List.copyOf(args);
        if (env == null || env.isEmpty()) {
            env = Map.of();
        } else {
            Map<String, String> copy = new LinkedHashMap<>();
            env.forEach((k, v) -> {
                if (k != null) {
                    copy.put(k, v == null ? "" : v);
                }
            });
            env = Map.copyOf(copy);
        }
    }

    public McpServer(String name, String transport, String command, String url,
                     List<String> args, Path sourceFile) {
        this(name, transport, command, url, args, Map.of(), true, sourceFile);
    }

    public McpServer(String name, String transport, String command, String url, Path sourceFile) {
        this(name, transport, command, url, List.of(), Map.of(), true, sourceFile);
    }
}
