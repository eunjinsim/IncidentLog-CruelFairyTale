package cruelfairytale.view;

import javafx.scene.control.Button;
import javafx.scene.control.Label;

/** 여러 화면이 공유하는 작은 UI 헬퍼. */
final class Ui {
    private Ui() {}

    static Button button(String text, Runnable action) {
        Button b = new Button(text);
        b.setOnAction(e -> action.run());
        return b;
    }

    static Label label(String text, String styleClass) {
        Label l = new Label(text);
        l.getStyleClass().add(styleClass);
        l.setWrapText(true);
        return l;
    }
}
