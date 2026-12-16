package game.ui;

import game.core.Constants;
import game.core.GameEngine;
import game.model.PersonalTalk;
import game.model.Suspect;
import game.util.Faces;
import game.util.PixelImage;
import java.util.List;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.application.Platform;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.Node;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.layout.VBox;

/**
 * 개인 심문: 용의자 얼굴이 크게 나오고, 질문 목록에서 하나를 물어 답을 들을 때마다 새 질문이 목록 끝에 늘어난다
 * (목록은 스크롤로 본다). 모두 Constants.PERSONAL_QUESTIONS번 묻고 나면 끝난다. 규칙은 GameEngine, 여기서는 그리기와 입력만 다룬다.
 */
public final class PersonalTalkView {
    private final GameEngine engine;
    private final Runnable onClose;

    private final StackPane root = new StackPane();
    private final StackPane face = new StackPane();
    private final Label name = Px.at(Ui.label("", 28, UiAssets.TITLE, true), 510, 142);
    private final Label progress = Px.at(Ui.label("", 16, UiAssets.SUB, false), 480, 96);
    private final Label asked = Px.at(Ui.label("", 16, UiAssets.SUB, false), 510, 186);
    private final Label answer = Px.at(Ui.label("", 19, UiAssets.BODY, false), 510, 214);
    private final VBox options = new VBox(8);
    private final ScrollPane scroll = new ScrollPane();

    private javafx.scene.image.ImageView background;
    private javafx.animation.ParallelTransition opening;
    private javafx.animation.FadeTransition closing;
    private boolean closingNow;

    private Suspect suspect;

    public PersonalTalkView(GameEngine engine, Runnable onClose) {
        this.engine = engine;
        this.onClose = onClose;

        name.setId("personal-name");
        progress.setId("personal-progress");
        asked.setId("personal-question");
        asked.setWrapText(true);
        answer.setId("personal-answer");
        answer.setWrapText(true);
        answer.setMaxWidth(640);
        options.setId("personal-options");

        // 질문이 늘어나면 길어지므로 스크롤로 본다. (480,330)부터 ui_q_row_wide 672x36, 44px 간격.
        scroll.setContent(options);
        scroll.setId("personal-scroll");
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setPrefSize(696, 360);
        scroll.setMinSize(696, 360);
        scroll.setMaxSize(696, 360);
        scroll.setPrefViewportHeight(360);
        scroll.setMinViewportHeight(360);
        scroll.setStyle("-fx-background: transparent; -fx-background-color: transparent;");
        Px.at(scroll, 480, 330);

        asked.setMaxWidth(640);
        answer.setPrefWidth(640);
        Px.at(face, 96, 190);
        face.setPrefSize(336, 336);
        face.setMaxSize(336, 336);

        progress.setEffect(new javafx.scene.effect.DropShadow(4, Color.rgb(0, 0, 0, 0.8)));
        Pane layer = Px.layer();
        layer.getChildren().addAll(face, progress,
                Px.at(Px.pic("ui_panel_speech", 680, 188, Ui.PANEL), 480, 120), name, asked, answer, scroll);

        root.setId("personal-talk");
        background = loadBackground();
        if (background != null) {
            // 그림을 불투명하게 깐다(검정 덮개 대신).
            root.getChildren().add(background);
            root.setStyle("-fx-background-color: transparent;");
        } else {
            root.setStyle("-fx-background-color: rgba(0, 0, 0, 0.8);");
        }
        root.getChildren().add(layer);
        root.setAlignment(Pos.TOP_LEFT);
        Px.blurBehind(root, 8);
        root.setVisible(false);
        // 대화 중에는 뒤 화면이 클릭되지 않게 한다.
        root.setOnMouseClicked(e -> e.consume());
    }

    public Parent root() {
        return root;
    }

    public boolean isOpen() {
        return root.isVisible() && !closingNow;
    }

    private javafx.scene.image.ImageView loadBackground() {
        java.net.URL url = getClass().getResource(SceneLayout.SCENE_ROOT + "interrogation/bg_personal.png");
        if (url == null) {
            System.out.println("[장면] 이미지 없음: " + SceneLayout.SCENE_ROOT + "interrogation/bg_personal.png");
            return null;
        }
        javafx.scene.image.ImageView v = new javafx.scene.image.ImageView(new javafx.scene.image.Image(url.toExternalForm()));
        v.setFitWidth(1280);
        v.setFitHeight(720);
        v.setSmooth(true);
        v.setMouseTransparent(true);
        StackPane.setAlignment(v, Pos.TOP_LEFT);
        return v;
    }

