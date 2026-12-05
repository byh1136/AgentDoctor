package dev.agentdoctor.ui.view;

import dev.agentdoctor.core.model.McpServer;
import javafx.beans.property.SimpleStringProperty;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public class McpTable extends TableView<McpServer> {

    private final Map<String, String> statuses = new HashMap<>();

    public McpTable(List<McpServer> servers, Consumer<McpServer> onSelect) {
        getStyleClass().add("mcp-table");
        setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        TableColumn<McpServer, String> name = new TableColumn<>("名称");
        name.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().name()));
        name.setPrefWidth(150);

        TableColumn<McpServer, String> transport = new TableColumn<>("传输");
        transport.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().transport() == null ? "" : c.getValue().transport()));
        transport.setPrefWidth(70);

        TableColumn<McpServer, String> command = new TableColumn<>("命令 / URL");
        command.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().command() != null ? c.getValue().command()
                        : String.valueOf(c.getValue().url())));
        command.setPrefWidth(380);

        TableColumn<McpServer, String> statusColumn = new TableColumn<>("状态");
        statusColumn.setCellValueFactory(c -> new SimpleStringProperty(
                statuses.getOrDefault(c.getValue().name(), "未检测")));
        statusColumn.setPrefWidth(110);
        statusColumn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                getStyleClass().removeAll(
                        "status-ready", "status-unreachable", "status-checking", "status-unknown");
                if (empty || item == null) {
                    setText(null);
                    return;
                }
                setText(item);
                switch (item) {
                    case "ready" -> getStyleClass().add("status-ready");
                    case "unreachable" -> getStyleClass().add("status-unreachable");
                    case "检测中…" -> getStyleClass().add("status-checking");
                    default -> getStyleClass().add("status-unknown");
                }
            }
        });

        getColumns().addAll(name, transport, command, statusColumn);
        getItems().setAll(servers);

        getSelectionModel().selectedItemProperty().addListener((obs, old, current) -> {
            if (current != null) {
                onSelect.accept(current);
            }
        });
    }

    public void setStatus(String name, String value) {
        statuses.put(name, value);
        refresh();
    }

    public void resetStatuses(List<McpServer> servers, String value) {
        for (McpServer server : servers) {
            statuses.put(server.name(), value);
        }
        refresh();
    }
}
