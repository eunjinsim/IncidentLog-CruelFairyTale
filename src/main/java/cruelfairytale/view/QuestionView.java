package cruelfairytale.view;

import cruelfairytale.logic.GameEngine;
import cruelfairytale.model.Case;
import cruelfairytale.model.Clue;
import cruelfairytale.model.GameState;
import cruelfairytale.model.Question;
import cruelfairytale.model.Suspect;
import cruelfairytale.model.Truth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

/** 질문 화면: 질문 하나로 4명이 동시에 O/X 반응을 보이고, 단서를 제시할 수도 있다. */
final class QuestionView {
    private QuestionView() {}

    static Parent build(Navigator nav) {
        GameEngine engine = nav.engine();
        Case c = engine.getCase();
        GameState state = engine.getState();

        Label remaining = Ui.label("", "counter");
        Label message = Ui.label("질문을 고르면 네 사람이 동시에 반응합니다.", "message");

        // 오른쪽 위: 용의자 4명 + O/X
        Map<String, Label> reactionLabels = new LinkedHashMap<>();
        HBox suspectRow = new HBox(14);
        suspectRow.setAlignment(Pos.CENTER);
        for (Suspect s : c.getSuspects()) {
            Label reaction = Ui.label("?", "reaction");
            reactionLabels.put(s.getId(), reaction);
            VBox card = new VBox(6, PixelImages.sprite(s.getImage(), s.getName().substring(0, 1), 4),
                    Ui.label(s.getName(), "suspect-name"), reaction);
            card.setAlignment(Pos.CENTER);
            card.getStyleClass().add("card");
            suspectRow.getChildren().add(card);
        }

        // 왼쪽: 질문 목록
        List<Button> questionButtons = new ArrayList<>();
        VBox questionList = new VBox(6);
        for (Question q : c.getQuestions()) {
            Button b = new Button(q.getText());
            b.setWrapText(true);
            b.setMaxWidth(Double.MAX_VALUE);
            b.getStyleClass().add("question-button");
            if (state.hasAsked(q.getId())) {
                b.setDisable(true);
            }
            b.setOnAction(e -> {
                Map<String, Boolean> result = engine.ask(q.getId());
                result.forEach((id, o) -> {
                    Label l = reactionLabels.get(id);
                    l.setText(o ? "O" : "X");
                    l.getStyleClass().removeAll("reaction-o", "reaction-x");
                    l.getStyleClass().add(o ? "reaction-o" : "reaction-x");
                });
                b.setDisable(true);
                boolean any = result.containsValue(true);
                message.setText(any
                        ? "O 반응을 보인 사람의 진술이 수첩에 기록되었다."
                        : "아무도 눈에 띄는 반응을 보이지 않았다.");
                refresh(remaining, state, questionButtons, message);
            });
            questionButtons.add(b);
            questionList.getChildren().add(b);
        }
        ScrollPane scroll = new ScrollPane(questionList);
        scroll.setFitToWidth(true);
        scroll.setPrefWidth(400);
        scroll.setMinWidth(400);
        scroll.getStyleClass().add("scroll");

        // 오른쪽 아래: 단서 제시
        VBox presentBox = buildPresentPanel(engine, message);

        VBox right = new VBox(16, suspectRow, presentBox);
        HBox.setHgrow(right, Priority.ALWAYS);
        HBox center = new HBox(16, scroll, right);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox top = new HBox(12, Ui.button("← 현장으로", nav::toExplore),
                Ui.label("심문", "heading"), spacer, remaining);
        top.setAlignment(Pos.CENTER_LEFT);

        BorderPane root = new BorderPane();
        root.getStyleClass().add("root-pane");
        root.setPadding(new Insets(16));
        root.setTop(top);
        root.setCenter(center);
        root.setBottom(message);
        BorderPane.setMargin(center, new Insets(12, 0, 12, 0));

        refresh(remaining, state, questionButtons, null);
        return root;
    }

    private static VBox buildPresentPanel(GameEngine engine, Label message) {
        Case c = engine.getCase();
        GameState state = engine.getState();

        ComboBox<Clue> clueBox = new ComboBox<>();
        for (String id : state.getFoundClueIds()) {
            clueBox.getItems().add(c.findClue(id));
        }
        clueBox.setConverter(nameConverter(Clue::getName));
        clueBox.setPromptText(clueBox.getItems().isEmpty() ? "획득한 단서 없음" : "단서 선택");
        clueBox.setDisable(clueBox.getItems().isEmpty());

        ComboBox<Suspect> suspectBox = new ComboBox<>();
        suspectBox.getItems().addAll(c.getSuspects());
        suspectBox.setConverter(nameConverter(Suspect::getName));
        suspectBox.setPromptText("용의자 선택");

        Button present = Ui.button("제시", () -> {
            Clue clue = clueBox.getValue();
            Suspect suspect = suspectBox.getValue();
            if (clue == null || suspect == null) {
                message.setText("제시할 단서와 용의자를 모두 고르세요.");
                return;
            }
            Optional<Truth> truth = engine.presentClue(clue.getId(), suspect.getId());
            message.setText(truth
                    .map(t -> suspect.getName() + "의 표정이 굳었다. 진술이 수첩에 기록되었다: " + t.getText())
                    .orElse(suspect.getName() + "은(는) 그 단서에 별다른 반응을 보이지 않는다."));
        });
        present.setDisable(clueBox.getItems().isEmpty());

        HBox row = new HBox(10, clueBox, suspectBox, present);
        row.setAlignment(Pos.CENTER_LEFT);
        VBox box = new VBox(8, Ui.label("단서 제시 (질문 횟수를 쓰지 않습니다)", "heading-small"), row);
        box.getStyleClass().add("card");
        box.setPadding(new Insets(12));
        return box;
    }

    private static <T> StringConverter<T> nameConverter(java.util.function.Function<T, String> name) {
        return new StringConverter<>() {
            @Override public String toString(T t) { return t == null ? "" : name.apply(t); }
            @Override public T fromString(String s) { return null; }
        };
    }

    /** 남은 횟수 표시를 갱신하고, 횟수가 0이면 남은 질문을 모두 잠근다. */
    private static void refresh(Label remaining, GameState state, List<Button> buttons, Label message) {
        remaining.setText("남은 질문 " + state.getRemainingQuestions() + " / " + GameState.INITIAL_QUESTIONS);
        if (state.getRemainingQuestions() <= 0) {
            buttons.forEach(b -> b.setDisable(true));
            if (message != null) {
                message.setText(message.getText() + "\n질문 기회를 모두 썼다. 단서를 제시하거나 범인을 지목하자.");
            }
        }
    }
}
