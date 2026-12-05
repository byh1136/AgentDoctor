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
                new MetricCard("MCP", enabledMcp(env) + "/" + env.mcpServers().size(), "enabled"),
                new MetricCard("Rules", String.valueOf(env.rules().size()), "files"),
                new MetricCard("Plugins", String.valueOf(env.plugins().size()), "installed"),
                new MetricCard("Hooks", String.valueOf(env.hooks().size()), "events")
        );

        McpTable mcpTable = new McpTable(env.mcpServers(), m -> preview.show(m.sourceFile()));
        Button probeButton = new Button("检测连通性");
        probeButton.getStyleClass().add("btn");
        Label summary = new Label("");
        summary.getStyleClass().add("probe-summary");
        Label hint = new Label("只检测已启用的 MCP；会使用配置中的环境变量启动 stdio 进程或发起 HTTP 请求，单个超时 8 秒");
        hint.getStyleClass().add("probe-hint");
        HBox toolbar = new HBox(10, probeButton, summary);
        toolbar.getStyleClass().add("probe-toolbar");
        probeButton.setOnAction(e -> probeAll(env.mcpServers(), mcpTable, probeButton, summary));
        VBox mcpBox = new VBox(6, toolbar, hint, mcpTable);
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

    private void probeAll(List<McpServer> servers, McpTable table, Button button, Label summary) {
        List<McpServer> targets = servers.stream().filter(McpServer::enabled).toList();
        int disabled = servers.size() - targets.size();
        if (targets.isEmpty()) {
            summary.setText(servers.isEmpty()
                    ? "没有配置 MCP"
                    : "全部 " + disabled + " 个 MCP 已在配置中禁用");
            return;
        }

        button.setDisable(true);
        button.setText("检测中…");
        summary.setText("正在检测 " + targets.size() + " 个已启用的 MCP…");
        table.resetStatuses(targets, "检测中…");

        McpProber prober = new McpProber();
        ExecutorService pool = Executors.newFixedThreadPool(
                Math.min(4, targets.size()), r -> {
                    Thread t = new Thread(r, "mcp-probe");
                    t.setDaemon(true);
                    return t;
                });
        AtomicInteger remaining = new AtomicInteger(targets.size());
        AtomicInteger ready = new AtomicInteger();
        AtomicInteger failed = new AtomicInteger();
        AtomicInteger auth = new AtomicInteger();

        for (McpServer server : targets) {
            pool.submit(() -> {
                McpProber.ProbeResult result = prober.probe(server);
                String text;
                switch (result.status()) {
                    case READY -> {
                        text = "ready";
                        ready.incrementAndGet();
                    }
                    case UNAUTHORIZED -> {
                        text = "需要授权";
                        auth.incrementAndGet();
                    }
                    case DISABLED -> text = "已禁用";
                    default -> {
                        text = "unreachable";
                        failed.incrementAndGet();
                    }
                }
                Platform.runLater(() -> {
                    table.setStatus(server.name(), text, result.detail());
                    if (remaining.decrementAndGet() == 0) {
                        button.setDisable(false);
                        button.setText("检测连通性");
                        StringBuilder summaryText = new StringBuilder(
                                "就绪 " + ready.get() + " · 失败 " + failed.get());
                        if (auth.get() > 0) {
                            summaryText.append(" · 需授权 ").append(auth.get());
                        }
                        if (disabled > 0) {
                            summaryText.append(" · 已禁用 ").append(disabled);
                        }
                        summary.setText(summaryText.toString());
                        pool.shutdown();
                    }
                });
            });
        }
    }

    private long enabledMcp(AgentEnv env) {
        return env.mcpServers().stream().filter(McpServer::enabled).count();
    }

    private Tab contentTab(String name, javafx.scene.Node content) {
        Tab t = new Tab(name);
        t.setClosable(false);
        t.setContent(content);
        return t;
    }
}
