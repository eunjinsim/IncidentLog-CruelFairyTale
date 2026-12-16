package game.ui;

import game.core.Constants;
import game.core.FieldTimer;
import game.core.GameEngine;
import game.data.GameData;
import game.model.Clue;
import game.model.Place;
import game.util.Sound;
import java.util.EnumMap;
import java.util.Map;
import javafx.animation.AnimationTimer;
import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.animation.PauseTransition;
import javafx.animation.SequentialTransition;
import javafx.animation.TranslateTransition;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

/**
 * 현장 조사 화면. 규칙은 GameEngine, 시간 계산은 FieldTimer가 하고 여기서는 그리기와 입력만 다룬다.
 * 대사창이 떠 있는 동안 타이머는 멈춘다. 시간이 다 되면 onTimeUp을 한 번 부른다.
 */
public final class FieldView {
    private static final double TOP_H = 80;
    private static final double BOTTOM_H = 72;
    private static final double STAGE_W = Constants.WIDTH;
    private static final double STAGE_H = Constants.HEIGHT - TOP_H - BOTTOM_H;

    private final GameEngine engine;
    private final GameData data;
    private final int visit;
    private final FieldTimer timer;
    private final Runnable onTimeUp;

    private final StackPane root = new StackPane();
    private final Pane stage = new Pane();
    private final Label placeLabel = Ui.label("", 28, UiAssets.TITLE, true);
    private final TimerBar bar = new TimerBar();
    private final DialogueBox dialogue = new DialogueBox();
    private final NotebookView notebook;
    private final Pane toast = new Pane();
    private final Label toastTitle = Ui.label("", 20, UiAssets.TITLE, true);
    private final Label toastText = Ui.label("", 17, UiAssets.BODY, false);
    private final javafx.scene.image.ImageView toastPic = new javafx.scene.image.ImageView();
    private SequentialTransition toastAnim;
    private final Map<Place, ImageButton> placeButtons = new EnumMap<>(Place.class);
    private final AnimationTimer loop;

    private boolean finished;
    private long lastNanos;

    /**
     * @param visit 몇 번째 방문인지(1부터). 시작 독백과 형사 이미지 단계가 여기에 맞춰진다.
     */
    public FieldView(GameEngine engine, int visit, FieldTimer timer, Runnable onTimeUp) {
        this.engine = engine;
        this.data = engine.data();
        this.visit = visit;
        this.timer = timer;
        this.onTimeUp = onTimeUp;
        this.notebook = new NotebookView(engine, this::onNotebookClosed);

        Pane main = Px.screen();
        main.getChildren().addAll(Px.at(buildStage(), 0, TOP_H), buildTopBar(), buildBottomBar(), configureToast());

        root.getChildren().addAll(main, notebook.root(), dialogue);
        root.setAlignment(Pos.TOP_LEFT);

        loop = new AnimationTimer() {
            @Override
            public void handle(long now) {
                if (lastNanos != 0) {
                    // 창을 끌거나 멈췄다 돌아올 때 시간이 한꺼번에 줄지 않게 상한을 둔다.
                    tick(Math.min(0.25, (now - lastNanos) / 1_000_000_000.0));
                }
                lastNanos = now;
            }
        };

        showPlace(Place.HALL);
    }

    public Parent root() {
        return root;
    }

    /** 시작 독백을 띄우고(그동안 타이머 정지) 시간 흐름을 시작한다. */
    public void start() {
        String key = "visit" + Math.min(visit, Constants.MAX_VISITS);
        showDialogue("형사", data.dialogue().monologue().getOrDefault(key, ""), null);
        loop.start();
    }

    public void stop() {
        loop.stop();
        bar.stop();
    }

    /** 시간을 seconds만큼 흘린다. 실제 실행에서는 AnimationTimer가, 테스트에서는 직접 부른다. */
    void tick(double seconds) {
        if (finished) {
            return;
        }
        timer.tick(seconds);
        refreshHud();
        if (timer.isFinished()) {
            finished = true;
            stop();
            onTimeUp.run();
            return;
        }
        if (!dialogue.isShowing() && timer.consumeWarning()) {
            showDialogue("형사", data.dialogue().monologue().getOrDefault("timerEnd", ""), null);
        }
    }

