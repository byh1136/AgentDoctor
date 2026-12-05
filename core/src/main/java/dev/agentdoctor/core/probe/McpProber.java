package dev.agentdoctor.core.probe;

import dev.agentdoctor.core.AppVersion;
import dev.agentdoctor.core.model.McpServer;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/**
 * 真实探测一个 MCP 是否可用：
 * stdio 会启动进程并完成 initialize 握手，http 会发送 initialize 请求。
 * 只读取配置本身无法判断 MCP 是否真的能运行，所以这里必须实际执行。
 */
public final class McpProber {

    public enum Status { READY, UNAUTHORIZED, UNREACHABLE, DISABLED, UNKNOWN }

    public record ProbeResult(Status status, String detail) {}

    private static final String INIT = "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"initialize\","
            + "\"params\":{\"protocolVersion\":\"2024-11-05\",\"capabilities\":{},"
            + "\"clientInfo\":{\"name\":\"agentdoctor\",\"version\":\""
            + AppVersion.VALUE + "\"}}}\n";

    private static final ExecutorService IO = Executors.newCachedThreadPool(r -> {
        Thread t = new Thread(r, "mcp-probe-io");
        t.setDaemon(true);
        return t;
    });

    /** 探测进程使用独立工作目录，避免在用户项目里留下 .serena 之类的文件。 */
    private static final Path PROBE_DIR =
            Path.of(System.getProperty("java.io.tmpdir"), "agentdoctor-probe");

    private final Duration timeout;

    public McpProber() {
        this(Duration.ofSeconds(8));
    }

    public McpProber(Duration timeout) {
        this.timeout = timeout;
    }

    public ProbeResult probe(McpServer server) {
        if (server == null) {
            return new ProbeResult(Status.UNKNOWN, "no server");
        }
        if (!server.enabled()) {
            return new ProbeResult(Status.DISABLED, "disabled in config");
        }
        if (server.url() != null && !server.url().isBlank()) {
            return probeHttp(server.url());
        }
        if (!server.args().isEmpty()) {
            return probeStdio(server);
        }
        if (server.command() != null && !server.command().isBlank()) {
            return probeStdio(server);
        }
        return new ProbeResult(Status.UNKNOWN, "no command or url");
    }

    private ProbeResult probeHttp(String url) {
        try {
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(timeout)
                    .build();
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .timeout(timeout)
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json, text/event-stream")
                    .POST(HttpRequest.BodyPublishers.ofString(INIT))
                    .build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            int code = response.statusCode();
            if (code == 401 || code == 403) {
                return new ProbeResult(Status.UNAUTHORIZED, "HTTP " + code + " 需要授权");
            }
            if (code >= 200 && code < 400) {
                return new ProbeResult(Status.READY, "HTTP " + code);
            }
            return new ProbeResult(Status.UNREACHABLE, "HTTP " + code);
        } catch (Exception e) {
            return new ProbeResult(Status.UNREACHABLE, shortMessage(e));
        }
    }

    private ProbeResult probeStdio(McpServer server) {
        List<String> args = server.args().isEmpty()
                ? List.of(server.command().trim().split("\\s+"))
                : server.args();

        Process process = null;
        try {
            ProcessBuilder builder = new ProcessBuilder(args);
            // 配置里的 env 必须带上，否则会误判为不可用（例如需要 token 的 MCP）。
            builder.environment().putAll(server.env());
            builder.redirectError(ProcessBuilder.Redirect.DISCARD);
            try {
                Files.createDirectories(PROBE_DIR);
                builder.directory(PROBE_DIR.toFile());
            } catch (Exception ignored) {
                // 临时目录不可用时退回当前目录
            }
            process = builder.start();

            try (var out = process.getOutputStream()) {
                out.write(INIT.getBytes(StandardCharsets.UTF_8));
                out.flush();
            }

            Process target = process;
            Future<String> read = IO.submit(() -> {
                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(target.getInputStream(), StandardCharsets.UTF_8));
                String line;
                while ((line = reader.readLine()) != null) {
                    // 跳过启动日志，只认 JSON-RPC 响应。
                    if (line.contains("\"result\"") || line.contains("\"error\"")) {
                        return line;
                    }
                }
                return null;
            });

            String line;
            try {
                line = read.get(timeout.toMillis(), TimeUnit.MILLISECONDS);
            } catch (Exception e) {
                read.cancel(true);
                return new ProbeResult(Status.UNREACHABLE, "no initialize response");
            }
            read.cancel(true);
            if (line == null) {
                return new ProbeResult(Status.UNREACHABLE, "no initialize response");
            }
            if (line.contains("\"result\"")) {
                return new ProbeResult(Status.READY, "initialize ok");
            }
            return new ProbeResult(Status.UNREACHABLE, "initialize error");
        } catch (Exception e) {
            return new ProbeResult(Status.UNREACHABLE, shortMessage(e));
        } finally {
            if (process != null) {
                process.descendants().forEach(ProcessHandle::destroyForcibly);
                process.destroyForcibly();
            }
        }
    }

    private String shortMessage(Exception e) {
        String message = e.getMessage();
        if (message == null || message.isBlank()) {
            message = e.getClass().getSimpleName();
        }
        return message.length() > 80 ? message.substring(0, 80) : message;
    }
}
