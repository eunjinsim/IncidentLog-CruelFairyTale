package game.ui;

import game.core.GameEngine;
import game.data.GameData;
import game.model.DialogueLine;
import game.model.Suspect;
import game.util.PixelImage;
import java.util.Optional;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;

/**
 * 개별 면담: 첫 심문에 들어갈 때 한 번, 용의자 4명이 차례로 자기 알리바이를 말한다.
 * 질문 횟수를 쓰지 않고, 말한 내용은 수첩의 "알리바이 주장"에 기록된다(거짓일 수 있다).
 */
public final class InterviewView {
    private final GameEngine engine;
    private final GameData data;
    private final Runnable onDone;

    private final StackPane root = new StackPane();
    private final Label header = Px.centered("개별 면담", 22, UiAssets.SUB, true, 640, 40);
    private final Label progress = Px.centered("", 18, UiAssets.SUB, false, 640, 76);
    private final Label name = Px.at(Ui.label("", 28, UiAssets.TITLE, true), 180, 430);
    private final Label line = Px.at(Ui.label("", 22, UiAssets.BODY, false), 180, 476);
    private final Label note = Px.at(Ui.label("", 15, UiAssets.TITLE, false), 180, 560);
    private final ImageButton next = new ImageButton("다음", "ui_btn_s", this::advance);
    private final Pane portraitHolder = new Pane();

    public InterviewView(GameEngine engine, Runnable onDone) {
        this.engine = engine;
        this.data = engine.data();
        this.onDone = onDone;

        name.setId("interview-name");
        line.setId("interview-line");
        line.setWrapText(true);
        line.setPrefWidth(920);
        line.setMaxWidth(920);
        note.setId("interview-note");
        next.setId("interview-next");
        Px.at(next, 580, 610);
        Px.at(portraitHolder, 520, 150);

        Pane screen = Px.screen();
        screen.getChildren().addAll(header, progress, portraitHolder,
                Px.at(Px.pic("ui_panel_dialog", 980, 180, Ui.PANEL), 150, 410), name, line, note, next);
        root.getChildren().add(screen);
        root.setAlignment(javafx.geometry.Pos.TOP_LEFT);
        root.setStyle("-fx-background-color: " + Ui.BG + ";");

        advance();
    }

    public Parent root() {
        return root;
    }

    /** 다음 용의자와 면담한다. 모두 끝났으면 onDone. */
    private void advance() {
        Optional<DialogueLine> next = engine.nextInterview();
        if (next.isEmpty()) {
            onDone.run();
            return;
        }
        DialogueLine l = next.get();
        Suspect s = data.suspect(l.suspectId());
        int done = engine.state().alibis().size();
        int total = data.dialogue().interview().size();

        progress.setText(done + " / " + total);
        portraitHolder.getChildren().setAll(
                Px.pic("ui_frame_portrait_l", 240, 240, "#3b2f52"),
                Px.at(PixelImage.node(s.portrait(), s.name(), 224, 224, javafx.scene.paint.Color.web("#4a3d63")), 8, 8));
        name.setText(s.name());
        line.setText("\"" + l.line() + "\"");
        note.setText("수첩에 기록됨 — " + l.summary());
        this.next.setText(engine.hasInterviewsLeft() ? "다음" : "심문 시작");
    }
}
