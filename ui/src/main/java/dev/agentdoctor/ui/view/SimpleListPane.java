package dev.agentdoctor.ui.view;

import javafx.collections.FXCollections;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

public class SimpleListPane<T> extends VBox {

    public SimpleListPane(List<T> items, Function<T, String> primary,
                          Function<T, String> secondary, String emptyText) {
        this(items, primary, secondary, emptyText, item -> {
        });
    }

    public SimpleListPane(List<T> items, Function<T, String> primary,
                          Function<T, String> secondary, String emptyText,
                          Consumer<T> onSelect) {
        getStyleClass().add("simple-list");

        if (items.isEmpty()) {
            getChildren().add(emptyState(emptyText));
            return;
        }

        ListView<T> list = new ListView<>(FXCollections.observableArrayList(items));
        list.getStyleClass().add("config-list");
        list.setFixedCellSize(54);
        list.setCellFactory(view -> new ListCell<>() {
            private final Tooltip tip = new Tooltip();

            @Override
            protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                    setTooltip(null);
                    return;
                }
                VBox box = new VBox(3);
                Label p = new Label(primary.apply(item));
                p.getStyleClass().add("row-primary");
                p.setMaxWidth(Double.MAX_VALUE);
                Label s = new Label(secondary.apply(item));
                s.getStyleClass().add("row-secondary");
                s.setMaxWidth(Double.MAX_VALUE);
                box.getChildren().addAll(p, s);

                String secondaryText = secondary.apply(item);
                if (secondaryText != null && !secondaryText.isBlank()) {
                    tip.setText(secondaryText);
                    setTooltip(tip);
                } else {
                    setTooltip(null);
                }
                setGraphic(box);
            }
        });

        // Keep short lists compact instead of stretching empty rows across the tab.
        // Longer lists retain a bounded viewport and scroll normally.
        double listHeight = Math.min(items.size() * 54.0 + 2.0, 440.0);
        list.setPrefHeight(listHeight);
        list.setMinHeight(Region.USE_PREF_SIZE);
        list.setMaxHeight(Region.USE_PREF_SIZE);
        getChildren().add(list);

        list.getSelectionModel().selectedItemProperty().addListener((o, old, cur) -> {
            if (cur != null) {
                onSelect.accept(cur);
            }
        });
    }

    private VBox emptyState(String text) {
        Label icon = new Label("◇");
        icon.getStyleClass().add("empty-icon");
        Label title = new Label(text);
        title.getStyleClass().add("empty-title");
        Label hint = new Label("在全局配置目录中没有找到相关内容");
        hint.getStyleClass().add("empty-hint");

        VBox box = new VBox(8, icon, title, hint);
        box.getStyleClass().add("empty-state");
        box.setAlignment(Pos.CENTER);
        box.setMaxWidth(Double.MAX_VALUE);
        VBox.setVgrow(box, Priority.ALWAYS);
        return box;
    }
}
