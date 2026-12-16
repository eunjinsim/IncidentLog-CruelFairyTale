package game.ui;

import game.util.FontLoader;
import game.util.PixelImage;
import game.util.Sound;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.event.EventHandler;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

/**
 * 프롤로그 끝 → 현장 조사 사이의 사건 현장 연출(약 4.3초).
 * 검정 바탕 → 사건 현장 그림 → 붉은 덮개 → 흰 섬광 → 글자 → (끝에) 검정. 끝나면 onDone을 한 번만 부른다.
 * 클릭, Space, Enter로 건너뛸 수 있다(0.3초 검정으로 덮은 뒤 onDone).
 */
public final class CrimeSceneIntro {
    static final String IMAGE = "prolog/crime_scene.png";
    static final String LINE = "무도회 날 밤, 계모가 쓰러진 채 발견되었다.";
    static final double TOTAL = 4.3;

    private final StackPane host;
    private final Runnable onDone;
    private final StackPane layer = new StackPane();
    private final Rectangle black = new Rectangle(1280, 720, Color.BLACK);
    private final Rectangle fade = new Rectangle(1280, 720, Color.BLACK);
    private final Rectangle red = new Rectangle(1280, 720, Color.web("#7A0A16"));
    private final Rectangle flash = new Rectangle(1280, 720, Color.web("#FFF6E8"));
    private final ImageView picture;
    private final Label caption = new Label(LINE);
    private final Timeline timeline = new Timeline();
    private Scene scene;
    private EventHandler<KeyEvent> keyFilter;
    private boolean finished;

    private CrimeSceneIntro(StackPane host, Runnable onDone) {
        this.host = host;
        this.onDone = onDone;

        Image img = PixelImage.load(IMAGE);
        picture = img == null ? null : new ImageView(img);
        if (picture != null) {
            picture.setFitWidth(1280);
            picture.setFitHeight(720);
            picture.setSmooth(true);
            picture.setOpacity(0);
        }
        red.setOpacity(0);
        flash.setOpacity(0);
        fade.setOpacity(0);
        caption.setOpacity(0);
        caption.setId("crime-caption");
        caption.setPrefWidth(1000);
        caption.setMaxWidth(1000);
        caption.setAlignment(Pos.CENTER);
        caption.setWrapText(true);
        String family = FontLoader.bold();
        caption.setStyle("-fx-font-size: 30px; -fx-text-fill: #F4EAD4;"
                + (family == null || family.isEmpty() ? " -fx-font-weight: bold;" : " -fx-font-family: '" + family + "';"));
        caption.setEffect(new DropShadow(8, Color.rgb(0, 0, 0, 0.9)));
        caption.setTranslateY(610 - 360 + 15); // 화면 가운데 기준으로 y=610 근처
        caption.setMouseTransparent(true);

        layer.setId("crime-intro");
        layer.setMinSize(1280, 720);
        layer.setPrefSize(1280, 720);
        layer.setMaxSize(1280, 720);
        layer.setAlignment(Pos.CENTER);
        layer.getChildren().add(black);
        if (picture != null) {
            layer.getChildren().add(picture);
        }
        layer.getChildren().addAll(red, flash, caption, fade);
        layer.setOnMouseClicked(e -> skip());
    }

    /** 연출을 host 위에 겹쳐 재생한다. 끝나면(또는 건너뛰면) onDone을 한 번 부른다. */
    public static CrimeSceneIntro play(StackPane host, Runnable onDone) {
        CrimeSceneIntro intro = new CrimeSceneIntro(host, onDone);
        intro.start();
        return intro;
    }

    private void start() {
        host.getChildren().add(layer);
        scene = host.getScene();
        if (scene != null) {
            keyFilter = e -> {
                if (e.getCode() == KeyCode.SPACE || e.getCode() == KeyCode.ENTER) {
                    skip();
                    e.consume(); // 눌려 있던 "사건 조사" 버튼이 또 눌리지 않게
                }
            };
            scene.addEventFilter(KeyEvent.KEY_PRESSED, keyFilter);
        }
        Sound.play("sting");

        // 번쩍(0~0.08) → 붉은 화면(0.08~0.2) → 유지(~0.6, 좌우로 흔들림) → 현장 그림이 드러남
        add(flash, 0.0, 0, 0.08, 0.9, Interpolator.LINEAR);
        add(flash, 0.08, 0.9, 0.20, 0, Interpolator.LINEAR);
        add(red, 0.08, 0, 0.20, 1, Interpolator.LINEAR);
        add(red, 0.60, 1, 1.40, 0.25, Interpolator.LINEAR);
        add(red, 1.40, 0.25, 4.00, 0.12, Interpolator.LINEAR);
        if (picture != null) {
            add(picture, 0.60, 0, 1.40, 1, Interpolator.LINEAR);
            picture.setScaleX(1.10);
            picture.setScaleY(1.10);
            timeline.getKeyFrames().addAll(
                    new KeyFrame(Duration.seconds(0.60), new KeyValue(picture.scaleXProperty(), 1.10),
                            new KeyValue(picture.scaleYProperty(), 1.10)),
                    new KeyFrame(Duration.seconds(4.00), new KeyValue(picture.scaleXProperty(), 1.0, Interpolator.EASE_OUT),
                            new KeyValue(picture.scaleYProperty(), 1.0, Interpolator.EASE_OUT)));
        }
        add(caption, 1.20, 0, 1.80, 1, Interpolator.LINEAR);
        add(fade, 3.60, 0, 4.30, 1, Interpolator.LINEAR);

        double[][] shake = {{0.20, 0}, {0.275, 8}, {0.35, -8}, {0.425, 4}, {0.50, 0}};
        for (double[] k : shake) {
            timeline.getKeyFrames().add(new KeyFrame(Duration.seconds(k[0]), new KeyValue(layer.translateXProperty(), k[1])));
        }
        timeline.getKeyFrames().add(new KeyFrame(Duration.seconds(TOTAL), e -> finish()));
        timeline.play();
    }

    private void add(javafx.scene.Node node, double t0, double v0, double t1, double v1, Interpolator in) {
        timeline.getKeyFrames().addAll(
                new KeyFrame(Duration.seconds(t0), new KeyValue(node.opacityProperty(), v0)),
                new KeyFrame(Duration.seconds(t1), new KeyValue(node.opacityProperty(), v1, in)));
    }

    /** 남은 애니메이션을 멈추고 0.3초 동안 검정으로 덮은 뒤 끝낸다. */
    void skip() {
        if (finished) {
            return;
        }
        timeline.stop();
        layer.setTranslateX(0);
        Timeline cover = new Timeline(new KeyFrame(Duration.seconds(0.3), new KeyValue(fade.opacityProperty(), 1)));
        cover.setOnFinished(e -> finish());
        cover.play();
        layer.setOnMouseClicked(null);
    }

    private void finish() {
        if (finished) {
            return;
        }
        finished = true;
        timeline.stop();
        host.getChildren().remove(layer);
        if (scene != null && keyFilter != null) {
            scene.removeEventFilter(KeyEvent.KEY_PRESSED, keyFilter);
        }
        onDone.run();
    }

    boolean isFinished() {
        return finished;
    }
}