    /** 열릴 때: 배경이 0.3초 동안 나타나고 초상이 왼쪽 24px에서 미끄러져 들어온다. */
    private void playOpening() {
        if (closing != null) {
            closing.stop();
        }
        closingNow = false;
        root.setOpacity(1);
        root.setMouseTransparent(false);
        javafx.util.Duration d = javafx.util.Duration.seconds(0.3);
        javafx.animation.FadeTransition fade = new javafx.animation.FadeTransition(d, background != null ? background : root);
        fade.setFromValue(0);
        fade.setToValue(1);
        face.setTranslateX(-24);
        javafx.animation.TranslateTransition slide = new javafx.animation.TranslateTransition(d, face);
        slide.setToX(0);
        if (opening != null) {
            opening.stop();
        }
        opening = new javafx.animation.ParallelTransition(fade, slide);
        opening.play();
    }

    /** 개인 심문을 시작한다(별도 횟수 1 소모). 할 수 없는 상태면 아무 일도 하지 않는다. */
    public void open(Suspect s) {
        if (!engine.canTalkPersonally(s.id())) {
            return;
        }
        suspect = s;
        engine.startPersonal(s.id());
        // 얼굴을 크게(28px 도트 × 12배). 이미지 파일이 없으면 이름이 적힌 색 사각형이 나온다.
        showFace(0);
        name.setText(s.name());
        asked.setText("");
        answer.setText("무엇을 물어볼까?");
        refresh();
        scroll.setVvalue(0);
        root.setVisible(true);
        playOpening();
    }

    /** 질문 목록을 그린다: 물은 질문은 ✔, 방금 답변으로 새로 생긴 질문은 "새 질문", 다 물었으면 마치기 버튼. */
    private void refresh() {
        int done = engine.personalRecord(suspect.id()).size();
        progress.setText("개인 심문 " + done + " / " + Constants.PERSONAL_QUESTIONS);

        options.getChildren().clear();
        List<GameEngine.PersonalEntry> entries = engine.personalEntries(suspect.id());
        for (int line = 0; line < entries.size(); line++) {
            GameEngine.PersonalEntry e = entries.get(line);
            String prefix = e.asked() ? "✔ " : e.newlyAdded() ? "[새 질문] " : "";
            ImageButton b = new ImageButton(prefix + e.branch().question(), "ui_q_row_wide");
            b.setId("personal-q-" + line);
            b.setDisable(e.optionIndex() < 0);
            String skin = e.asked() ? "_done" : e.newlyAdded() ? "_new" : null;
            b.setRowLook(skin, e.asked() ? "#6e6280" : e.newlyAdded() ? UiAssets.NEW_QUESTION : UiAssets.BODY);
            int optionIndex = e.optionIndex();
            b.setOnAction(ev -> ask(optionIndex));
            options.getChildren().add(b);
        }
        if (done >= Constants.PERSONAL_QUESTIONS) {
            ImageButton end = new ImageButton("심문을 마친다", "ui_btn_m", this::finish);
            end.setId("personal-end");
            options.getChildren().add(end);
        }
    }

    private void ask(int index) {
        PersonalTalk.Branch picked = engine.askPersonal(suspect.id(), index);
        asked.setText("형사: " + picked.question());
        answer.setText("\"" + picked.answer() + "\"");
        showFace(engine.personalRecord(suspect.id()).size());
        refresh();
        // 새 질문은 목록 끝에 붙으므로, 길이가 다시 계산된 뒤 맨 아래로 내려 새 질문이 보이게 한다.
        Platform.runLater(() -> {
            scroll.layout();
            scroll.setVvalue(1.0);
        });
    }

    /** 처음엔 기본 초상, 질문을 할수록 표정이 바뀐다(긴장 → 방어 → 슬픔). */
    private void showFace(int asked) {
        String[] moods = {"nervous", "defensive", "sad"};
        if (asked <= 0) {
            setFace(PixelImage.node(suspect.portrait(), suspect.name(), 320, 320, Color.web("#4a3d63")));
        } else {
            String mood = moods[Math.min(asked, moods.length) - 1];
            setFace(Faces.node(suspect.id(), mood, suspect.name() + " " + mood, 320));
        }
    }

    /** 얼굴(320x320)을 ui_frame_portrait_xl(336x336) 안쪽 8px 여백에 넣는다. */
    private void setFace(Node picture) {
        face.getChildren().setAll(Px.pic("ui_frame_portrait_xl", 336, 336, "#3b2f52"), picture);
    }

    /** 닫을 때는 0.2초 동안 사라진다. 사라지는 동안에도 뒤 화면은 이미 눌러진다(클릭을 막지 않는다). */
    private void finish() {
        closingNow = true;
        root.setMouseTransparent(true);
        closing = new javafx.animation.FadeTransition(javafx.util.Duration.seconds(0.2), root);
        closing.setToValue(0);
        closing.setOnFinished(e -> {
            root.setVisible(false);
            root.setOpacity(1);
            closingNow = false;
        });
        closing.play();
        onClose.run();
    }
}
