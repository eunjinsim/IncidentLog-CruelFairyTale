package game.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/**
 * 화면 전체를 덮는 대사창(형사 독백, 쥐 대사 등). 떠 있는 동안 뒤의 화면은 클릭되지 않는다.
 * 아무 곳이나 클릭하면 닫히고, 닫힐 때 넘겨받은 동작을 실행한다.
 */
public final class DialogueBox extends StackPane {
    private final Label speaker = Ui.label("", 18, Ui.ACCENT, true);
    private final Label text = Ui.label("", 22, Ui.TEXT, false);
    private Runnable onClose;

    public DialogueBox() {
        setId("dialogue");
        setStyle("-fx-background-color: rgba(0, 0, 0, 0.45); -fx-cursor: hand;");

        text.setWrapText(true);
        Label hint = Ui.label("▶ 클릭하여 계속", 13, "#9a8cb4", false);
        VBox box = new VBox(8, speaker, text, hint);
        box.setPadding(new Insets(18, 26, 16, 26));
        box.setMaxHeight(USE_PREF_SIZE);
        box.setStyle("-fx-background-color: " + Ui.PANEL + "; -fx-background-radius: 10;"
                + " -fx-border-color: " + Ui.ACCENT + "; -fx-border-radius: 10; -fx-border-width: 2;");
        getChildren().add(box);
        StackPane.setAlignment(box, Pos.BOTTOM_CENTER);
        StackPane.setMargin(box, new Insets(0, 60, 40, 60));

        setVisible(false);
        setOnMouseClicked(e -> close());
    }

    public void show(String who, String line, Runnable onClose) {
        this.speaker.setText(who);
        this.text.setText(line);
        this.onClose = onClose;
        setVisible(true);
    }

    public boolean isShowing() {
        return isVisible();
    }

    public void close() {
        if (!isVisible()) {
            return;
        }
        setVisible(false);
        Runnable r = onClose;
        onClose = null;
        if (r != null) {
            r.run();
        }
    }
}
