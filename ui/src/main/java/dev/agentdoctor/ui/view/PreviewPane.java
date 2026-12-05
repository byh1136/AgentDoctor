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
import java.util.List;

public class PreviewPane extends VBox {

    private final Label pathLabel = new Label();
    private final Label categoryLabel = new Label();
    private final Label titleLabel = new Label();
    private final Label summaryLabel = new Label();
    private final VBox detailList = new VBox(5);
    private final TextArea area = new TextArea();
    private final Label placeholder = new Label("点击左侧条目查看原文");
    private final StackPane areaHolder = new StackPane(placeholder, area);
    private final Label sourceTitle = new Label("配置原文");

    public PreviewPane(Runnable onClose) {
        getStyleClass().add("preview-pane");
        setSpacing(8);

        pathLabel.getStyleClass().add("preview-path");
        pathLabel.setMaxWidth(Double.MAX_VALUE);
        pathLabel.setTextOverrun(javafx.scene.control.OverrunStyle.ELLIPSIS);
        HBox.setHgrow(pathLabel, Priority.ALWAYS);

        categoryLabel.getStyleClass().add("preview-category");
        titleLabel.getStyleClass().add("preview-title");
        summaryLabel.getStyleClass().add("preview-summary");
        summaryLabel.setWrapText(true);
        detailList.getStyleClass().add("preview-details");

        VBox explanation = new VBox(7, categoryLabel, titleLabel, summaryLabel, detailList);
        explanation.getStyleClass().add("preview-explanation");
        explanation.setMaxWidth(Double.MAX_VALUE);
        sourceTitle.getStyleClass().add("preview-source-title");

        Button close = new Button("×");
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

        getChildren().addAll(header, explanation, sourceTitle, areaHolder);
        VBox.setVgrow(areaHolder, Priority.ALWAYS);
    }

    public void show(Path file) {
        String title = file == null || file.getFileName() == null
                ? "配置文件" : file.getFileName().toString();
        show(new ItemDescriptionCatalog.Description(
                "配置文件", title, "点击左侧条目查看配置文件原文。", List.of()), file);
    }

    public void show(ItemDescriptionCatalog.Description description, Path file) {
        setVisible(true);
        setManaged(true);
        categoryLabel.setText(description == null ? "" : description.category());
        titleLabel.setText(description == null ? "" : description.title());
        summaryLabel.setText(description == null ? "" : description.summary());
        detailList.getChildren().clear();
        if (description != null) {
            for (String detail : description.details()) {
                Label item = new Label("• " + detail);
                item.getStyleClass().add("preview-detail");
                item.setWrapText(true);
                detailList.getChildren().add(item);
            }
        }
        pathLabel.setText(file == null ? "" : file.toString());
        pathLabel.setTooltip(file == null ? null : new Tooltip(file.toString()));

        if (file == null || !Files.isRegularFile(file)) {
            showMessage(file == null ? "暂无配置原文" : "文件不存在或不可读");
            return;
        }
        try {
            String text = Files.readString(file, StandardCharsets.UTF_8);
            if (Files.size(file) > 1024 * 1024) {
                text = text.substring(0, 1024 * 1024) + "\n…文件超过 1 MB，已截断";
            }
            area.setText(SecretRedactor.redact(text));
            area.positionCaret(0);
            area.setVisible(true);
            placeholder.setVisible(false);
        } catch (IOException e) {
            showMessage("读取失败：" + e.getMessage());
        }
    }

    public void clear() {
        area.clear();
        categoryLabel.setText("");
        titleLabel.setText("");
        summaryLabel.setText("");
        detailList.getChildren().clear();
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
