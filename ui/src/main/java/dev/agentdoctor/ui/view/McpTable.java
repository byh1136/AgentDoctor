package dev.agentdoctor.ui.view;

import dev.agentdoctor.core.model.McpServer;
import javafx.beans.property.SimpleStringProperty;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.Tooltip;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public class McpTable extends TableView<McpServer> {

    private static final String UNKNOWN = "未检测";
    private static final String DISABLED = "已禁用";

    private final Map<String, String> statuses = new HashMap<>();
    private final Map<String, String> details = new HashMap<>();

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
                statuses.getOrDefault(c.getValue().name(),
                        c.getValue().enabled() ? UNKNOWN : DISABLED)));
        statusColumn.setPrefWidth(130);
        statusColumn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                getStyleClass().removeAll("status-ready", "status-unreachable", "status-checking",
                        "status-unknown", "status-disabled", "status-auth");
                if (empty || item == null) {
                    setText(null);
                    setTooltip(null);
                    return;
                }
                setText(item);
                McpServer server = getTableRow() == null ? null : getTableRow().getItem();
                String detail = server == null ? null : details.get(server.name());
                setTooltip(detail == null || detail.isBlank() ? null : new Tooltip(detail));
                switch (item) {
                    case "ready" -> getStyleClass().add("status-ready");
                    case "unreachable" -> getStyleClass().add("status-unreachable");
                    case "需要授权" -> getStyleClass().add("status-auth");
                    case DISABLED -> getStyleClass().add("status-disabled");
                    case "检测中…" -> getStyleClass().add("status-checking");
                    default -> getStyleClass().add("status-unknown");
                }
            }
        });

        getColumns().addAll(name, transport, command, statusColumn);
        getItems().setAll(servers);
        for (McpServer server : servers) {
            if (!server.enabled()) {
                statuses.put(server.name(), DISABLED);
                details.put(server.name(), "配置中已禁用，不会加载");
            }
        }

        getSelectionModel().selectedItemProperty().addListener((obs, old, current) -> {
            if (current != null) {
                onSelect.accept(current);
            }
        });
    }

    public void setStatus(String name, String value, String detail) {
        statuses.put(name, value);
        if (detail != null) {
            details.put(name, detail);
        }
        refresh();
    }

    public void resetStatuses(List<McpServer> servers, String value) {
        for (McpServer server : servers) {
            if (server.enabled()) {
                statuses.put(server.name(), value);
                details.remove(server.name());
            }
        }
        refresh();
    }
}
