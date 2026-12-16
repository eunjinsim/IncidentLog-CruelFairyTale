package cruelfairytale.view;

import cruelfairytale.data.CaseLoader;
import cruelfairytale.logic.GameEngine;
import javafx.application.Application;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

/** 진입점. 하나의 Scene의 root만 갈아 끼우는 방식으로 화면을 전환한다. */
public class App extends Application implements Navigator {
    private static final String CASE_PATH = "/data/cinderella.json";

    private Scene scene;
    private GameEngine engine;

    @Override
    public void start(Stage stage) {
        engine = newEngine();
        scene = new Scene(new StackPane(), 960, 640);
        scene.getStylesheets().add(getClass().getResource("/style.css").toExternalForm());

        stage.setTitle("사건파일 : 잔혹동화");
        stage.setScene(scene);
        stage.show();
        toTitle();
    }

    private static GameEngine newEngine() {
        return new GameEngine(CaseLoader.load(CASE_PATH));
    }

    private void show(Parent root) {
        scene.setRoot(root);
    }

    @Override public GameEngine engine() { return engine; }
    @Override public void toTitle() { show(TitleView.build(this)); }
    @Override public void toExplore() { show(ExploreView.build(this)); }
    @Override public void toQuestion() { show(QuestionView.build(this)); }
    @Override public void toNotebook() { show(NotebookView.build(this)); }
    @Override public void toAccuse() { show(AccuseView.build(this)); }
    @Override public void toEnding(String accusedSuspectId) { show(EndingView.build(this, accusedSuspectId)); }

    @Override
    public void restart() {
        engine = newEngine();
        toTitle();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
