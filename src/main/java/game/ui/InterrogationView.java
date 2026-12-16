package game.ui;

import game.core.Constants;
import game.core.GameEngine;
import game.data.GameData;
import game.model.Question;
import game.model.Suspect;
import game.util.PixelImage;
import game.util.Sound;
import java.util.LinkedHashMap;
import java.util.Map;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.util.Duration;

/**
 * 심문: 문장 하나를 고르면 용의자 4명이 동시에 O/X로 답한다(아이콘이 0.4초 간격으로 차례로 뜬다).
 * 규칙은 GameEngine이 판단하고, 여기서는 그리기와 입력만 다룬다.
 */
public final class InterrogationView {
    private static final Duration DEFAULT_REVEAL_STEP = Duration.millis(400);

    private final GameEngine engine;
    private final GameData data;
    private final Duration revealStep;

    private final StackPane root = new StackPane();
    private final VBox questionList = new VBox(6);
    private final Label questionsLeft = Px.at(Ui.label("", 18, UiAssets.TITLE, true), 1010, 24);
    private final Map<String, Button> personalButtons = new LinkedHashMap<>();
    private final ImageButton askButton = new ImageButton("묻는다", "ui_btn_l", this::ask);
    private final ImageButton revisitButton = new ImageButton("", "ui_btn_l");
    private final ImageButton accuseButton = new ImageButton("범인 지목", "ui_btn_danger");
    private final Map<String, Label> bubbles = new LinkedHashMap<>();
    private final DialogueBox dialogue = new DialogueBox();
    private final NotebookView notebook;
    private final PersonalTalkView personalTalk;
    private final ImageButton notebookButton = new ImageButton("수첩", "ui_btn_s");
    private final ImageButton personalOpenButton = new ImageButton("개인 심문", "ui_btn_s");
    private final StackPane picker = new StackPane();

    private String selected;
    private boolean busy;

    public InterrogationView(GameEngine engine, Runnable onRevisit, Runnable onAccuse) {
        this(engine, onRevisit, onAccuse, DEFAULT_REVEAL_STEP);
    }

    /** revealStep: 답 아이콘이 뜨는 간격(테스트에서는 짧게 준다). */
    InterrogationView(GameEngine engine, Runnable onRevisit, Runnable onAccuse, Duration revealStep) {
        this.engine = engine;
        this.data = engine.data();
        this.revealStep = revealStep;

        questionsLeft.setId("questions-left");
        askButton.setId("ask-button");
        revisitButton.setId("revisit-button");
        revisitButton.setOnAction(e -> onRevisit.run());
        accuseButton.setId("accuse-button");
        accuseButton.setOnAction(e -> onAccuse.run());
        notebook = new NotebookView(engine, () -> {});
        personalTalk = new PersonalTalkView(engine, () -> {
            busy = false;
            refresh();
        });
        notebookButton.setId("notebook-open");
        notebookButton.setOnAction(e -> notebook.open());
        personalOpenButton.setId("personal-open");
        personalOpenButton.setOnAction(e -> openPicker());

        Pane main = Px.screen();
        addBackground(main);
        buildTop(main);
        buildQuestionPanel(main);
        buildSuspects(main);
        buildBottom(main);
        buildPicker();
        root.getChildren().addAll(main, notebook.root(), picker, personalTalk.root(), dialogue);
        root.setAlignment(Pos.TOP_LEFT);

        refresh();
    }

    public Parent root() {
        return root;
    }

    // ---------- 조립 ----------

    /** 맨 아래 층에 심문실 배경(1280x720)을 깐다. 그림이 없을 때만 단색 바탕을 쓴다. */
    private void addBackground(Pane main) {
        java.net.URL url = getClass().getResource(SceneLayout.SCENE_ROOT + "interrogation/bg.png");
        if (url == null) {
            System.out.println("[장면] 이미지 없음: " + SceneLayout.SCENE_ROOT + "interrogation/bg.png");
            return;
        }
        javafx.scene.image.ImageView bg = new javafx.scene.image.ImageView(new javafx.scene.image.Image(url.toExternalForm()));
        bg.setFitWidth(1280);
        bg.setFitHeight(720);
        bg.setSmooth(true);
        bg.setMouseTransparent(true);
        main.setStyle("-fx-background-color: transparent;");
        main.getChildren().add(bg);
    }

