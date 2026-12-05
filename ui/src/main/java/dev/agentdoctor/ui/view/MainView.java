package dev.agentdoctor.ui.view;

import dev.agentdoctor.core.model.AgentEnv;
import dev.agentdoctor.core.service.ScanService;
import javafx.collections.FXCollections;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.nio.file.Path;

public class MainView {

    private final BorderPane root = new BorderPane();
    private final ListView<AgentEnv> agentList = new ListView<>();
    private final ScanService service;
    private final Path home;

    public MainView(ScanService service, Path home) {
        this.service = service;
        this.home = home;
        build();
        rescan();
    }

    private void build() {
        root.getStyleClass().add("app-root");

        Label brand = new Label("AGENT DOCTOR");
        brand.getStyleClass().add("brand");
        VBox top = new VBox(brand);
        top.getStyleClass().add("topbar");
        root.setTop(top);

        agentList.setCellFactory(list -> new AgentListCell());
        agentList.getStyleClass().add("agent-list");
        agentList.getSelectionModel().selectedItemProperty().addListener(
                (obs, old, current) -> showAgent(current));
        root.setLeft(agentList);

        Label placeholder = new Label("选择一个 Agent 查看配置");
        placeholder.getStyleClass().add("placeholder");
        root.setCenter(placeholder);
    }

    private void rescan() {
        var agents = service.scanAll(home);
        agentList.setItems(FXCollections.observableArrayList(agents));
        agentList.getSelectionModel().selectFirst();
    }

    private void showAgent(AgentEnv env) {
        if (env == null) {
            return;
        }
        VBox detail = new VBox(12);
        detail.getStyleClass().add("detail");
        Label title = new Label(env.displayName());
        title.getStyleClass().add("detail-title");
        Label path = new Label(env.root().toString());
        path.getStyleClass().add("detail-path");
        detail.getChildren().addAll(title, path);
        VBox.setVgrow(detail, Priority.ALWAYS);
        root.setCenter(detail);
    }

    public BorderPane root() {
        return root;
    }
}
