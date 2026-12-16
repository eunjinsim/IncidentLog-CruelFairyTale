package cruelfairytale.view;

import cruelfairytale.logic.GameEngine;
import cruelfairytale.model.Case;
import cruelfairytale.model.Clue;
import cruelfairytale.model.GameState;
import cruelfairytale.model.Place;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/** 현장 탐색: 장소를 옮기고, 장면 속 단서를 클릭해 줍는다. */
final class ExploreView {
    private ExploreView() {}

    static Parent build(Navigator nav) {
        GameEngine engine = nav.engine();
        Case c = engine.getCase();
        GameState state = engine.getState();
        Place place = c.findPlace(state.getCurrentPlaceId());

        // 위: 장소 이동 + 남은 질문
        HBox top = new HBox(8);
        top.setAlignment(Pos.CENTER_LEFT);
        for (Place p : c.getPlaces()) {
            Button b = Ui.button(p.getName(), () -> {
                engine.moveTo(p.getId());
                nav.toExplore();
            });
            if (p.getId().equals(place.getId())) {
                b.getStyleClass().add("selected");
                b.setDisable(true);
            }
            top.getChildren().add(b);
        }
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        top.getChildren().addAll(spacer, Ui.label(
                "남은 질문 " + state.getRemainingQuestions() + " / " + GameState.INITIAL_QUESTIONS, "counter"));

        // 아래: 메시지
        Label message = Ui.label(place.getDescription(), "message");

        // 가운데: 배경 + 단서
        HBox clueRow = new HBox(40);
        clueRow.setAlignment(Pos.CENTER);
        for (String clueId : place.getClueIds()) {
            Clue clue = c.findClue(clueId);
            Label name = Ui.label((state.hasClue(clueId) ? "✔ " : "") + clue.getName(), "clue-name");
            VBox graphic = new VBox(6, PixelImages.sprite(clue.getImage(), "?", 4), name);
            graphic.setAlignment(Pos.CENTER);
            Button clueButton = new Button();
            clueButton.setGraphic(graphic);
            clueButton.getStyleClass().add("clue-button");
            clueButton.setOnAction(e -> {
                boolean isNew = engine.collectClue(clueId);
                name.setText("✔ " + clue.getName());
                message.setText((isNew ? "단서 획득! " : "이미 획득한 단서. ")
                        + clue.getName() + " — " + clue.getDescription());
            });
            clueRow.getChildren().add(clueButton);
        }
        StackPane stage = new StackPane(PixelImages.background(place.getBackground(), 920, 400), clueRow);
        stage.setPrefHeight(400);
        stage.getStyleClass().add("stage");

        HBox nav3 = new HBox(12,
                Ui.button("질문하기", nav::toQuestion),
                Ui.button("수첩", nav::toNotebook),
                Ui.button("범인 지목", nav::toAccuse));
        nav3.setAlignment(Pos.CENTER_RIGHT);
        VBox bottom = new VBox(10, message, nav3);

        BorderPane root = new BorderPane();
        root.getStyleClass().add("root-pane");
        root.setPadding(new Insets(16));
        root.setTop(top);
        root.setCenter(stage);
        root.setBottom(bottom);
        BorderPane.setMargin(stage, new Insets(12, 0, 12, 0));
        return root;
    }
}