    /** 배경 위에서도 읽히게 글자에 그림자를 준다. */
    private static <T extends Node> T shadowed(T node) {
        node.setEffect(new javafx.scene.effect.DropShadow(4, Color.rgb(0, 0, 0, 0.8)));
        return node;
    }

    private void buildTop(Pane main) {
        main.getChildren().addAll(Px.pic("ui_hud_top", 1280, 80, "#231c33"),
                Px.at(Ui.label("심문", 28, UiAssets.TITLE, true), 28, 20), questionsLeft);
    }

    /** 질문 목록: (20,114)부터 ui_q_row 470x36, 42px 간격, 세로 스크롤. */
    private void buildQuestionPanel(Pane main) {
        ScrollPane scroll = new ScrollPane(questionList);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setStyle("-fx-background: transparent; -fx-background-color: transparent;");
        scroll.setPrefSize(496, 410);
        scroll.setMinSize(496, 410);
        scroll.setMaxSize(496, 410);
        main.getChildren().addAll(Px.at(shadowed(Ui.label("질문을 고르세요", 16, UiAssets.SUB, false)), 20, 88),
                Px.at(scroll, 20, 114), Px.at(askButton, 105, 544));
    }

    /** 용의자 4명: 초상 액자 ui_frame_portrait_m 140x140, x=560부터 176px 간격, y=230. */
    private void buildSuspects(Pane main) {
        int i = 0;
        for (Suspect s : data.suspects()) {
            double x = 560 + 176 * i++;
            Label bubble = Ui.label("", 1, UiAssets.BODY, true);
            bubble.setId("bubble-" + s.id());
            bubble.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
            bubble.setVisible(false);
            bubbles.put(s.id(), bubble);

            Label name = Ui.label(s.name(), 18, UiAssets.BODY, true);
            name.setPrefWidth(140);
            name.setAlignment(Pos.CENTER);
            shadowed(name);
            main.getChildren().addAll(
                    Px.at(Px.pic("ui_frame_portrait_m", 140, 140, "#3b2f52"), x, 230),
                    Px.at(PixelImage.node(s.portrait(), s.name(), 124, 124, Color.web("#4a3d63")), x + 8, 238),
                    Px.at(bubble, x + 38, 158),
                    Px.at(name, x, 378));
        }
    }

    private void buildBottom(Pane main) {
        main.getChildren().addAll(Px.at(Px.pic("ui_hud_bottom", 1280, 72, "#231c33"), 0, 648),
                Px.at(notebookButton, 28, 664), Px.at(personalOpenButton, 162, 664), Px.at(revisitButton, 758, 662), Px.at(accuseButton, 1072, 664));
    }

    // ---------- 질문하기 ----------

    private void ask() {
        if (busy || selected == null) {
            return;
        }
        GameEngine.AskResult result = engine.ask(selected);
        Sound.play("ask");
        selected = null;
        busy = true;
        bubbles.values().forEach(b -> b.setVisible(false));
        refresh();

        Timeline reveal = new Timeline();
        int i = 1;
        for (Map.Entry<String, Boolean> a : result.answers().entrySet()) {
            Label bubble = bubbles.get(a.getKey());
            boolean yes = a.getValue();
            reveal.getKeyFrames().add(new KeyFrame(revealStep.multiply(i++), e -> showAnswer(bubble, yes)));
        }
        reveal.getKeyFrames().add(new KeyFrame(revealStep.multiply(i - 1).add(Duration.millis(300)), e -> {
            busy = false;
            refresh();
            if (result.monologueKey() != null) {
                dialogue.show("형사", data.dialogue().monologue().getOrDefault(result.monologueKey(), ""), null);
            }
        }));
        reveal.play();
    }

    // ---------- 개인 심문 ----------