    // ---------- 화면 조립 ----------

    private Node buildTopBar() {
        Pane top = Px.layer();
        top.setMinSize(1280, TOP_H);
        top.setPrefSize(1280, TOP_H);
        top.setMaxSize(1280, TOP_H);
        top.setPickOnBounds(false);
        top.getChildren().add(Px.pic("ui_hud_top", 1280, TOP_H, "#231c33"));
        top.getChildren().add(Px.at(placeLabel, 28, 20));
        top.getChildren().add(Px.at(bar, 560, 12));
        return top;
    }

    private Node buildStage() {
        stage.setPrefSize(STAGE_W, STAGE_H);
        stage.setMinSize(STAGE_W, STAGE_H);
        stage.setMaxSize(STAGE_W, STAGE_H);
        stage.setClip(new Rectangle(STAGE_W, STAGE_H));
        return stage;
    }

    private Node buildBottomBar() {
        Pane bottom = Px.layer();
        bottom.setMinSize(1280, BOTTOM_H);
        bottom.setPrefSize(1280, BOTTOM_H);
        bottom.setMaxSize(1280, BOTTOM_H);
        bottom.setPickOnBounds(false);
        bottom.setLayoutY(Constants.HEIGHT - BOTTOM_H);
        bottom.getChildren().add(Px.pic("ui_hud_bottom", 1280, BOTTOM_H, "#231c33"));

        java.util.List<ImageButton> buttons = new java.util.ArrayList<>();
        for (Place p : Place.values()) {
            ImageButton b = new ImageButton(p.displayName(), "ui_btn_nav", () -> showPlace(p));
            b.setId("place-" + p.name());
            placeButtons.put(p, b);
            buttons.add(b);
        }
        ImageButton notebookButton = new ImageButton("수첩", "ui_btn_nav", this::openNotebook);
        notebookButton.setId("notebook-open");
        ImageButton interrogate = new ImageButton("심문실로", "ui_btn_nav", this::leaveEarly);
        interrogate.setId("to-interrogation");
        buttons.add(notebookButton);
        buttons.add(interrogate);

        // 140x44 버튼 5개를 16px 간격으로 가운데 정렬, y=662(아래 막대 안에서는 14)
        double total = buttons.size() * 140 + (buttons.size() - 1) * 16;
        double x = (1280 - total) / 2;
        for (ImageButton b : buttons) {
            bottom.getChildren().add(Px.at(b, x, 662 - (Constants.HEIGHT - BOTTOM_H)));
            x += 156;
        }
        return bottom;
    }

    /** 단서 획득 알림(ui_toast 900x72 at (190,96)): 위에서 내려오며 0.3초 나타나고, 2.5초 뒤 0.3초 사라진다. */
    private Node configureToast() {
        toast.setVisible(false);
        toast.setMouseTransparent(true);
        toast.setPrefSize(900, 72);
        toast.setMaxSize(900, 72);
        toast.setLayoutX(190);
        toast.setLayoutY(96);
        toast.getChildren().add(Px.pic("ui_toast", 900, 72, "#2a2238"));
        toastText.setWrapText(true);
        toastText.setMaxWidth(800);
        toast.getChildren().addAll(Px.at(toastTitle, 72, 10), Px.at(toastText, 72, 38), toastPic);
        return toast;
    }

    // ---------- 장소 / 단서 ----------

    private void showPlace(Place place) {
        placeLabel.setText(place.displayName());
        placeButtons.forEach((p, b) -> b.setActive(p == place));

        stage.getChildren().setAll(new SceneView(engine, place, new SceneView.Host() {
            @Override
            public void say(String line) {
                showDialogue("형사", line, null);
            }

            @Override
            public void gotClue(Clue clue, String popupFile) {
                Sound.play("clue");
                showToast("단서 획득  " + clue.name() + "\n" + clue.description(), popupFile);
                refreshHud();
            }

            @Override
            public void rat(String popupFile) {
                onRatClicked(popupFile);
            }
        }));
        refreshHud();
    }

