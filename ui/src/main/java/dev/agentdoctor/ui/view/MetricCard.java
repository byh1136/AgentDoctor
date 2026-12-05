package dev.agentdoctor.ui.view;

import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

public class MetricCard extends VBox {

    public MetricCard(String title, String value, String subtitle) {
        getStyleClass().add("metric-card");
        Label t = new Label(title.toUpperCase());
        t.getStyleClass().add("metric-title");
        Label v = new Label(value);
        v.getStyleClass().add("metric-value");
        Label s = new Label(subtitle);
        s.getStyleClass().add("metric-sub");
        getChildren().addAll(t, v, s);
        setSpacing(4);
    }
}