    /** 개인 심문란: 이야기해 볼 인물의 프로필을 고른다. */
    private void buildPicker() {
        javafx.scene.layout.HBox row = new javafx.scene.layout.HBox(24);
        row.setAlignment(Pos.CENTER);
        for (Suspect s : data.suspects()) {
            Button profile = new Button();
            profile.setId("personal-" + s.id());
            StackPane face = new StackPane(Px.pic("ui_frame_portrait_m", 140, 140, "#3b2f52"),
                    PixelImage.node(s.portrait(), s.name(), 124, 124, Color.web("#4a3d63")));
            Label name = Ui.label(s.name(), 18, UiAssets.BODY, true);
            VBox card = new VBox(8, face, name);
            card.setAlignment(Pos.CENTER);
            profile.setGraphic(card);
            profile.setStyle("-fx-background-color: transparent; -fx-padding: 8; -fx-cursor: hand;");
            profile.setOnAction(e -> talk(s));
            personalButtons.put(s.id(), profile);
            row.getChildren().add(profile);
        }
        ImageButton close = new ImageButton("닫기", "ui_btn_m", () -> picker.setVisible(false));
        close.setId("personal-picker-close");
        VBox page = new VBox(28, Ui.label("개인 심문 — 이야기해 볼 인물을 고르세요", 24, UiAssets.TITLE, true), row, close);
        page.setAlignment(Pos.CENTER);
        picker.getChildren().add(page);
        picker.setId("personal-picker");
        picker.setStyle("-fx-background-color: rgba(0, 0, 0, 0.85);");
        Px.blurBehind(picker, 8);
        picker.setVisible(false);
        picker.setOnMouseClicked(e -> e.consume());
    }

    private void openPicker() {
        if (busy) {
            return;
        }
        refresh();
        picker.setVisible(true);
    }

    /** 한 용의자와 개인 심문: 얼굴 클로즈업 화면이 덮이고, 끝나면 돌아와 버튼이 "완료"로 바뀐다. */
    private void talk(Suspect s) {
        if (busy || !engine.canTalkPersonally(s.id())) {
            return;
        }
        busy = true;
        picker.setVisible(false);
        personalTalk.open(s);
        refresh();
    }

    private String nameOf(String id) {
        return data.suspect(id).name();
    }

    private static void showAnswer(Label bubble, boolean yes) {
        bubble.setText(yes ? "O" : "X");
        bubble.setGraphic(Px.pic(yes ? "ui_icon_o" : "ui_icon_x", 64, 64, yes ? "#219653" : Ui.DANGER));
        bubble.setVisible(true);
    }

    // ---------- 갱신 ----------

    /** 질문 목록, 버튼 활성 상태, 남은 횟수 표시를 현재 상태에 맞춘다. */
    private void refresh() {
        int left = engine.state().questionsLeft();
        questionsLeft.setText("남은 질문 " + left + "/" + Constants.MAX_QUESTIONS);
        personalOpenButton.setDisable(busy || engine.state().personalLeft() <= 0);
        personalButtons.forEach((id, b) -> {
            boolean done = engine.state().personalDone().contains(id);
            Label n = (Label) ((VBox) b.getGraphic()).getChildren().get(1);
            n.setText(done ? "✔ " + nameOf(id) : nameOf(id));
            b.setOpacity(done ? 0.5 : 1.0);
            b.setDisable(busy || !engine.canTalkPersonally(id));
        });

        questionList.getChildren().clear();
        for (Question q : data.questions()) {
            questionList.getChildren().add(questionButton(q, left));
        }

        askButton.setDisable(busy || selected == null || left <= 0);

        revisitButton.setText("현장으로 돌아가기 (남은 " + engine.state().visitsLeft() + "회)");
        revisitButton.setDisable(busy || !engine.canRevisit());
        accuseButton.setDisable(busy);
    }

    private ImageButton questionButton(Question q, int left) {
        boolean asked = engine.state().askedQuestions().contains(q.id());
        boolean unlocked = engine.isUnlocked(q);
        boolean isSelected = q.id().equals(selected);

        ImageButton b = new ImageButton(asked ? "✔ " + q.text() : unlocked ? q.text() : "???", "ui_q_row");
        b.setId("q-" + q.id());
        b.setDisable(busy || asked || !unlocked || left <= 0);
        String skin = asked ? "_done" : !unlocked ? "_locked" : isSelected ? "_selected" : null;
        b.setRowLook(skin, asked ? "#6e6280" : unlocked ? UiAssets.BODY : "#4f4560");
        b.setOnAction(e -> {
            selected = q.id();
            refresh();
        });
        return b;
    }
}
