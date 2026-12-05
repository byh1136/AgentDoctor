package dev.agentdoctor.ui.view;

import dev.agentdoctor.core.model.McpServer;
import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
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
        setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);

        TableColumn<McpServer, String> name = new TableColumn<>("名称");
        name.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().name()));
        name.setPrefWidth(160);
        name.setMinWidth(118);
        name.setMaxWidth(280);

        TableColumn<McpServer, String> transport = new TableColumn<>("传输");
        transport.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().transport() == null ? "" : c.getValue().transport()));
        transport.setPrefWidth(78);
        transport.setMinWidth(78);
        transport.setMaxWidth(78);
        transport.setResizable(false);
        transport.setCellFactory(col -> new TableCell<>() {
            {
                setAlignment(Pos.CENTER);
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : item);
            }
        });

        TableColumn<McpServer, String> command = new TableColumn<>("命令 / URL");
        command.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().command() != null ? c.getValue().command()
                        : String.valueOf(c.getValue().url())));
        command.setPrefWidth(340);
        command.setMinWidth(170);
        command.setCellFactory(col -> new TableCell<>() {
            private final Tooltip tip = new Tooltip();

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : item);
                if (empty || item == null || item.isBlank()) {
                    setTooltip(null);
                } else {
                    tip.setText(item);
                    setTooltip(tip);
                }
            }
        });

        TableColumn<McpServer, String> statusColumn = new TableColumn<>("状态");
        statusColumn.setCellValueFactory(c -> new SimpleStringProperty(
                statuses.getOrDefault(c.getValue().name(),
                        c.getValue().enabled() ? UNKNOWN : DISABLED)));
        statusColumn.setPrefWidth(112);
        statusColumn.setMinWidth(104);
        statusColumn.setMaxWidth(112);
        statusColumn.setResizable(false);
        statusColumn.setCellFactory(col -> new TableCell<>() {
            {
                setAlignment(Pos.CENTER_LEFT);
            }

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
                setText("● " + item);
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

        Label placeholder = new Label(servers.isEmpty() ? "没有配置 MCP" : "没有匹配的 MCP");
        placeholder.getStyleClass().add("table-placeholder");
        setPlaceholder(placeholder);

        for (McpServer server : servers) {
            if (!server.enabled()) {
                statuses.put(server.name(), DISABLED);
                details.put(server.name(), "该 MCP 在配置中已禁用，不会被探测");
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
