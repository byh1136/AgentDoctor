package dev.agentdoctor.core.probe;

import dev.agentdoctor.core.model.McpServer;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

public final class McpProber {

    public enum Status { READY, UNREACHABLE, UNKNOWN }

    public record ProbeResult(Status status, String detail) {}

    private static final String INIT = "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"initialize\","
            + "\"params\":{\"protocolVersion\":\"2024-11-05\",\"capabilities\":{},"
            + "\"clientInfo\":{\"name\":\"agentdoctor\",\"version\":\"0.1.0\"}}}\n";

    private static final ExecutorService IO = Executors.newCachedThreadPool(r -> {
        Thread t = new Thread(r, "mcp-probe-io");
        t.setDaemon(true);
        return t;
    });

    private final Duration timeout;

    public McpProber() {
        this(Duration.ofSeconds(3));
    }

    public McpProber(Duration timeout) {
        this.timeout = timeout;
    }

    public ProbeResult probe(McpServer server) {
        if (server == null) {
            return new ProbeResult(Status.UNKNOWN, "no server");
        }
        if (server.url() != null && !server.url().isBlank()) {
            return probeHttp(server.url());
        }
        if (!server.args().isEmpty()) {
            return probeStdio(server.args());
        }
        if (server.command() != null && !server.command().isBlank()) {
            return probeStdio(List.of(server.command().trim().split("\\s+")));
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
            if (code >= 200 && code < 500) {
                return new ProbeResult(Status.READY, "HTTP " + code);
            }
            return new ProbeResult(Status.UNREACHABLE, "HTTP " + code);
        } catch (Exception e) {
            return new ProbeResult(Status.UNREACHABLE, shortMessage(e));
        }
    }

    private ProbeResult probeStdio(List<String> args) {
        Process process = null;
        try {
            ProcessBuilder builder = new ProcessBuilder(args);
            builder.redirectErrorStream(true);
            process = builder.start();

            try (var out = process.getOutputStream()) {
                out.write(INIT.getBytes(StandardCharsets.UTF_8));
                out.flush();
            }

            Process target = process;
            Future<String> read = IO.submit(() -> {
                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(target.getInputStream(), StandardCharsets.UTF_8));
                return reader.readLine();
            });

            String line = read.get(timeout.toMillis(), TimeUnit.MILLISECONDS);
            read.cancel(true);
            if (line != null && line.contains("\"result\"")) {
                return new ProbeResult(Status.READY, "initialize ok");
            }
            return new ProbeResult(Status.UNREACHABLE, "no initialize response");
        } catch (Exception e) {
            return new ProbeResult(Status.UNREACHABLE, shortMessage(e));
        } finally {
            if (process != null) {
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
