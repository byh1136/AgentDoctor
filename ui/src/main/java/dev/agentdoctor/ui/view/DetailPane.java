package dev.agentdoctor.ui.view;

import dev.agentdoctor.core.model.AgentEnv;
import dev.agentdoctor.core.model.McpServer;
import dev.agentdoctor.core.probe.McpProber;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

public class DetailPane extends VBox {

    private final Label title = new Label();
    private final Label path = new Label();
    private final HBox metrics = new HBox(12);
    private final TabPane tabs = new TabPane();
    private final PreviewPane preview = new PreviewPane(this::hidePreview);
    private final HBox body = new HBox();
    private volatile boolean alive = true;

    public DetailPane(AgentEnv env) {
        getStyleClass().add("detail");
        setSpacing(14);

        title.getStyleClass().add("detail-title");
        path.getStyleClass().add("detail-path");
        metrics.getStyleClass().add("metric-row");
        tabs.getStyleClass().add("category-tabs");
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.setMaxWidth(Double.MAX_VALUE);
        tabs.setMinWidth(0);

        preview.setVisible(false);
        preview.setManaged(false);
        preview.setPrefWidth(370);
        preview.setMinWidth(330);
        preview.setMaxWidth(470);

        body.getStyleClass().add("detail-body");
        HBox.setHgrow(tabs, Priority.ALWAYS);
        body.getChildren().addAll(tabs, preview);
        VBox.setVgrow(body, Priority.ALWAYS);

        tabs.getSelectionModel().selectedItemProperty()
                .addListener((obs, old, current) -> hidePreview());

        // 切换 Agent 后旧面板会被移出场景，停止把探测结果写回已销毁的控件。
        sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (oldScene != null && newScene == null) {
                alive = false;
            }
        });

        getChildren().addAll(title, path, metrics, body);
        render(env);
    }

    private void render(AgentEnv env) {
        title.setText(env.displayName());
        path.setText(env.root().toString());
        path.setTextOverrun(javafx.scene.control.OverrunStyle.ELLIPSIS);
        path.setTooltip(new javafx.scene.control.Tooltip(env.root().toString()));

        metrics.getChildren().setAll(
                metric(new MetricCard("Skills", String.valueOf(env.skills().size()), "已安装")),
                metric(new MetricCard("MCP", enabledMcp(env) + " / " + env.mcpServers().size(), "已启用")),
                metric(new MetricCard("Rules", String.valueOf(env.rules().size()), "个文件")),
                metric(new MetricCard("Plugins", String.valueOf(env.plugins().size()), "已安装")),
                metric(new MetricCard("Hooks", String.valueOf(env.hooks().size()), "个事件"))
        );

        McpTable mcpTable = new McpTable(env.mcpServers(), m -> preview.show(
                ItemDescriptionCatalog.mcp(m.name(), m.transport()), m.sourceFile()));
        Button probeButton = new Button("检测连通性");
        probeButton.getStyleClass().add("btn");
        probeButton.setDisable(env.mcpServers().isEmpty());

        HBox summary = new HBox(10);
        summary.getStyleClass().add("probe-summary");
        summary.setAlignment(Pos.CENTER_LEFT);

        Label hint = new Label("只检测已启用的 MCP；会使用配置中的环境变量启动 stdio 进程或发起 HTTP 请求，单个超时 8 秒");
        hint.getStyleClass().add("probe-hint");
        hint.setWrapText(true);

        HBox toolbar = new HBox(10, probeButton, summary);
        toolbar.getStyleClass().add("probe-toolbar");
        toolbar.setAlignment(Pos.CENTER_LEFT);

        probeButton.setOnAction(e -> probeAll(env.mcpServers(), mcpTable, probeButton, summary));
        if (env.mcpServers().isEmpty()) {
            summary.getChildren().add(chip("没有配置 MCP", "chip-muted"));
        }

        VBox mcpBox = new VBox(8, toolbar, hint, mcpTable);
        mcpBox.getStyleClass().add("mcp-box");
        VBox.setVgrow(mcpTable, Priority.ALWAYS);

        tabs.getTabs().setAll(
                contentTab("MCP", mcpBox),
                contentTab("Skills", new SkillsPane(env.skills(), s -> preview.show(
                        ItemDescriptionCatalog.skill(s.name(), s.description()), s.path()))),
                contentTab("规则", new SimpleListPane<>(
                        env.rules(),
                        f -> f.name(),
                        f -> f.path().toString(),
                        "没有规则文件",
                        f -> preview.show(new ItemDescriptionCatalog.Description(
                                "规则", f.name(), "为 Agent 提供全局行为约束和工作规则。",
                                List.of("影响 Agent 的回答和操作方式", "点击下方查看规则原文")), f.path()))),
                contentTab("插件", new SimpleListPane<>(
                        env.plugins(),
                        p -> p.name(),
                        p -> p.source(),
                        "没有插件",
                        p -> preview.show(ItemDescriptionCatalog.plugin(p.name(), p.source()), p.path()))),
                contentTab("Hook", new SimpleListPane<>(
                        env.hooks(),
                        h -> h.event(),
                        h -> h.command(),
                        "没有 hook",
                        h -> preview.show(ItemDescriptionCatalog.hook(h.event(), h.matcher(), h.command()), h.sourceFile())))
        );
    }

    private MetricCard metric(MetricCard card) {
        card.setMaxWidth(Double.MAX_VALUE);
        card.setMinWidth(96);
        HBox.setHgrow(card, Priority.ALWAYS);
        return card;
    }

    private void hidePreview() {
        preview.setVisible(false);
        preview.setManaged(false);
        preview.clear();
    }

    private void probeAll(List<McpServer> servers, McpTable table, Button button, HBox summary) {
        List<McpServer> targets = servers.stream().filter(McpServer::enabled).toList();
        int disabled = servers.size() - targets.size();
        if (targets.isEmpty()) {
            summary.getChildren().setAll(chip("已禁用 " + disabled, "chip-disabled"));
            return;
        }

        button.setDisable(true);
        button.setText("检测中…");
        summary.getChildren().setAll(chip("检测中…", "chip-checking"));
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
                    if (!alive) {
                        return;
                    }
                    table.setStatus(server.name(), text, result.detail());
                    if (remaining.decrementAndGet() == 0) {
                        button.setDisable(false);
                        button.setText("检测连通性");
                        summary.getChildren().setAll(
                                chip("就绪 " + ready.get(), "chip-ready"),
                                chip("失败 " + failed.get(), "chip-failed"),
                                chip("需授权 " + auth.get(), "chip-auth"),
                                chip("已禁用 " + disabled, "chip-disabled")
                        );
                        pool.shutdown();
                    }
                });
            });
        }
    }

    private Label chip(String text, String styleClass) {
        Label label = new Label("● " + text);
        label.getStyleClass().addAll("chip", styleClass);
        return label;
    }

    private long enabledMcp(AgentEnv env) {
        return env.mcpServers().stream().filter(McpServer::enabled).count();
    }

    private Tab contentTab(String name, Node content) {
        Tab t = new Tab(name);
        t.setClosable(false);
        t.setContent(content);
        return t;
    }
}
