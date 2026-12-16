package game.ui;

import game.util.PixelImage;
import java.util.Random;
import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.ParallelTransition;
import javafx.animation.Timeline;
import javafx.animation.TranslateTransition;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.effect.DropShadow;
import javafx.scene.effect.GaussianBlur;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.scene.transform.Scale;
import javafx.util.Duration;

/**
 * 움직이는 타이틀 화면. 배경(카메라 줌) → 스탠드 불빛 → 빛 먼지 → 비네팅 → 로고 → "클릭하여 시작" 순으로 쌓는다.
 * 조절할 숫자는 모두 맨 위 상수에 모아 두었다.
 */
public final class TitleScreen {
    // ---------- 이미지 (src/main/resources/img/ 기준) ----------
    static final String BACKGROUND_FILE = "title/title.png";
    static final String LOGO_FILE = "title/title2.png";

    // ---------- 화면 ----------
    static final double WIDTH = 1280;
    static final double HEIGHT = 720;
    /** 카메라가 다가가는 기준점(사건파일 중심) */
    static final double PIVOT_X = 640;
    static final double PIVOT_Y = 571;

    // ---------- 배경 카메라 ----------
    static final double CAMERA_MIN = 1.0;
    static final double CAMERA_MAX = 1.2;
    static final double CAMERA_SECONDS = 25;

    // ---------- 스탠드 불빛 ----------
    static final double LAMP_X = 440;
    static final double LAMP_Y = 352;
    static final double LAMP_RADIUS = 160;
    static final Color LAMP_COLOR = Color.rgb(255, 200, 120);
    static final double LAMP_ALPHA = 0.22;
    static final double LAMP_BLUR = 70;
    static final double LAMP_FLICKER_MIN = 0.6;
    static final double LAMP_FLICKER_MAX = 1.0;
    static final double LAMP_FLICKER_SECONDS = 2.2;

    // ---------- 빛 먼지 ----------
    static final int DUST_COUNT = 30;
    static final double DUST_RADIUS_MIN = 1;
    static final double DUST_RADIUS_MAX = 2.5;
    static final Color DUST_COLOR = Color.rgb(230, 210, 255, 0.6);
    static final double DUST_BLUR = 2;
    static final double DUST_RISE_MIN = 80;
    static final double DUST_RISE_MAX = 160;
    static final double DUST_SWAY = 20;
    static final double DUST_SECONDS_MIN = 8;
    static final double DUST_SECONDS_MAX = 16;
    static final double DUST_START_DELAY_MAX = 5;

    // ---------- 비네팅 ----------
    static final double VIGNETTE_X = 640;
    static final double VIGNETTE_Y = 450;
    static final double VIGNETTE_RADIUS = 800;
    static final double VIGNETTE_CLEAR_UNTIL = 0.55;
    static final double VIGNETTE_EDGE_ALPHA = 0.75;

    // ---------- 로고 ----------
    static final double LOGO_WIDTH = 620;
    static final double LOGO_TOP = 75;
    static final Color LOGO_GLOW_COLOR = Color.rgb(205, 175, 255);
    static final double LOGO_GLOW_RADIUS = 40;
    static final double LOGO_GLOW_SPREAD = 0.25;
    static final double LOGO_APPEAR_SECONDS = 1.5;
    static final double LOGO_APPEAR_OFFSET = 15;
    static final double LOGO_BREATH_SECONDS = 2.5;
    static final double LOGO_BREATH_RADIUS_MIN = 30;
    static final double LOGO_BREATH_RADIUS_MAX = 55;
    static final double LOGO_BREATH_SPREAD_MIN = 0.15;
    static final double LOGO_BREATH_SPREAD_MAX = 0.35;
    static final double LOGO_FLOAT_SECONDS = 2.5;
    static final double LOGO_FLOAT_RANGE = 3;
    /** 이미지가 없을 때 대신 그리는 사각형의 높이 */
    static final double LOGO_PLACEHOLDER_HEIGHT = 160;

