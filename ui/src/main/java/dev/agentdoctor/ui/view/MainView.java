package dev.agentdoctor.ui.view;

import dev.agentdoctor.core.detect.DuplicateDetector;
import dev.agentdoctor.core.detect.McpConflictDetector;
import dev.agentdoctor.core.export.JsonExporter;
import dev.agentdoctor.core.model.AgentEnv;
import dev.agentdoctor.core.model.Findings;
import dev.agentdoctor.core.service.ScanService;
import javafx.collections.FXCollections;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.nio.file.Path;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class MainView {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final BorderPane root = new BorderPane();
    private final ListView<AgentEnv> agentList = new ListView<>();
    private final Button rescanBtn = new Button("重新扫描");
    private final Label statusLeft = new Label("只读模式 · 本地扫描 · 不上传数据");
    private final Label statusRight = new Label("尚未扫描");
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

        Label mark = new Label("◆");
        mark.getStyleClass().add("brand-mark");
        Label brand = new Label("AGENT DOCTOR");
        brand.getStyleClass().add("brand");
        HBox brandBox = new HBox(7, mark, brand);
        brandBox.setAlignment(Pos.CENTER_LEFT);

        rescanBtn.getStyleClass().add("btn");
        rescanBtn.setOnAction(e -> rescan());
        Button exportBtn = new Button("导出 JSON");
        exportBtn.getStyleClass().add("btn-primary");
        exportBtn.setOnAction(e -> exportJson());

        HBox spacer = new HBox();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox top = new HBox(10, brandBox, spacer, rescanBtn, exportBtn);
        top.getStyleClass().add("topbar");
        top.setAlignment(Pos.CENTER_LEFT);
        root.setTop(top);

        Label sideTitle = new Label("AGENTS");
        sideTitle.getStyleClass().add("sidebar-title");
        agentList.setCellFactory(list -> new AgentListCell());
        agentList.getStyleClass().add("agent-list");
        agentList.setPlaceholder(new Label("没有检测到 Agent"));
        agentList.getSelectionModel().selectedItemProperty().addListener(
                (obs, old, current) -> showAgent(current));
        VBox side = new VBox(8, sideTitle, agentList);
        side.getStyleClass().add("sidebar");
        VBox.setVgrow(agentList, Priority.ALWAYS);
        root.setLeft(side);

        Label placeholder = new Label("选择左侧 Agent 查看配置");
        placeholder.getStyleClass().add("placeholder");
        root.setCenter(placeholder);

        statusLeft.getStyleClass().add("status-text");
        statusRight.getStyleClass().add("status-text");
        HBox statusSpacer = new HBox();
        HBox.setHgrow(statusSpacer, Priority.ALWAYS);
        HBox status = new HBox(statusLeft, statusSpacer, statusRight);
        status.getStyleClass().add("statusbar");
        status.setAlignment(Pos.CENTER_LEFT);
        root.setBottom(status);
    }

    private void rescan() {
        AgentEnv current = agentList.getSelectionModel().getSelectedItem();
        String selectedName = current == null ? null : current.displayName();

        rescanBtn.setDisable(true);
        rescanBtn.setText("扫描中…");
        statusRight.setText("正在扫描…");

        javafx.concurrent.Task<List<AgentEnv>> task = new javafx.concurrent.Task<>() {
            @Override
            protected List<AgentEnv> call() {
                return service.scanAll(home);
            }
        };
        task.setOnSucceeded(e -> {
            List<AgentEnv> envs = task.getValue();
            agentList.setItems(FXCollections.observableArrayList(envs));

            AgentEnv pick = null;
            for (AgentEnv env : envs) {
                if (env.displayName().equals(selectedName)) {
                    pick = env;
                    break;
                }
            }
            if (pick == null && !envs.isEmpty()) {
                pick = envs.get(0);
            }
            if (pick != null) {
                agentList.getSelectionModel().select(pick);
            } else {
                root.setCenter(new Label("没有检测到任何 Agent"));
            }

            statusRight.setText("上次扫描 " + LocalTime.now().format(TIME)
                    + " · " + envs.size() + " 个 Agent");
            rescanBtn.setDisable(false);
            rescanBtn.setText("重新扫描");
        });
        task.setOnFailed(e -> {
            statusRight.setText("扫描失败");
            rescanBtn.setDisable(false);
            rescanBtn.setText("重新扫描");
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("AgentDoctor");
            alert.setHeaderText("扫描失败");
            alert.setContentText(String.valueOf(task.getException()));
            alert.showAndWait();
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
            statusRight.setText("已导出 " + file.getName());
        } catch (Exception ex) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("AgentDoctor");
            alert.setHeaderText("导出失败");
            alert.setContentText(ex.getMessage());
            alert.showAndWait();
        }
    }

    public BorderPane root() {
        return root;
    }
}
