package dev.agentdoctor.ui.view;

import javafx.collections.FXCollections;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.function.Function;

public class SimpleListPane<T> extends VBox {

    public SimpleListPane(List<T> items, Function<T, String> primary,
                          Function<T, String> secondary, String emptyText) {
        getStyleClass().add("simple-list");
        if (items.isEmpty()) {
            Label empty = new Label(emptyText);
            empty.getStyleClass().add("placeholder");
            getChildren().add(empty);
            return;
        }
        ListView<T> list = new ListView<>(FXCollections.observableArrayList(items));
        list.setCellFactory(view -> new javafx.scene.control.ListCell<>() {
            @Override
            protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                    return;
                }
                VBox box = new VBox(2);
                Label p = new Label(primary.apply(item));
                p.getStyleClass().add("row-primary");
                Label s = new Label(secondary.apply(item));
                s.getStyleClass().add("row-secondary");
                box.getChildren().addAll(p, s);
                setGraphic(box);
            }
        });
        getChildren().add(list);
    }

    public SimpleListPane(List<T> items, Function<T, String> primary,
                          Function<T, String> secondary, String emptyText,
                          java.util.function.Consumer<T> onSelect) {
        this(items, primary, secondary, emptyText);
        getChildren().stream()
                .filter(n -> n instanceof ListView<?>)
                .map(n -> (ListView<T>) n)
                .findFirst()
                .ifPresent(lv -> lv.getSelectionModel().selectedItemProperty()
                        .addListener((o, old, cur) -> {
                            if (cur != null) {
                                onSelect.accept(cur);
                            }
                        }));
    }
}
