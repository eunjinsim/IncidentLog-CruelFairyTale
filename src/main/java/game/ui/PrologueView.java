package game.ui;

import game.util.PixelImage;
import java.util.List;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

/** 프롤로그: dialogue.json의 컷을 한 장씩 넘긴다(컷 이미지는 prolog/prologN.png, 없으면 색 사각형). */
public final class PrologueView {
    private final List<String> cuts;
    private final Runnable onDone;
    private final StackPane root = new StackPane();
    private final StackPane picture = new StackPane();
    private final Label text = Ui.label("", 26, Ui.TEXT, false);
    private final Button next = Ui.button("다음", this::advance);
    private int index;
    private boolean playing;

    public PrologueView(List<String> cuts, Runnable onDone) {
        this.cuts = cuts;
        this.onDone = onDone;
        text.setId("prologue-text");
        text.setWrapText(true);
        text.setMaxWidth(900);
        next.setId("prologue-next");

        VBox box = new VBox(24, picture, text, next);
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(20));
        root.getChildren().add(box);
        root.setStyle("-fx-background-color: " + Ui.BG + ";");
        show();
    }

    public Parent root() {
        return root;
    }

    private void advance() {
        if (index >= cuts.size() - 1) {
            if (!playing) {
                playing = true;
                next.setDisable(true); // 연출 중에는 다시 눌리지 않게
                CrimeSceneIntro.play(root, onDone);
            }
            return;
        }
        index++;
        show();
    }

    private void show() {
        picture.getChildren().setAll(PixelImage.node("prolog/prolog" + (index + 1) + ".png",
                "프롤로그 컷 " + (index + 1), 640, 360, Color.web("#3a2e52")));
        text.setText(cuts.get(index));
        next.setText(index >= cuts.size() - 1 ? "사건 조사" : "다음");
    }
}
