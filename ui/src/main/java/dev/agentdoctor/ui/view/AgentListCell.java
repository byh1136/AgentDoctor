package dev.agentdoctor.ui.view;

import dev.agentdoctor.core.model.AgentEnv;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

public class AgentListCell extends ListCell<AgentEnv> {

    private final HBox root = new HBox(10);
    private final Label dot = new Label("●");
    private final Label name = new Label();
    private final Label count = new Label();

    public AgentListCell() {
        dot.getStyleClass().add("agent-dot");
        name.getStyleClass().add("agent-name");
        count.getStyleClass().add("agent-count");
        VBox text = new VBox(2, name);
        HBox.setHgrow(text, Priority.ALWAYS);
        root.getChildren().addAll(dot, text, count);
        root.setAlignment(Pos.CENTER_LEFT);
        root.getStyleClass().add("agent-row");
    }

    @Override
    protected void updateItem(AgentEnv item, boolean empty) {
        super.updateItem(item, empty);
        if (empty || item == null) {
            setGraphic(null);
            setTooltip(null);
            return;
        }
        dot.getStyleClass().remove("agent-dot-off");
        if (!item.installed()) {
            dot.getStyleClass().add("agent-dot-off");
        }
        name.setText(item.displayName());

        int skills = item.skills().size();
        int mcp = item.mcpServers().size();
        int rules = item.rules().size();
        int plugins = item.plugins().size();
        int hooks = item.hooks().size();
        int total = skills + mcp + rules + plugins + hooks;

        if (item.installed()) {
            count.setText(total + " 项");
            setTooltip(new Tooltip("skills " + skills + " · MCP " + mcp
                    + " · 规则 " + rules + " · 插件 " + plugins + " · hook " + hooks));
        } else {
            count.setText("—");
            setTooltip(new Tooltip("未检测到该 Agent 的全局配置目录"));
        }
        setGraphic(root);
    }
}