    // ---------- "클릭하여 시작" ----------
    static final String PROMPT_TEXT = "클릭하여 시작";
    static final double PROMPT_TOP = 680;
    static final Color PROMPT_COLOR = Color.rgb(220, 205, 245);
    static final double PROMPT_SIZE = 20;
    static final double PROMPT_BLINK_SECONDS = 1.2;
    static final double PROMPT_ALPHA_MIN = 0.3;
    static final double PROMPT_ALPHA_MAX = 1.0;

    // ---------- 클릭해서 떠날 때 ----------
    static final double LEAVE_SECONDS = 0.8;
    static final double LEAVE_ZOOM = 1.6;

    /** 화면 상태: 로고 등장 중 → 대기 → 떠나는 중 */
    enum Phase { APPEARING, READY, LEAVING }

    private final Runnable onStart;
    private final Random random = new Random();
    private final StackPane root = new StackPane();
    private final Scale camera = new Scale(CAMERA_MIN, CAMERA_MIN, PIVOT_X, PIVOT_Y);
    private final Rectangle blackout = new Rectangle(WIDTH, HEIGHT, Color.BLACK);
    private final Group logoBox = new Group();
    private final Label prompt = new Label(PROMPT_TEXT);
    private final DropShadow glow = new DropShadow();
    private final Circle lamp = new Circle(LAMP_X, LAMP_Y, LAMP_RADIUS,
            Color.color(LAMP_COLOR.getRed(), LAMP_COLOR.getGreen(), LAMP_COLOR.getBlue(), LAMP_ALPHA));
    private Node logoNode;
    private ParallelTransition appear;
    private Timeline cameraLoop;
    private Timeline lampFlicker;
    private Timeline breath;
    private Timeline floating;
    private Timeline blink;
    private Timeline leave;
    private final java.util.List<Animation> dustAnimations = new java.util.ArrayList<>();
    private Phase phase = Phase.APPEARING;

    /** @param onStart 화면을 떠나 프롤로그로 넘어갈 때 부르는 콜백 */
    public TitleScreen(Runnable onStart) {
        this.onStart = onStart;
        build();
        play();
    }

    public Parent root() {
        return root;
    }

    Phase phase() {
        return phase;
    }

    /** 마우스 클릭 처리. 테스트에서도 직접 부른다. */
    void handleClick() {
        switch (phase) {
            case APPEARING -> finishAppear();
            case READY -> leaveScreen();
            case LEAVING -> { }
        }
    }

    /** 이 화면의 모든 애니메이션을 멈춘다. */
    public void stop() {
        for (Animation a : new Animation[] {appear, cameraLoop, lampFlicker, breath, floating, blink, leave}) {
            if (a != null) {
                a.stop();
            }
        }
        dustAnimations.forEach(Animation::stop);
    }

    // ================= 구성 =================

    private void build() {
        Pane stage = new Pane();
        stage.setPrefSize(WIDTH, HEIGHT);
        stage.setMinSize(WIDTH, HEIGHT);
        stage.setMaxSize(WIDTH, HEIGHT);
        stage.setClip(new Rectangle(WIDTH, HEIGHT));

        // 1~3: 배경 + 스탠드 불빛 + 빛 먼지는 같이 카메라 줌을 받는다.
        Group world = new Group(buildBackground(), buildLamp(), buildDust());
        world.getTransforms().add(camera);

        // 5: 로고, 6: 문구
        logoBox.getChildren().add(buildLogo());
        logoBox.setOpacity(0);
        logoBox.setTranslateY(LOGO_APPEAR_OFFSET);

        prompt.setPrefWidth(WIDTH);
        prompt.setAlignment(Pos.CENTER);
        prompt.setTextFill(PROMPT_COLOR);
        prompt.setStyle("-fx-font-size: " + PROMPT_SIZE + "px;");
        prompt.setLayoutY(PROMPT_TOP);
        prompt.setOpacity(0);
        prompt.setMouseTransparent(true);

        blackout.setOpacity(0);
        blackout.setMouseTransparent(true);

        stage.getChildren().addAll(world, buildVignette(), logoBox, prompt, blackout);
        stage.setOnMouseClicked(e -> handleClick());

        root.getChildren().add(stage);
        root.setStyle("-fx-background-color: black;");
    }

