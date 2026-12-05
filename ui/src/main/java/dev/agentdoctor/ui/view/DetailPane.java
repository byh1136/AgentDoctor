package dev.agentdoctor.ui.view;

import dev.agentdoctor.core.model.AgentEnv;
import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

public class DetailPane extends VBox {

    private final Label title = new Label();
    private final Label path = new Label();
    private final HBox metrics = new HBox(12);
    private final TabPane tabs = new TabPane();

    public DetailPane(AgentEnv env) {
        getStyleClass().add("detail");
        setSpacing(16);
        setPadding(new Insets(22, 26, 22, 26));

        title.getStyleClass().add("detail-title");
        path.getStyleClass().add("detail-path");
        metrics.getStyleClass().add("metric-row");
        tabs.getStyleClass().add("category-tabs");

        getChildren().addAll(title, path, metrics, tabs);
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

        tabs.getTabs().setAll(
                contentTab("MCP", new McpTable(env.mcpServers())),
                contentTab("Skills", new SkillsPane(env.skills())),
                contentTab("规则", new SimpleListPane<>(
                        env.rules(),
                        f -> f.name(),
                        f -> f.path().toString(),
                        "没有规则文件")),
                contentTab("插件", new SimpleListPane<>(
                        env.plugins(),
                        p -> p.name(),
                        p -> p.source(),
                        "没有插件")),
                contentTab("Hook", new SimpleListPane<>(
                        env.hooks(),
                        h -> h.event(),
                        h -> h.command(),
                        "没有 hook"))
        );
    }

    private Tab contentTab(String name, javafx.scene.Node content) {
        Tab t = new Tab(name);
        t.setClosable(false);
        t.setContent(content);
        return t;
    }
}
