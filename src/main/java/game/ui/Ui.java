package game.ui;

import game.util.FontLoader;
import javafx.scene.control.Button;
import javafx.scene.control.Label;

/** 화면들이 같이 쓰는 작은 헬퍼. 색은 한곳에서 맞춘다. */
final class Ui {
    static final String BG = "#1b1626";
    static final String PANEL = "#2a2238";
    static final String TEXT = "#ece6f5";
    static final String ACCENT = "#f2c94c";
    static final String DANGER = "#eb5757";

    private Ui() {}

    /**
     * 도트 글꼴은 11의 배수에 가까운 크기에서 선명하다. 요청한 크기를 큰 제목 33 / 제목·본문 22 / 보조·버튼 16 / 아주 작은 글 11로 맞춘다.
     * 굵게는 가짜 굵기 대신 갈무리 Bold 글꼴을 쓴다.
     */
    static int fontSize(int size) {
        return size >= 32 ? 33 : size >= 18 ? 22 : size >= 14 ? 16 : 11;
    }

    static Label label(String text, int size, String color, boolean bold) {
        Label l = new Label(text);
        String boldFamily = FontLoader.bold();
        l.setStyle("-fx-font-size: " + fontSize(size) + "px; -fx-text-fill: " + color + ";"
                + (bold ? (boldFamily.isEmpty() ? " -fx-font-weight: bold;" : " -fx-font-family: '" + boldFamily + "';") : ""));
        return l;
    }

    static Button button(String text, Runnable action) {
        Button b = new Button(text);
        b.setStyle(buttonStyle(false));
        b.setOnAction(e -> action.run());
        return b;
    }

    static String buttonStyle(boolean selected) {
        return "-fx-font-size: 16px; -fx-padding: 8 22 8 22; -fx-background-radius: 6; -fx-cursor: hand;"
                + (selected
                        ? " -fx-background-color: " + ACCENT + "; -fx-text-fill: " + BG + ";"
                        : " -fx-background-color: #3b2f52; -fx-text-fill: " + TEXT + ";");
    }
}