    private void onRatClicked(String popupFile) {
        GameEngine.RatResult r = engine.clickRat();
        showDialogue("쥐", r.line(), () -> {
            if (r.gotClue()) {
                Sound.play("clue");
                Clue k5 = data.clue(GameEngine.RAT_CLUE_ID);
                showToast("단서 획득  " + k5.name() + "\n" + k5.description(), popupFile);
                refreshHud();
            }
        });
    }

    /** 시간이 남아 있어도 조사를 마치고 심문실로 간다(남은 시간은 사라지고 이번 방문은 그대로 소모된 상태). */
    private void leaveEarly() {
        if (finished || dialogue.isShowing() || notebook.isOpen()) {
            return;
        }
        finished = true;
        stop();
        onTimeUp.run();
    }

    // ---------- 수첩 ----------

    private void openNotebook() {
        if (dialogue.isShowing() || notebook.isOpen()) {
            return;
        }
        if (Constants.NOTEBOOK_PAUSES_TIMER) {
            timer.pause();
        }
        notebook.open();
    }

    private void onNotebookClosed() {
        if (Constants.NOTEBOOK_PAUSES_TIMER) {
            timer.resume();
        }
    }

    // ---------- 대사 / 알림 / 상단 정보 ----------

    /** 대사창을 띄운다. 떠 있는 동안 타이머는 멈추고, 닫으면 다시 흐른다. */
    private void showDialogue(String who, String line, Runnable afterClose) {
        if (line == null || line.isEmpty() || dialogue.isShowing()) {
            return;
        }
        timer.pause();
        dialogue.show(who, line, () -> {
            timer.resume();
            if (afterClose != null) {
                afterClose.run();
            }
        });
    }

    private void showToast(String text, String popupFile) {
        int nl = text.indexOf('\n');
        toastTitle.setText(nl < 0 ? text : text.substring(0, nl));
        toastText.setText(nl < 0 ? "" : text.substring(nl + 1));
        if (toastAnim != null) {
            toastAnim.stop();
        }
        showPopupPicture(popupFile);
        toast.setVisible(true);
        toast.setOpacity(0);
        toast.setTranslateY(-24);
        FadeTransition in = new FadeTransition(Duration.seconds(0.3), toast);
        in.setToValue(1);
        TranslateTransition down = new TranslateTransition(Duration.seconds(0.3), toast);
        down.setToY(0);
        PauseTransition hold = new PauseTransition(Duration.seconds(2.5));
        FadeTransition out = new FadeTransition(Duration.seconds(0.3), toast);
        out.setToValue(0);
        toastAnim = new SequentialTransition(new ParallelTransition(in, down), hold, out);
        toastAnim.setOnFinished(e -> toast.setVisible(false));
        toastAnim.play();
    }

    /** 알림 아래에 큰 단서 그림을 원래 크기로 보여 준다(너무 길면 높이 380에 맞춘다). */
    private void showPopupPicture(String file) {
        toastPic.setImage(null);
        if (file == null) {
            return;
        }
        java.net.URL url = getClass().getResource(SceneLayout.POPUP_ROOT + file);
        if (url == null) {
            return;
        }
        javafx.scene.image.Image img = new javafx.scene.image.Image(url.toExternalForm());
        toastPic.setImage(img);
        toastPic.setPreserveRatio(true);
        toastPic.setSmooth(false);
        toastPic.setFitHeight(Math.min(img.getHeight(), 380));
        double w = img.getWidth() * toastPic.getFitHeight() / img.getHeight();
        toastPic.setLayoutX((900 - w) / 2);
        toastPic.setLayoutY(84);
    }

    private void refreshHud() {
        bar.update(timer);
    }
}
