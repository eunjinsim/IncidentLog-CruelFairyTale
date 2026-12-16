package game.core;

import static org.junit.jupiter.api.Assertions.*;

import javafx.scene.Parent;
import javafx.scene.layout.Pane;
import org.junit.jupiter.api.Test;

class SceneRouterTest {

    @Test
    void 등록한_화면으로_이동하면_그_화면이_표시된다() {
        Pane title = new Pane();
        Pane field = new Pane();
        Parent[] shown = new Parent[1];
        SceneRouter router = new SceneRouter(p -> shown[0] = p);
        router.register(Screen.TITLE, () -> title);
        router.register(Screen.FIELD, () -> field);

        router.go(Screen.TITLE);
        assertSame(title, shown[0]);
        assertEquals(Screen.TITLE, router.current());

        router.go(Screen.FIELD);
        assertSame(field, shown[0]);
        assertEquals(Screen.FIELD, router.current());
    }

    @Test
    void 등록하지_않은_화면으로_가면_예외() {
        SceneRouter router = new SceneRouter(p -> {});
        assertThrows(IllegalStateException.class, () -> router.go(Screen.RESULT));
    }

    @Test
    void 화면은_이동할_때마다_새로_만든다() {
        int[] built = {0};
        SceneRouter router = new SceneRouter(p -> {});
        router.register(Screen.FIELD, () -> { built[0]++; return new Pane(); });
        router.go(Screen.FIELD);
        router.go(Screen.FIELD);
        assertEquals(2, built[0]);
    }

    @Test
    void 상수는_설계서_값() {
        assertEquals(120, Constants.FIELD_SECONDS);
        assertEquals(2, Constants.MAX_VISITS);
        assertEquals(4, Constants.MAX_PERSONAL);
        assertEquals(6, Constants.MAX_QUESTIONS);
        assertEquals(1280, Constants.WIDTH);
        assertEquals(720, Constants.HEIGHT);
        assertFalse(Constants.NOTEBOOK_PAUSES_TIMER);
    }
}
