package game.ui;

import game.model.Ending;
import game.util.PixelImage;
import javafx.scene.Parent;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;

/** "다음 날 신문" 전체 화면. 신문 이미지만 보여 주고, 아무 곳이나 클릭하면 넘어간다. */
public final class NewspaperView {
    private final StackPane root = new StackPane();

    public NewspaperView(Ending ending, Runnable onNext) {
        root.getChildren().add(PixelImage.node(ending.newsImage(), "신문 이미지 (" + ending.newsImage() + ")",
                1280, 720, Color.web("#d8cfb8")));
        root.setStyle("-fx-background-color: #000000; -fx-cursor: hand;");
        root.setId("newspaper");
        root.setOnMouseClicked(e -> onNext.run());
    }

    public Parent root() {
        return root;
    }
}
