package game.ui;

import game.model.Ending;
import game.util.PixelImage;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

/** 오답일 때 이어지는 "형사의 결말" 전체 화면. 아무 곳이나 클릭하면 넘어간다. */
public final class FateView {
    private final StackPane root = new StackPane();

    public FateView(Ending ending, Runnable onNext) {
        root.getChildren().add(PixelImage.node(ending.fateImage(), "형사의 결말 이미지 (" + ending.fateImage() + ")",
                1280, 720, Color.web("#2a1d2e")));

        // 그림을 가리지 않게: 화면 맨 아래에 작은 글씨로, 위쪽이 투명하게 번지는 어두운 띠만 깐다.
        Label title = Ui.label("형사의 결말", 16, Ui.DANGER, true);
        Label fate = Ui.label(ending.fate(), 20, Ui.TEXT, false);
        fate.setId("fate-text");
        fate.setWrapText(true);
        Label hint = Ui.label("▶ 클릭하여 계속", 12, "#b8aacb", false);
        hint.setId("fate-next");
        String shadow = " -fx-effect: dropshadow(gaussian, black, 6, 0.8, 0, 0);";
        title.setStyle(title.getStyle() + shadow);
        fate.setStyle(fate.getStyle() + shadow);

        VBox box = new VBox(6, title, fate, hint);
        box.setPadding(new Insets(50, 60, 18, 60));
        box.setMaxWidth(Double.MAX_VALUE);
        box.setMaxHeight(Region.USE_PREF_SIZE);
        box.setAlignment(Pos.CENTER_LEFT);
        box.setStyle("-fx-background-color: linear-gradient(to bottom, rgba(10,6,14,0), rgba(10,6,14,0.7));");
        StackPane.setAlignment(box, Pos.BOTTOM_CENTER);
        root.getChildren().add(box);
        root.setStyle("-fx-background-color: #140e1a; -fx-cursor: hand;");
        root.setOnMouseClicked(e -> onNext.run());
    }

    public Parent root() {
        return root;
    }
}