    private Node buildBackground() {
        Image img = PixelImage.load(BACKGROUND_FILE);
        if (img == null) {
            return PixelImage.node(BACKGROUND_FILE, "타이틀 배경 (img/" + BACKGROUND_FILE + ")", WIDTH, HEIGHT,
                    Color.web(Ui.BG));
        }
        ImageView view = new ImageView(img);
        view.setPreserveRatio(false);
        view.setFitWidth(WIDTH);
        view.setFitHeight(HEIGHT);
        view.setSmooth(true);
        return view;
    }

    private Node buildLamp() {
        lamp.setOpacity(LAMP_FLICKER_MAX);
        lamp.setEffect(new GaussianBlur(LAMP_BLUR));
        lamp.setMouseTransparent(true);
        return lamp;
    }

    private Node buildDust() {
        Group dust = new Group();
        dust.setMouseTransparent(true);
        for (int i = 0; i < DUST_COUNT; i++) {
            Circle dot = new Circle(between(DUST_RADIUS_MIN, DUST_RADIUS_MAX), DUST_COLOR);
            dot.setCenterX(random.nextDouble() * WIDTH);
            dot.setCenterY(random.nextDouble() * HEIGHT);
            dot.setEffect(new GaussianBlur(DUST_BLUR));
            dust.getChildren().add(dot);

            double seconds = between(DUST_SECONDS_MIN, DUST_SECONDS_MAX);
            Timeline drift = new Timeline(
                    new KeyFrame(Duration.ZERO,
                            new KeyValue(dot.translateYProperty(), 0.0),
                            new KeyValue(dot.translateXProperty(), 0.0)),
                    new KeyFrame(Duration.seconds(seconds),
                            new KeyValue(dot.translateYProperty(), -between(DUST_RISE_MIN, DUST_RISE_MAX), Interpolator.EASE_BOTH),
                            new KeyValue(dot.translateXProperty(), between(-DUST_SWAY, DUST_SWAY), Interpolator.EASE_BOTH)));
            drift.setAutoReverse(true);
            drift.setCycleCount(Animation.INDEFINITE);
            drift.setDelay(Duration.seconds(random.nextDouble() * DUST_START_DELAY_MAX));
            dustAnimations.add(drift);
        }
        return dust;
    }

    private Node buildVignette() {
        Rectangle v = new Rectangle(WIDTH, HEIGHT);
        v.setFill(new RadialGradient(0, 0, VIGNETTE_X, VIGNETTE_Y, VIGNETTE_RADIUS, false, CycleMethod.NO_CYCLE,
                new Stop(0, Color.TRANSPARENT),
                new Stop(VIGNETTE_CLEAR_UNTIL, Color.TRANSPARENT),
                new Stop(1, Color.color(0, 0, 0, VIGNETTE_EDGE_ALPHA))));
        v.setMouseTransparent(true);
        return v;
    }

    private Node buildLogo() {
        glow.setColor(LOGO_GLOW_COLOR);
        glow.setRadius(LOGO_GLOW_RADIUS);
        glow.setSpread(LOGO_GLOW_SPREAD);

        Image img = PixelImage.load(LOGO_FILE);
        double width = LOGO_WIDTH;
        if (img != null) {
            ImageView view = new ImageView(img);
            view.setPreserveRatio(true);
            view.setFitWidth(LOGO_WIDTH);
            view.setSmooth(true);
            logoNode = view;
        } else {
            logoNode = PixelImage.node(LOGO_FILE, "제목 로고 (img/" + LOGO_FILE + ")", width, LOGO_PLACEHOLDER_HEIGHT,
                    Color.web("#4a3d63"));
        }
        logoNode.setEffect(glow);
        logoNode.setLayoutX((WIDTH - LOGO_WIDTH) / 2);
        logoNode.setLayoutY(LOGO_TOP);
        logoNode.setMouseTransparent(true);
        return logoNode;
    }

    // ================= 애니메이션 =================

