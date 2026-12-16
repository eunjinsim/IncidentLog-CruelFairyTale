package game.ui;

import game.core.FieldTimer;
import javafx.animation.Animation;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

/**
 * 현장 남은 시간 바(ui_timer_frame 700x56). 틀 안 (52,20)에 640x16 채움을 남은 비율만큼만 보이게 자른다.
 * 50% 이상 기본 / 20~50% 주의 / 20% 미만 위험(0.5초마다 깜빡임). 끝에는 반짝임(glint)이 붙어 같이 움직인다.
 */
public final class TimerBar extends Pane {
    static final double WIDTH = 700;
    static final double HEIGHT = 56;
    static final double FILL_X = 52;
    static final double FILL_Y = 20;
    static final double FILL_W = 640;
    static final double FILL_H = 16;
    static final double WARN_RATIO = 0.5;
    static final double DANGER_RATIO = 0.2;

    private final boolean hasFill = UiAssets.has("ui_timer_fill");
    // 세 이미지는 처음에 한 번만 읽어 두고 바꿔 끼운다.
    private final javafx.scene.image.Image gold = UiAssets.image("ui_timer_fill");
    private final javafx.scene.image.Image warn = UiAssets.image("ui_timer_fill_warn");
    private final javafx.scene.image.Image danger = UiAssets.image("ui_timer_fill_danger");
    private final ImageView fillImage = new ImageView();
    private final Region fillRect = new Region();
    private final Rectangle clip = new Rectangle(0, 0, FILL_W, FILL_H);
    private final Node glint;
    private final Label clock = Ui.label("", 16, UiAssets.BODY, true);
    private final javafx.beans.property.SimpleDoubleProperty fillOpacity = new javafx.beans.property.SimpleDoubleProperty(1.0) {
        @Override
        protected void invalidated() {
            Node fill = hasFill ? fillImage : fillRect;
            fill.setOpacity(get());
            if (glint != null) {
                glint.setOpacity(get());
            }
        }
    };
    private final Timeline blink = new Timeline(
            new KeyFrame(Duration.ZERO, new KeyValue(fillOpacity, 1.0)),
            new KeyFrame(Duration.seconds(0.5), new KeyValue(fillOpacity, 0.6, Interpolator.DISCRETE)));
    private String state = "";   // 처음에는 "" (금색). 첫 update에서 상태가 같아도 이미지는 이미 금색이다.

    public TimerBar() {
        setPrefSize(WIDTH, HEIGHT);
        setMinSize(WIDTH, HEIGHT);
        setMaxSize(WIDTH, HEIGHT);

        Node frame = Px.pic("ui_timer_frame", WIDTH, HEIGHT, "#3b2f52");
        getChildren().add(frame);

        Node fill;
        if (hasFill) {
            fillImage.setSmooth(false);
            fillImage.setImage(gold);   // 처음부터 금색 채움이 보이게
            fill = fillImage;
        } else {
            fillRect.setPrefSize(FILL_W, FILL_H);
            fillRect.setMinSize(FILL_W, FILL_H);
            fillRect.setMaxSize(FILL_W, FILL_H);
            fill = fillRect;
        }
        Px.at(fill, FILL_X, FILL_Y);
        fill.setClip(clip);
        fill.setMouseTransparent(true);
        glint = UiAssets.has("ui_timer_glint") ? Px.pic("ui_timer_glint", 48, 16) : new Region();
        glint.setLayoutY(FILL_Y);

        clock.setPrefWidth(WIDTH);
        clock.setMinWidth(WIDTH);
        clock.setAlignment(Pos.CENTER);
        clock.setLayoutY(FILL_Y + FILL_H / 2 - 11);
        clock.setMouseTransparent(true);
        getChildren().addAll(fill, glint, clock);

        blink.setAutoReverse(true);
        blink.setCycleCount(Animation.INDEFINITE);
    }

    public void update(FieldTimer timer) {
        double ratio = Math.max(0, Math.min(1, timer.progress()));
        double w = FILL_W * ratio;
        clip.setWidth(w);
        glint.setLayoutX(FILL_X + w - 48);
        glint.setVisible(w > 0);

        String next = ratio >= WARN_RATIO ? "" : ratio >= DANGER_RATIO ? "_warn" : "_danger";
        if (!next.equals(state)) {
            state = next;
            if (hasFill) {
                javafx.scene.image.Image pick = next.isEmpty() ? gold : next.equals("_warn") ? warn : danger;
                fillImage.setImage(pick != null ? pick : gold);
            } else {
                String color = next.isEmpty() ? "#6fcf97" : next.equals("_warn") ? "#f2c94c" : Ui.DANGER;
                fillRect.setStyle("-fx-background-color: " + color + ";");
            }
            if (next.equals("_danger")) {
                blink.playFromStart();
            } else {
                blink.stop();
                fillOpacity.set(1.0);
            }
        }
        clock.setText(FieldTimer.clock(timer.remaining()));
    }

    /** 현재 상태: "" 기본 / "_warn" / "_danger" (테스트와 확인용) */
    String state() {
        return state;
    }

    boolean isBlinking() {
        return blink.getStatus() == Animation.Status.RUNNING;
    }

    double fillWidth() {
        return clip.getWidth();
    }

    javafx.scene.image.Image fillImage() {
        return fillImage.getImage();
    }

    boolean glintVisible() {
        return glint.isVisible();
    }

    String clockText() {
        return clock.getText();
    }

    public void stop() {
        blink.stop();
    }
}
