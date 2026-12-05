package dev.agentdoctor.ui.view;

import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class PreviewPane extends VBox {

    private final Label pathLabel = new Label();
    private final TextArea area = new TextArea();

    public PreviewPane() {
        getStyleClass().add("preview-pane");
        pathLabel.getStyleClass().add("preview-path");
        area.setEditable(false);
        area.setWrapText(false);
        area.getStyleClass().add("preview-area");
        area.setPrefRowCount(18);
        getChildren().addAll(pathLabel, area);
        setSpacing(6);
    }

    public void show(Path file) {
        pathLabel.setText(file == null ? "" : file.toString());
        if (file == null || !Files.isRegularFile(file)) {
            area.setText("（文件不存在或不可读）");
            return;
        }
        try {
            long size = Files.size(file);
            String text = Files.readString(file, StandardCharsets.UTF_8);
            if (size > 1024 * 1024) {
                text = text.substring(0, 1024 * 1024) + "\n…（文件超过 1 MB，已截断）";
            }
            area.setText(text);
        } catch (IOException e) {
            area.setText("读取失败：" + e.getMessage());
        }
    }
}