    private void play() {
        cameraLoop = new Timeline(
                new KeyFrame(Duration.ZERO,
                        new KeyValue(camera.xProperty(), CAMERA_MIN), new KeyValue(camera.yProperty(), CAMERA_MIN)),
                new KeyFrame(Duration.seconds(CAMERA_SECONDS),
                        new KeyValue(camera.xProperty(), CAMERA_MAX, Interpolator.EASE_BOTH),
                        new KeyValue(camera.yProperty(), CAMERA_MAX, Interpolator.EASE_BOTH)));
        loop(cameraLoop);

        lampFlicker = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(lamp.opacityProperty(), LAMP_FLICKER_MIN)),
                new KeyFrame(Duration.seconds(LAMP_FLICKER_SECONDS / 2),
                        new KeyValue(lamp.opacityProperty(), LAMP_FLICKER_MAX, Interpolator.EASE_BOTH)));
        loop(lampFlicker);

        dustAnimations.forEach(Animation::play);

        FadeTransition fade = new FadeTransition(Duration.seconds(LOGO_APPEAR_SECONDS), logoBox);
        fade.setFromValue(0);
        fade.setToValue(1);
        TranslateTransition rise = new TranslateTransition(Duration.seconds(LOGO_APPEAR_SECONDS), logoBox);
        rise.setFromY(LOGO_APPEAR_OFFSET);
        rise.setToY(0);
        appear = new ParallelTransition(fade, rise);
        appear.setOnFinished(e -> finishAppear());
        appear.play();
    }

    /** 로고 등장을 끝난 상태로 만들고, 반복 효과와 문구를 시작한다. 여러 번 불려도 한 번만 동작한다. */
    private void finishAppear() {
        if (phase != Phase.APPEARING) {
            return;
        }
        phase = Phase.READY;
        appear.stop();
        logoBox.setOpacity(1);
        logoBox.setTranslateY(0);

        breath = new Timeline(
                new KeyFrame(Duration.ZERO,
                        new KeyValue(glow.radiusProperty(), LOGO_BREATH_RADIUS_MIN),
                        new KeyValue(glow.spreadProperty(), LOGO_BREATH_SPREAD_MIN)),
                new KeyFrame(Duration.seconds(LOGO_BREATH_SECONDS / 2),
                        new KeyValue(glow.radiusProperty(), LOGO_BREATH_RADIUS_MAX, Interpolator.EASE_BOTH),
                        new KeyValue(glow.spreadProperty(), LOGO_BREATH_SPREAD_MAX, Interpolator.EASE_BOTH)));
        loop(breath);

        floating = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(logoNode.translateYProperty(), -LOGO_FLOAT_RANGE)),
                new KeyFrame(Duration.seconds(LOGO_FLOAT_SECONDS / 2),
                        new KeyValue(logoNode.translateYProperty(), LOGO_FLOAT_RANGE, Interpolator.EASE_BOTH)));
        loop(floating);

        prompt.setOpacity(PROMPT_ALPHA_MIN);
        blink = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(prompt.opacityProperty(), PROMPT_ALPHA_MIN)),
                new KeyFrame(Duration.seconds(PROMPT_BLINK_SECONDS / 2),
                        new KeyValue(prompt.opacityProperty(), PROMPT_ALPHA_MAX, Interpolator.EASE_BOTH)));
        loop(blink);
    }

    /** 사건파일 쪽으로 빠르게 확대하면서 검게 가린 뒤 콜백을 부른다. */
    private void leaveScreen() {
        phase = Phase.LEAVING;
        cameraLoop.stop();
        leave = new Timeline(
                new KeyFrame(Duration.ZERO,
                        new KeyValue(camera.xProperty(), camera.getX()),
                        new KeyValue(camera.yProperty(), camera.getY()),
                        new KeyValue(blackout.opacityProperty(), 0.0)),
                new KeyFrame(Duration.seconds(LEAVE_SECONDS),
                        new KeyValue(camera.xProperty(), LEAVE_ZOOM, Interpolator.EASE_IN),
                        new KeyValue(camera.yProperty(), LEAVE_ZOOM, Interpolator.EASE_IN),
                        new KeyValue(blackout.opacityProperty(), 1.0, Interpolator.EASE_IN)));
        leave.setOnFinished(e -> {
            stop();
            onStart.run();
        });
        leave.play();
    }

    private static void loop(Timeline t) {
        t.setAutoReverse(true);
        t.setCycleCount(Animation.INDEFINITE);
        t.play();
    }

    private double between(double min, double max) {
        return min + random.nextDouble() * (max - min);
    }
}
