package dev.agentdoctor.ui.view;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class PreviewPane extends VBox {

    private final Label pathLabel = new Label();
    private final TextArea area = new TextArea();
    private final Label placeholder = new Label("点击左侧条目查看原文");
    private final StackPane areaHolder = new StackPane(placeholder, area);

    public PreviewPane(Runnable onClose) {
        getStyleClass().add("preview-pane");
        setSpacing(8);

        pathLabel.getStyleClass().add("preview-path");
        pathLabel.setMaxWidth(Double.MAX_VALUE);
        pathLabel.setTextOverrun(javafx.scene.control.OverrunStyle.ELLIPSIS);
        HBox.setHgrow(pathLabel, Priority.ALWAYS);

        Button close = new Button("✕");
        close.getStyleClass().add("preview-close");
        close.setFocusTraversable(false);
        close.setTooltip(new Tooltip("关闭预览"));
        close.setOnAction(e -> onClose.run());

        HBox header = new HBox(8, pathLabel, close);
        header.getStyleClass().add("preview-header");
        header.setAlignment(Pos.CENTER_LEFT);

        placeholder.getStyleClass().add("preview-empty");
        area.setEditable(false);
        area.setWrapText(true);
        area.getStyleClass().add("preview-area");
        area.setVisible(false);
        areaHolder.getChildren().setAll(placeholder, area);

        getChildren().addAll(header, areaHolder);
        VBox.setVgrow(areaHolder, Priority.ALWAYS);
    }

    public void show(Path file) {
        setVisible(true);
        setManaged(true);
        pathLabel.setText(file == null ? "" : file.toString());
        pathLabel.setTooltip(file == null ? null : new Tooltip(file.toString()));

        if (file == null || !Files.isRegularFile(file)) {
            showMessage(file == null ? "点击左侧条目查看原文" : "文件不存在或不可读");
            return;
        }
        try {
            String text = Files.readString(file, StandardCharsets.UTF_8);
            if (Files.size(file) > 1024 * 1024) {
                text = text.substring(0, 1024 * 1024) + "\n… 文件超过 1 MB，已截断";
            }
            area.setText(text);
            area.positionCaret(0);
            area.setVisible(true);
            placeholder.setVisible(false);
        } catch (IOException e) {
            showMessage("读取失败：" + e.getMessage());
        }
    }

    public void clear() {
        area.clear();
        pathLabel.setText("");
        pathLabel.setTooltip(null);
        showMessage("点击左侧条目查看原文");
    }

    private void showMessage(String message) {
        area.setVisible(false);
        placeholder.setText(message);
        placeholder.setVisible(true);
    }
}
