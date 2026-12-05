package dev.agentdoctor.ui.view;

import dev.agentdoctor.core.model.Skill;
import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.function.Consumer;

public class SkillsPane extends ScrollPane {

    private static final int MAX_DESC_CHARS = 150;

    public SkillsPane(List<Skill> skills, Consumer<Skill> onSelect) {
        getStyleClass().add("skills-scroll");
        setFitToWidth(true);
        setHbarPolicy(ScrollBarPolicy.NEVER);
        setVbarPolicy(ScrollBarPolicy.AS_NEEDED);

        FlowPane grid = new FlowPane(12, 12);
        grid.getStyleClass().add("skills-grid");
        grid.setPadding(new Insets(2, 4, 4, 0));

        VBox[] selected = new VBox[1];
        for (Skill skill : skills) {
            VBox card = new VBox(6);
            card.getStyleClass().add("skill-card");
            card.setPrefWidth(240);
            card.setMinWidth(240);
            card.setPrefHeight(126);
            card.setMaxHeight(126);

            Label name = new Label(skill.name());
            name.getStyleClass().add("skill-name");
            name.setMaxWidth(Double.MAX_VALUE);
            name.setTooltip(new Tooltip(skill.name()));

            String description = ItemDescriptionCatalog.skill(skill.name(), skill.description()).summary();
            String shown = description.length() > MAX_DESC_CHARS
                    ? description.substring(0, MAX_DESC_CHARS).stripTrailing() + "…"
                    : description;
            Label desc = new Label(shown);
            desc.getStyleClass().add("skill-desc");
            desc.setWrapText(true);
            desc.setMaxWidth(Double.MAX_VALUE);
            desc.setMaxHeight(74);
            if (!description.isBlank()) {
                desc.setTooltip(new Tooltip(description));
            }

            card.getChildren().addAll(name, desc);
            card.setOnMouseClicked(e -> {
                if (selected[0] != null) {
                    selected[0].getStyleClass().remove("selected");
                }
                selected[0] = card;
                card.getStyleClass().add("selected");
                onSelect.accept(skill);
            });
            grid.getChildren().add(card);
        }

        setContent(grid);
    }
}
