package dev.agentdoctor.ui.view;

import dev.agentdoctor.core.detect.DuplicateDetector;
import dev.agentdoctor.core.detect.McpConflictDetector;
import dev.agentdoctor.core.export.JsonExporter;
import dev.agentdoctor.core.model.AgentEnv;
import dev.agentdoctor.core.model.Findings;
import dev.agentdoctor.core.service.ScanService;
import javafx.collections.FXCollections;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.stage.FileChooser;

import java.nio.file.Path;
import java.util.List;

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
        Button rescanBtn = new Button("重新扫描");
        rescanBtn.getStyleClass().add("btn");
        rescanBtn.setOnAction(e -> rescan());
        Button exportBtn = new Button("导出 JSON");
        exportBtn.getStyleClass().add("btn-primary");
        exportBtn.setOnAction(e -> exportJson());
        HBox spacer = new HBox();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox top = new HBox(10, brand, spacer, rescanBtn, exportBtn);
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

        Label status = new Label("只读模式 · 本地扫描 · 不上传数据");
        status.getStyleClass().add("statusbar");
        root.setBottom(status);
    }

    private void rescan() {
        javafx.concurrent.Task<List<AgentEnv>> task = new javafx.concurrent.Task<>() {
            @Override
            protected List<AgentEnv> call() {
                return service.scanAll(home);
            }
        };
        task.setOnSucceeded(e -> {
            agentList.setItems(FXCollections.observableArrayList(task.getValue()));
            agentList.getSelectionModel().selectFirst();
        });
        new Thread(task, "rescan").start();
    }

    private void showAgent(AgentEnv env) {
        if (env == null) {
            return;
        }
        root.setCenter(new DetailPane(env));
    }

    private void exportJson() {
        List<AgentEnv> agents = agentList.getItems();
        Findings findings = new Findings(
                new DuplicateDetector().detect(agents),
                new McpConflictDetector().detect(agents));
        FileChooser chooser = new FileChooser();
        chooser.setTitle("导出扫描报告");
        chooser.setInitialFileName("agentdoctor-report.json");
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("JSON", "*.json"));
        var file = chooser.showSaveDialog(root.getScene().getWindow());
        if (file == null) {
            return;
        }
        try {
            new JsonExporter().export(Path.of(file.toURI()), agents, findings);
        } catch (Exception ex) {
            javafx.scene.control.Alert alert =
                    new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.ERROR);
            alert.setHeaderText("导出失败");
            alert.setContentText(ex.getMessage());
            alert.showAndWait();
        }
    }

    public BorderPane root() {
        return root;
    }
}
