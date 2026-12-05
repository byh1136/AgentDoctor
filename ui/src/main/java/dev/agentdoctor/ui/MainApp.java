package dev.agentdoctor.ui;

import dev.agentdoctor.core.scanner.DefaultScanners;
import dev.agentdoctor.core.scanner.ScannerRegistry;
import dev.agentdoctor.core.service.ScanService;
import dev.agentdoctor.ui.view.MainView;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.nio.file.Path;
import java.util.Objects;

public class MainApp extends Application {

    @Override
    public void start(Stage stage) {
        Path home = Path.of(System.getProperty("user.home"));
        ScanService service = new ScanService(new ScannerRegistry(DefaultScanners.create()));
        MainView view = new MainView(service, home);

        Scene scene = new Scene(view.root(), 1200, 780);
        scene.getStylesheets().add(Objects.requireNonNull(
                getClass().getResource("/app.css")).toExternalForm());

        stage.setTitle("AgentDoctor");
        stage.setMinWidth(1120);
        stage.setMinHeight(680);
        stage.setScene(scene);
        stage.show();
        stage.centerOnScreen();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
