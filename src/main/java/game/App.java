package game;

import game.core.Constants;
import game.core.FieldTimer;
import game.core.GameEngine;
import game.core.SceneRouter;
import game.core.Screen;
import game.data.DataLoader;
import game.data.GameData;
import game.model.Ending;
import game.ui.AccuseView;
import game.ui.FateView;
import game.ui.FieldView;
import game.ui.InterrogationView;
import game.ui.InterviewView;
import game.ui.NewspaperView;
import game.ui.PrologueView;
import game.ui.ScaledRoot;
import game.ui.ResultView;
import game.ui.TitleScreen;
import game.util.FontLoader;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

/** JavaFX 진입점. 화면 연결(배선)만 한다. */
public class App extends Application {

    private GameData data;
    private GameEngine engine;
    private SceneRouter router;
    private Ending ending;
    private int visit;

    @Override
    public void start(Stage stage) {
        data = DataLoader.load();
        ScaledRoot frame = new ScaledRoot();
        Scene scene = new Scene(frame, Constants.WIDTH, Constants.HEIGHT);
        String font = FontLoader.regular().isEmpty() ? null : FontLoader.regular();
        router = new SceneRouter(root -> show(frame, root, font));

        router.register(Screen.TITLE, () -> new TitleScreen(this::newGame).root());
        router.register(Screen.PROLOGUE, () -> new PrologueView(data.dialogue().prologue(), this::enterField).root());
        router.register(Screen.FIELD, () -> {
            FieldView view = new FieldView(engine, visit, new FieldTimer(), this::leaveField);
            view.start();
            return view.root();
        });
        router.register(Screen.INTERVIEW, () -> new InterviewView(engine, () -> router.go(Screen.INTERROGATION)).root());
        router.register(Screen.INTERROGATION, () ->
                new InterrogationView(engine, this::enterField, () -> router.go(Screen.ACCUSE)).root());
        router.register(Screen.ACCUSE, () -> new AccuseView(engine, () -> router.go(Screen.INTERROGATION), e -> {
            ending = e;
            router.go(Screen.NEWSPAPER);
        }).root());
        router.register(Screen.NEWSPAPER, () -> new NewspaperView(ending,
                () -> router.go(ending.correct() ? Screen.RESULT : Screen.DETECTIVE_FATE)).root());
        router.register(Screen.DETECTIVE_FATE, () -> new FateView(ending, () -> router.go(Screen.RESULT)).root());
        router.register(Screen.RESULT, () -> new ResultView(ending, this::newGame, Platform::exit).root());

        stage.setTitle("사건파일 : 잔혹동화");
        stage.setScene(scene);
        stage.setMinWidth(640);
        stage.setMinHeight(360);
        stage.show();
        router.go(Screen.TITLE);
    }

    /** 글꼴 파일(resources/font/main.ttf)이 있으면 화면 전체에 적용한다. */
    private static void show(ScaledRoot frame, Parent root, String font) {
        if (font != null) {
            root.setStyle(root.getStyle() + " -fx-font-family: '" + font + "';");
        }
        frame.setScreen(root);
    }

    /** 새 판을 시작한다(처음 시작과 "다시 하기" 공통). */
    private void newGame() {
        engine = new GameEngine(data);
        ending = null;
        router.go(Screen.PROLOGUE);
    }

    /** 현장 방문 1회를 소모하고 현장 화면으로 들어간다. */
    private void enterField() {
        visit = engine.startVisit();
        router.go(Screen.FIELD);
    }

    /** 현장 조사가 끝나면: 면담을 안 한 용의자가 있으면(첫 심문 진입) 면담부터, 아니면 바로 심문. */
    private void leaveField() {
        router.go(engine.hasInterviewsLeft() ? Screen.INTERVIEW : Screen.INTERROGATION);
    }

    public static void main(String[] args) {
        launch(args);
    }
}
