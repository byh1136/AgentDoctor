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
                tab("MCP", env.mcpServers().size()),
                tab("Skills", env.skills().size()),
                tab("规则", env.rules().size()),
                tab("插件", env.plugins().size()),
                tab("Hook", env.hooks().size())
        );
    }

    private Tab tab(String name, int count) {
        Tab t = new Tab(name + " (" + count + ")");
        t.setClosable(false);
        t.setContent(new Label("待实现"));
        return t;
    }
}
