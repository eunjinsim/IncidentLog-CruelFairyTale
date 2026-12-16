package game.ui;

import game.model.Ending;
import game.util.PixelImage;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.layout.VBox;

/** 결과 화면: 해피/배드 엔딩 표시와 "다시 하기" / "종료". */
public final class ResultView {
    private final StackPane root = new StackPane();

    public ResultView(Ending ending, Runnable onRestart, Runnable onQuit) {
        Label title = Ui.label(ending.correct() ? "해피 엔딩" : "배드 엔딩", 48, ending.correct() ? Ui.ACCENT : Ui.DANGER, true);
        title.setId("result-title");
        Label sub = Ui.label(ending.correct() ? "사건은 해결됐다. 진범을 지목했다." : "범인을 잘못 지목했다.",
                22, Ui.TEXT, false);
        sub.setId("result-sub");

        Button restart = Ui.button("다시 하기", onRestart);
        restart.setId("result-restart");
        Button quit = Ui.button("종료", onQuit);
        quit.setId("result-quit");
        HBox buttons = new HBox(16, restart, quit);
        buttons.setAlignment(Pos.CENTER);

        VBox box = new VBox(24, title, sub, buttons);
        box.setAlignment(Pos.CENTER);
        if (ending.correct()) {
            root.getChildren().add(PixelImage.node("ending/ending_happy.png", "해피 엔딩 이미지", 1280, 720, Color.web(Ui.BG)));
            title.setStyle(title.getStyle() + " -fx-effect: dropshadow(gaussian, black, 12, 0.6, 0, 0);");
            sub.setStyle(sub.getStyle() + " -fx-effect: dropshadow(gaussian, black, 12, 0.6, 0, 0);");
        }
        root.getChildren().add(box);
        root.setStyle("-fx-background-color: " + Ui.BG + ";");
    }

    public Parent root() {
        return root;
    }
}
