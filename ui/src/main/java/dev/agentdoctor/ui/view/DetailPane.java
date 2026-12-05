package dev.agentdoctor.ui.view;

import dev.agentdoctor.core.model.AgentEnv;
import dev.agentdoctor.core.model.McpServer;
import dev.agentdoctor.core.probe.McpProber;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.SplitPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

public class DetailPane extends VBox {

    private final Label title = new Label();
    private final Label path = new Label();
    private final HBox metrics = new HBox(12);
    private final TabPane tabs = new TabPane();
    private final PreviewPane preview = new PreviewPane();

    public DetailPane(AgentEnv env) {
        getStyleClass().add("detail");
        setSpacing(16);
        setPadding(new Insets(22, 26, 22, 26));

        title.getStyleClass().add("detail-title");
        path.getStyleClass().add("detail-path");
        metrics.getStyleClass().add("metric-row");
        tabs.getStyleClass().add("category-tabs");

        SplitPane split = new SplitPane(tabs, preview);
        split.setDividerPositions(0.68);
        VBox.setVgrow(split, Priority.ALWAYS);

        getChildren().addAll(title, path, metrics, split);
        render(env);
    }

    private void render(AgentEnv env) {
        title.setText(env.displayName());
        path.setText(env.root().toString());

        metrics.getChildren().setAll(
                new MetricCard("Skills", String.valueOf(env.skills().size()), "installed"),
                new MetricCard("MCP", String.valueOf(env.mcpServers().size()), "configured"),
                new MetricCard("Rules", String.valueOf(env.rules().size()), "files"),
                new MetricCard("Plugins", String.valueOf(env.plugins().size()), "installed"),
                new MetricCard("Hooks", String.valueOf(env.hooks().size()), "events")
        );

        McpTable mcpTable = new McpTable(env.mcpServers(), m -> preview.show(m.sourceFile()));
        Button probeButton = new Button("检测连通性");
        probeButton.getStyleClass().add("btn");
        Label hint = new Label("会启动 stdio 进程或发起 HTTP 请求，单个超时 3 秒");
        hint.getStyleClass().add("probe-hint");
        HBox toolbar = new HBox(10, probeButton, hint);
        toolbar.getStyleClass().add("probe-toolbar");
        probeButton.setOnAction(e -> probeAll(env.mcpServers(), mcpTable, probeButton));
        VBox mcpBox = new VBox(8, toolbar, mcpTable);
        VBox.setVgrow(mcpTable, Priority.ALWAYS);

        tabs.getTabs().setAll(
                contentTab("MCP", mcpBox),
                contentTab("Skills", new SkillsPane(env.skills(),
                        s -> preview.show(s.path()))),
                contentTab("规则", new SimpleListPane<>(
                        env.rules(),
                        f -> f.name(),
                        f -> f.path().toString(),
                        "没有规则文件",
                        f -> preview.show(f.path()))),
                contentTab("插件", new SimpleListPane<>(
                        env.plugins(),
                        p -> p.name(),
                        p -> p.source(),
                        "没有插件",
                        p -> preview.show(p.path()))),
                contentTab("Hook", new SimpleListPane<>(
                        env.hooks(),
                        h -> h.event(),
                        h -> h.command(),
                        "没有 hook",
                        h -> preview.show(h.sourceFile())))
        );
    }

    private void probeAll(List<McpServer> servers, McpTable table, Button button) {
        if (servers.isEmpty()) {
            return;
        }
        button.setDisable(true);
        button.setText("检测中…");
        table.resetStatuses(servers, "检测中…");

        McpProber prober = new McpProber();
        ExecutorService pool = Executors.newFixedThreadPool(
                Math.min(4, servers.size()), r -> {
                    Thread t = new Thread(r, "mcp-probe");
                    t.setDaemon(true);
                    return t;
                });
        AtomicInteger remaining = new AtomicInteger(servers.size());

        for (McpServer server : servers) {
            pool.submit(() -> {
                McpProber.ProbeResult result = prober.probe(server);
                String text = result.status() == McpProber.Status.READY ? "ready" : "unreachable";
                Platform.runLater(() -> {
                    table.setStatus(server.name(), text);
                    if (remaining.decrementAndGet() == 0) {
                        button.setDisable(false);
                        button.setText("检测连通性");
                        pool.shutdown();
                    }
                });
            });
        }
    }

    private Tab contentTab(String name, javafx.scene.Node content) {
        Tab t = new Tab(name);
        t.setClosable(false);
        t.setContent(content);
        return t;
    }
}
