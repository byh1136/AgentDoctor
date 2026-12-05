package dev.agentdoctor.ui.view;

import dev.agentdoctor.core.model.AgentEnv;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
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
        root.getStyleClass().add("agent-row");
    }

    @Override
    protected void updateItem(AgentEnv item, boolean empty) {
        super.updateItem(item, empty);
        if (empty || item == null) {
            setGraphic(null);
            return;
        }
        dot.getStyleClass().remove("agent-dot-off");
        if (!item.installed()) {
            dot.getStyleClass().add("agent-dot-off");
        }
        name.setText(item.displayName());
        int total = item.skills().size() + item.mcpServers().size()
                + item.rules().size() + item.plugins().size() + item.hooks().size();
        count.setText(item.installed() ? String.valueOf(total) : "—");
        setGraphic(root);
    }
}
