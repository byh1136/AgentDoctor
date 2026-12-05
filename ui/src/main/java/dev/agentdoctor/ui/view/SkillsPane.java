package dev.agentdoctor.ui.view;

import dev.agentdoctor.core.model.Skill;
import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;

public class SkillsPane extends FlowPane {

    public SkillsPane(java.util.List<Skill> skills) {
        getStyleClass().add("skills-grid");
        setHgap(10);
        setVgap(10);
        setPadding(new Insets(12));
        for (Skill skill : skills) {
            VBox card = new VBox(4);
            card.getStyleClass().add("skill-card");
            Label name = new Label(skill.name());
            name.getStyleClass().add("skill-name");
            Label desc = new Label(skill.description() == null ? "" : skill.description());
            desc.getStyleClass().add("skill-desc");
            desc.setWrapText(true);
            card.getChildren().addAll(name, desc);
            getChildren().add(card);
        }
    }
}
