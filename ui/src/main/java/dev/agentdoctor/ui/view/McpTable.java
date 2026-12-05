package dev.agentdoctor.ui.view;

import dev.agentdoctor.core.model.McpServer;
import javafx.beans.property.SimpleStringProperty;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.util.function.Consumer;

public class McpTable extends TableView<McpServer> {

    public McpTable(java.util.List<McpServer> servers, Consumer<McpServer> onSelect) {
        getStyleClass().add("mcp-table");
        setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        TableColumn<McpServer, String> name = new TableColumn<>("名称");
        name.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().name()));
        name.setPrefWidth(170);

        TableColumn<McpServer, String> transport = new TableColumn<>("传输");
        transport.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().transport() == null ? "" : c.getValue().transport()));
        transport.setPrefWidth(80);

        TableColumn<McpServer, String> command = new TableColumn<>("命令 / URL");
        command.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().command() != null ? c.getValue().command()
                        : String.valueOf(c.getValue().url())));
        command.setPrefWidth(420);

        getColumns().addAll(name, transport, command);
        getItems().setAll(servers);

        getSelectionModel().selectedItemProperty().addListener((obs, old, current) -> {
            if (current != null) {
                onSelect.accept(current);
            }
        });
    }
}
